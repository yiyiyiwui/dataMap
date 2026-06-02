"""从开源行政区划数据补全乡镇/街道（4级）。

数据源（社区基于国家统计局整理，jsdelivr CDN 在国内可用）：
  pcas-code.json   省/市/县/镇   ~1.9 MB
  pcasv-code.json  省/市/县/镇/村 ~30+ MB（按需）

爬取后写入 db：
  - 9 位编码的镇/街道 → 挂在对应 6 位区/县下，level=4
  - 12 位编码的村/社区 → 挂在对应 9 位镇/街道下，level=5
"""
import json
import threading
import time
from concurrent.futures import ThreadPoolExecutor

import requests

import db

UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0'

PCAS_URLS = [
    'https://cdn.jsdelivr.net/gh/modood/Administrative-divisions-of-China@master/dist/pcas-code.json',
    'https://fastly.jsdelivr.net/gh/modood/Administrative-divisions-of-China@master/dist/pcas-code.json',
    'https://raw.githubusercontent.com/modood/Administrative-divisions-of-China/master/dist/pcas-code.json',
]
PCASV_URLS = [
    'https://cdn.jsdelivr.net/gh/modood/Administrative-divisions-of-China@master/dist/pcasv-code.json',
    'https://fastly.jsdelivr.net/gh/modood/Administrative-divisions-of-China@master/dist/pcasv-code.json',
    'https://raw.githubusercontent.com/modood/Administrative-divisions-of-China/master/dist/pcasv-code.json',
]

PROGRESS = {
    'phase': 'idle',
    'done': 0, 'total': 0,
    'message': '', 'error': '',
    'created': 0,
    'finished_at': 0,
}
_plock = threading.Lock()


def _set(**kw):
    with _plock:
        PROGRESS.update(kw)


def get_progress():
    with _plock:
        return dict(PROGRESS)


def _fetch_json(urls):
    last = None
    for u in urls:
        try:
            r = requests.get(u, timeout=60, headers={'User-Agent': UA})
            if r.status_code == 200 and r.content:
                return r.json()
            last = f'HTTP {r.status_code} @ {u}'
        except Exception as e:
            last = f'{e} @ {u}'
    raise RuntimeError(last or '没有可用数据源')


def _load_pcas():
    """加载 pcas 数据，优先用 db 缓存"""
    cached = db.get_meta('pcas_cache')
    cached_ts = int(db.get_meta('pcas_cache_ts', '0') or '0')
    # 缓存 30 天
    if cached and time.time() * 1000 - cached_ts < 30 * 86400 * 1000:
        try:
            return json.loads(cached)
        except Exception:
            pass
    data = _fetch_json(PCAS_URLS)
    db.set_meta('pcas_cache', json.dumps(data, ensure_ascii=False))
    db.set_meta('pcas_cache_ts', str(int(time.time() * 1000)))
    return data


def _load_pcasv():
    cached = db.get_meta('pcasv_cache')
    cached_ts = int(db.get_meta('pcasv_cache_ts', '0') or '0')
    if cached and time.time() * 1000 - cached_ts < 30 * 86400 * 1000:
        try:
            return json.loads(cached)
        except Exception:
            pass
    data = _fetch_json(PCASV_URLS)
    db.set_meta('pcasv_cache', json.dumps(data, ensure_ascii=False))
    db.set_meta('pcasv_cache_ts', str(int(time.time() * 1000)))
    return data


def _walk_pcas(data, county_callback):
    """遍历 pcas，对每个 6 位区/县调用 callback(county_code, towns_list)
    towns_list 是 [{code, name, children?(村列表)}]"""
    def visit(node, parents):
        code = node.get('code', '')
        children = node.get('children') or []
        if len(code) == 6:
            # 是区/县，children 是镇/街道列表
            county_callback(code, children)
            return  # 不往下递归
        for c in children:
            visit(c, parents + [code])

    for prov in data:
        visit(prov, [])


def _upsert_child(parent_adcode, name, level, adcode):
    """如果同父下没有同名节点则创建，返回 (node, created)"""
    if not name:
        return None, False
    existing = db.get_child_by_name(parent_adcode, name)
    if existing:
        return existing, False
    # 避免 adcode 全局冲突
    if adcode and db.get_node(adcode):
        adcode = f'v_{adcode}'
    if not adcode:
        return None, False
    db.upsert_node({
        'adcode': adcode,
        'parent_adcode': parent_adcode,
        'name': name,
        'level': level,
        'lng': '', 'lat': '',
        'info': {}, 'categories': {}, 'photos': [],
    })
    return db.get_node(adcode), True


