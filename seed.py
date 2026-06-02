"""从 DataV 抓取全国省/市/区县并填充到 db。
首次启动：同步抓省级，市/区县在后台线程异步进行。
"""
import json
import threading
import time
from concurrent.futures import ThreadPoolExecutor, as_completed

import requests

import db

GEO_BASE = 'https://geo.datav.aliyun.com/areas_v3/bound/{}_full.json'

# 全局进度（供前端轮询）
PROGRESS = {
    'phase': 'idle',   # idle / province / city / county / done
    'total': 0,
    'done': 0,
    'message': '',
    'error': '',
    'finished_at': 0,
}
_progress_lock = threading.Lock()


def _set(**kw):
    with _progress_lock:
        PROGRESS.update(kw)


def get_progress():
    with _progress_lock:
        return dict(PROGRESS)


def _fetch_geo(adcode, session=None, timeout=20, retries=2):
    """抓 GeoJSON，先查 db cache，没有则远程拉并缓存"""
    cached = db.get_geo_cache(adcode)
    if cached:
        try:
            return json.loads(cached)
        except Exception:
            pass
    last_err = None
    sess = session or requests
    for _ in range(retries + 1):
        try:
            r = sess.get(GEO_BASE.format(adcode), timeout=timeout)
            if r.status_code != 200:
                raise RuntimeError(f'HTTP {r.status_code}')
            text = r.text
            data = json.loads(text)
            db.set_geo_cache(adcode, text)
            return data
        except Exception as e:
            last_err = e
            time.sleep(0.5)
    raise last_err


def seed_provinces():
    """同步：拉省级数据。"""
    _set(phase='province', message='加载省级数据...', total=1, done=0, error='')
    try:
        geo = _fetch_geo('100000')
    except Exception as e:
        _set(phase='idle', error=f'省级数据加载失败：{e}')
        return False
    nodes = []
    for f in geo.get('features', []):
        props = f.get('properties', {})
        ad = str(props.get('adcode', ''))
        if not ad or ad == '100000' or not ad.isdigit():
            continue
        center = props.get('center') or [None, None]
        nodes.append({
            'adcode': ad,
            'parent_adcode': '100000',
            'name': props.get('name', ad),
            'level': 1,
            'lng': str(center[0]) if center and center[0] is not None else '',
            'lat': str(center[1]) if center and center[1] is not None else '',
        })
    db.bulk_insert_nodes(nodes)
    _set(done=1, message=f'省级 {len(nodes)} 个已加载')
    return True


def seed_descendants_async():
    """后台线程：拉市/区县。"""
    t = threading.Thread(target=_seed_descendants_worker, daemon=True)
    t.start()
    return t


def _seed_descendants_worker():
    try:
        provinces = db.get_children('100000')
        if not provinces:
            _set(phase='idle', error='没有省级数据')
            return

        # 第一遍：拉每个省的下属（市 或 直辖市的区）
        _set(phase='city', total=len(provinces), done=0, message='加载市级...')

        sess = requests.Session()
        results_lvl2 = []

        def fetch_province(p):
            try:
                geo = _fetch_geo(p['adcode'], sess)
                items = []
                for f in geo.get('features', []):
                    props = f.get('properties', {})
                    ad = str(props.get('adcode', ''))
                    if not ad or ad == p['adcode'] or not ad.isdigit():
                        continue
                    center = props.get('center') or [None, None]
                    items.append({
                        'adcode': ad,
                        'parent_adcode': p['adcode'],
                        'name': props.get('name', ad),
                        'level': 2,
                        'lng': str(center[0]) if center and center[0] is not None else '',
                        'lat': str(center[1]) if center and center[1] is not None else '',
                    })
                return p['adcode'], items, None
            except Exception as e:
                return p['adcode'], [], str(e)

        with ThreadPoolExecutor(max_workers=10) as ex:
            futures = [ex.submit(fetch_province, p) for p in provinces]
            for i, fut in enumerate(as_completed(futures), 1):
                _pad, items, err = fut.result()
                if items:
                    db.bulk_insert_nodes(items)
                    results_lvl2.extend(items)
                _set(done=i, message=f'市级 {i}/{len(provinces)}')

        # 第二遍：拉每个市的下属（区/县）
        # 注意：直辖市的 features 已经是区，再下钻有的没有数据。我们仍然尝试，能拿到就存。
        _set(phase='county', total=len(results_lvl2), done=0,
             message='加载区/县...')

        def fetch_city(c):
            try:
                geo = _fetch_geo(c['adcode'], sess)
                items = []
                for f in geo.get('features', []):
                    props = f.get('properties', {})
                    ad = str(props.get('adcode', ''))
                    if not ad or ad == c['adcode'] or not ad.isdigit():
                        continue
                    center = props.get('center') or [None, None]
                    items.append({
                        'adcode': ad,
                        'parent_adcode': c['adcode'],
                        'name': props.get('name', ad),
                        'level': 3,
                        'lng': str(center[0]) if center and center[0] is not None else '',
                        'lat': str(center[1]) if center and center[1] is not None else '',
                    })
                return items
            except Exception:
                return []

        with ThreadPoolExecutor(max_workers=20) as ex:
            futures = [ex.submit(fetch_city, c) for c in results_lvl2]
            for i, fut in enumerate(as_completed(futures), 1):
                items = fut.result()
                if items:
                    db.bulk_insert_nodes(items)
                _set(done=i, message=f'区/县 {i}/{len(results_lvl2)}')

        db.set_meta('seeded', '1')
        _set(phase='done', finished_at=int(time.time() * 1000),
             message='全部行政区数据加载完成')
    except Exception as e:
        _set(phase='idle', error=f'数据加载异常：{e}')


def maybe_seed():
    """启动时调用：判断是否需要 seed，按需触发。"""
    counts = db.count_nodes_by_level()
    has_provinces = counts.get(1, 0) > 0
    has_counties = counts.get(3, 0) > 0
    seeded = db.get_meta('seeded') == '1'

    if not has_provinces:
        ok = seed_provinces()
        if not ok:
            return
        seed_descendants_async()
    elif not seeded or not has_counties:
        # 省份在了但没下钻完
        seed_descendants_async()