def import_towns_all():
    """全国一次性导入所有镇/街道。"""
    _set(phase='loading', done=0, total=0, message='下载行政区划数据...',
         error='', created=0, finished_at=0)
    try:
        data = _load_pcas()
    except Exception as e:
        _set(phase='error', error=f'数据源不可达：{e}')
        return

    # 先收集所有 county→towns
    pairs = []   # (county_code, towns)
    _walk_pcas(data, lambda code, towns: pairs.append((code, towns)))

    _set(phase='importing', total=len(pairs), done=0, created=0,
         message=f'共 {len(pairs)} 个区/县待处理')

    created = 0
    for i, (county_code, towns) in enumerate(pairs, 1):
        parent = db.get_node(county_code)
        if not parent:
            # db 没有这个区/县，跳过（用户没拉取这一层）
            _set(done=i, message=f'跳过未知区/县 {county_code} ({i}/{len(pairs)})')
            continue
        for t in towns:
            tcode = t.get('code', '')
            tname = t.get('name', '')
            if not tcode or not tname:
                continue
            _, c = _upsert_child(parent['adcode'], tname,
                                 level=parent['level'] + 1, adcode=tcode)
            if c:
                created += 1
        _set(done=i, created=created,
             message=f'{parent["name"]}：{len(towns)} 个乡镇/街道 ({i}/{len(pairs)})')

    _set(phase='done', message=f'完成，共新增 {created} 个乡镇/街道',
         finished_at=int(time.time() * 1000))


def import_towns_for(adcode):
    """单个区/县导入。返回 dict 结果。"""
    parent = db.get_node(adcode)
    if not parent:
        return {'error': f'区县 {adcode} 不存在'}
    if len(adcode) != 6 or not adcode.isdigit():
        return {'error': '请在 6 位标准行政编码的区/县上使用此功能'}

    try:
        data = _load_pcas()
    except Exception as e:
        return {'error': f'数据源不可达：{e}'}

    found_towns = []
    def cb(code, towns):
        if code == adcode:
            found_towns.extend(towns)
    _walk_pcas(data, cb)

    if not found_towns:
        return {'error': '数据源里没有该区/县的乡镇数据'}

    created = 0
    skipped = 0
    for t in found_towns:
        tcode = t.get('code', '')
        tname = t.get('name', '')
        if not tcode or not tname:
            continue
        _, c = _upsert_child(parent['adcode'], tname,
                             level=parent['level'] + 1, adcode=tcode)
        if c: created += 1
        else: skipped += 1

    return {
        'ok': True, 'parent': parent['name'],
        'total': len(found_towns),
        'created': created, 'skipped': skipped,
    }


def import_villages_for(adcode):
    """对一个区/县导入全部村（更大，按需）。
    adcode 必须是 6 位区/县。会先确保镇/街道存在，然后挂村。"""
    parent = db.get_node(adcode)
    if not parent:
        return {'error': f'区县 {adcode} 不存在'}
    if len(adcode) != 6 or not adcode.isdigit():
        return {'error': '请在 6 位标准行政编码的区/县上使用此功能'}

    try:
        data = _load_pcasv()
    except Exception as e:
        return {'error': f'村级数据源不可达：{e}（数据量较大，可能需要科学上网）'}

    # 找到该 county 节点
    target_county = None
    def visit(node):
        nonlocal target_county
        if target_county: return
        if node.get('code') == adcode:
            target_county = node
            return
        for c in (node.get('children') or []):
            visit(c)
    for prov in data:
        visit(prov)
        if target_county: break

    if not target_county:
        return {'error': '村级数据源里没有该区县'}

    towns_created = 0
    villages_created = 0
    for town in (target_county.get('children') or []):
        tcode = town.get('code', '')
        tname = town.get('name', '')
        if not tcode or not tname:
            continue
        town_node, tc = _upsert_child(
            parent['adcode'], tname,
            level=parent['level'] + 1, adcode=tcode
        )
        if tc: towns_created += 1
        if not town_node:
            continue
        for vil in (town.get('children') or []):
            vcode = vil.get('code', '')
            vname = vil.get('name', '')
            if not vcode or not vname:
                continue
            _, vc = _upsert_child(
                town_node['adcode'], vname,
                level=town_node['level'] + 1, adcode=vcode
            )
            if vc: villages_created += 1

    return {
        'ok': True, 'parent': parent['name'],
        'towns_created': towns_created,
        'villages_created': villages_created,
    }


def start_import_all_async():
    t = threading.Thread(target=import_towns_all, daemon=True)
    t.start()
    return t
