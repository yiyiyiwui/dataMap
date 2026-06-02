"""主入口：启动 Flask 后端 + 桌面窗口（优先 pywebview，回退 Edge --app=）。"""
import json
import mimetypes
import os
import secrets
import shutil
import socket
import subprocess
import sys
import tempfile
import threading
import time
import uuid
import webbrowser
from pathlib import Path

import requests
from flask import Flask, abort, jsonify, request, send_from_directory, render_template

import db
import seed
import import_export
import crawler
import enrich

BASE_DIR = Path(__file__).parent.resolve()
MSG_DIR = BASE_DIR / 'msg'
MSG_DIR.mkdir(exist_ok=True)

ALLOWED_EXTS = {'.jpg', '.jpeg', '.png', '.gif', '.webp', '.bmp'}
MAX_UPLOAD = 20 * 1024 * 1024  # 20MB

app = Flask(__name__,
            template_folder=str(BASE_DIR / 'templates'),
            static_folder=str(BASE_DIR / 'static'))
app.config['MAX_CONTENT_LENGTH'] = MAX_UPLOAD


# ============ 页面 ============

@app.route('/')
def page_index():
    return render_template('index.html')


@app.route('/admin')
def page_admin():
    return render_template('admin.html')


# ============ 节点 API ============

@app.route('/api/tree')
def api_tree():
    return jsonify(db.get_tree())


@app.route('/api/node/<adcode>', methods=['GET'])
def api_get_node(adcode):
    node = db.get_node(adcode)
    if not node:
        abort(404)
    return jsonify(node)


@app.route('/api/node', methods=['POST'])
def api_create_node():
    body = request.get_json(force=True) or {}
    parent = body.get('parent_adcode')
    if not parent:
        return jsonify({'error': '缺少 parent_adcode'}), 400
    p = db.get_node(parent)
    if not p:
        return jsonify({'error': '父节点不存在'}), 400

    name = (body.get('name') or '').strip()
    if not name:
        return jsonify({'error': '名称不能为空'}), 400

    adcode = (body.get('adcode') or '').strip()
    level = body.get('level')
    if level is None:
        level = p['level'] + 1

    if not adcode:
        adcode = 'v_' + uuid.uuid4().hex[:10]

    if db.get_node(adcode):
        return jsonify({'error': '该 adcode 已存在'}), 400

    node = {
        'adcode': adcode,
        'parent_adcode': parent,
        'name': name,
        'level': level,
        'lng': (body.get('lng') or '').strip(),
        'lat': (body.get('lat') or '').strip(),
        'info': body.get('info') or {},
        'categories': body.get('categories') or {},
        'photos': body.get('photos') or [],
    }
    db.upsert_node(node)
    return jsonify({'ok': True, 'adcode': adcode, 'node': db.get_node(adcode)})


@app.route('/api/node/<adcode>', methods=['PUT'])
def api_update_node(adcode):
    body = request.get_json(force=True) or {}
    node = db.get_node(adcode)
    if not node:
        abort(404)

    new_adcode = (body.get('adcode') or adcode).strip()
    # 改 adcode
    if new_adcode and new_adcode != adcode:
        if adcode == '100000':
            return jsonify({'error': '根节点不能改 adcode'}), 400
        ok = db.update_node_adcode(adcode, new_adcode)
        if not ok:
            return jsonify({'error': '新的 adcode 已被占用'}), 400
        adcode = new_adcode
        node = db.get_node(adcode)

    name = (body.get('name') or '').strip()
    if not name:
        return jsonify({'error': '名称不能为空'}), 400

    node['name'] = name
    if 'lng' in body:
        node['lng'] = (body.get('lng') or '').strip()
    if 'lat' in body:
        node['lat'] = (body.get('lat') or '').strip()
    if 'info' in body:
        node['info'] = body.get('info') or {}
    if 'categories' in body:
        node['categories'] = body.get('categories') or {}
    if 'photos' in body:
        node['photos'] = body.get('photos') or []

    db.upsert_node(node)
    return jsonify({'ok': True, 'node': db.get_node(adcode)})


@app.route('/api/node/<adcode>', methods=['DELETE'])
def api_delete_node(adcode):
    if adcode == '100000':
        return jsonify({'error': '不能删除根节点'}), 400
    if not db.get_node(adcode):
        abort(404)
    deleted = db.delete_node(adcode)
    # 顺便清照片
    for d in deleted:
        for ref in d['photos']:
            _safe_delete_photo(ref)
        for items in (d['categories'] or {}).values():
            for it in items:
                for ref in (it.get('photos') or []):
                    _safe_delete_photo(ref)
    return jsonify({'ok': True, 'deleted_count': len(deleted)})


# ============ 照片 API ============

def _ext_of(filename):
    p = (filename or '').lower()
    i = p.rfind('.')
    return p[i:] if i >= 0 else ''


def _safe_delete_photo(ref):
    """ref 可以是 str(filename) 或 {filename: ...}"""
    fn = ref if isinstance(ref, str) else (ref.get('filename') if isinstance(ref, dict) else None)
    if not fn:
        return
    if '..' in fn or '/' in fn or '\\' in fn:
        return
    path = MSG_DIR / fn
    if path.exists():
        try:
            path.unlink()
        except Exception:
            pass
    db.remove_photo(fn)


@app.route('/api/photo', methods=['POST'])
def api_upload_photo():
    if 'file' not in request.files:
        return jsonify({'error': '未提供 file'}), 400
    f = request.files['file']
    if not f or not f.filename:
        return jsonify({'error': '空文件'}), 400
    ext = _ext_of(f.filename)
    if ext not in ALLOWED_EXTS:
        return jsonify({'error': f'不支持的格式：{ext}'}), 400

    fn = f'{int(time.time() * 1000)}_{secrets.token_hex(4)}{ext}'
    save_path = MSG_DIR / fn
    f.save(str(save_path))
    size = save_path.stat().st_size
    mime = f.mimetype or mimetypes.guess_type(fn)[0] or 'application/octet-stream'
    db.add_photo(fn, f.filename, size, mime)

    return jsonify({
        'ok': True,
        'filename': fn,
        'original_name': f.filename,
        'size': size,
        'mime': mime,
        'url': '/msg/' + fn,
    })


@app.route('/api/photo/<filename>', methods=['DELETE'])
def api_delete_photo(filename):
    _safe_delete_photo(filename)
    return jsonify({'ok': True})


@app.route('/msg/<path:filename>')
def serve_msg(filename):
    if '..' in filename:
        abort(404)
    return send_from_directory(str(MSG_DIR), filename)


# ============ GeoJSON ============

@app.route('/api/geo/<adcode>')
def api_geo(adcode):
    cached = db.get_geo_cache(adcode)
    if cached:
        return cached, 200, {'Content-Type': 'application/json; charset=utf-8'}
    try:
        r = requests.get(
            f'https://geo.datav.aliyun.com/areas_v3/bound/{adcode}_full.json',
            timeout=15
        )
        if r.status_code != 200:
            return jsonify({'error': f'远程 {r.status_code}'}), 502
        text = r.text
        db.set_geo_cache(adcode, text)
        return text, 200, {'Content-Type': 'application/json; charset=utf-8'}
    except Exception as e:
        return jsonify({'error': str(e)}), 502


# ============ Seed 状态 ============

@app.route('/api/seed/status')
def api_seed_status():
    p = seed.get_progress()
    p['counts'] = db.count_nodes_by_level()
    return jsonify(p)


@app.route('/api/seed/refresh', methods=['POST'])
def api_seed_refresh():
    threading.Thread(target=seed.seed_descendants_async, daemon=True).start()
    return jsonify({'ok': True})


# ============ Excel 导入 / 模板下载 ============

@app.route('/api/import/template')
def api_import_template():
    data = import_export.generate_template_bytes()
    from flask import Response
    fname = f'数据地图模板_{time.strftime("%Y%m%d_%H%M%S")}.xlsx'
    # 兼容中文文件名（RFC 5987）
    from urllib.parse import quote
    headers = {
        'Content-Type': 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
        'Content-Disposition': f"attachment; filename=template.xlsx; filename*=UTF-8''{quote(fname)}",
        'Content-Length': str(len(data)),
    }
    return Response(data, headers=headers)


# ============ 行政区划爬取（开源数据） ============

@app.route('/api/crawl/towns/<adcode>', methods=['POST'])
def api_crawl_towns(adcode):
    """单个区/县导入乡镇/街道（4级）"""
    res = crawler.import_towns_for(adcode)
    if 'error' in res:
        return jsonify(res), 400
    return jsonify(res)


@app.route('/api/crawl/villages/<adcode>', methods=['POST'])
def api_crawl_villages(adcode):
    """单个区/县导入镇+村（5级，数据较大）"""
    res = crawler.import_villages_for(adcode)
    if 'error' in res:
        return jsonify(res), 400
    return jsonify(res)


@app.route('/api/crawl/towns/all', methods=['POST'])
def api_crawl_towns_all():
    """异步：全国所有区/县补全乡镇/街道"""
    crawler.start_import_all_async()
    return jsonify({'ok': True})


@app.route('/api/crawl/status')
def api_crawl_status():
    return jsonify(crawler.get_progress())


@app.route('/api/import/upload', methods=['POST'])
def api_import_upload():
    if 'file' not in request.files:
        return jsonify({'error': '未提供 file'}), 400
    f = request.files['file']
    if not f or not f.filename:
        return jsonify({'error': '空文件'}), 400
    if not f.filename.lower().endswith(('.xlsx', '.xlsm')):
        return jsonify({'error': '只支持 .xlsx / .xlsm 文件'}), 400
    try:
        result = import_export.import_workbook(f.stream)
        return jsonify({'ok': True, **result})
    except Exception as e:
        return jsonify({'error': f'解析失败：{e}'}), 400


# ============ 启动 ============

def _find_free_port():
    s = socket.socket()
    s.bind(('127.0.0.1', 0))
    port = s.getsockname()[1]
    s.close()
    return port


def _run_flask(port):
    # 关闭 werkzeug 启动日志噪音
    import logging
    logging.getLogger('werkzeug').setLevel(logging.WARNING)
    app.run(host='127.0.0.1', port=port, debug=False, use_reloader=False, threaded=True)


def _find_edge():
    """找到 msedge.exe 路径"""
    candidates = [
        r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe',
        r'C:\Program Files\Microsoft\Edge\Application\msedge.exe',
    ]
    for p in candidates:
        if os.path.isfile(p):
            return p
    p = shutil.which('msedge')
    return p if p else None


def _find_chrome():
    candidates = [
        r'C:\Program Files\Google\Chrome\Application\chrome.exe',
        r'C:\Program Files (x86)\Google\Chrome\Application\chrome.exe',
    ]
    for p in candidates:
        if os.path.isfile(p):
            return p
    p = shutil.which('chrome')
    return p if p else None


def open_window(url):
    """打开桌面窗口：1) pywebview > 2) Edge --app= > 3) Chrome --app= > 4) 默认浏览器"""
    # 1) 试 pywebview
    try:
        import webview  # noqa
        webview.create_window(
            title='全国信息查看平台',
            url=url,
            width=1440, height=900, min_size=(1100, 720),
            resizable=True,
        )
        webview.start()
        return
    except Exception as e:
        if 'webview' in sys.modules:
            print('[window] pywebview 启动失败：', e)

    # 2) Edge --app=（独立窗口，无浏览器 UI，体验与桌面应用一致）
    edge = _find_edge()
    chrome = _find_chrome()
    browser = edge or chrome
    if browser:
        # 单独的 user-data-dir，避免占用用户主 Edge 配置
        user_data = Path(tempfile.gettempdir()) / 'map_app_user_data'
        user_data.mkdir(exist_ok=True)
        try:
            proc = subprocess.Popen([
                browser,
                f'--app={url}',
                f'--user-data-dir={user_data}',
                '--no-first-run',
                '--no-default-browser-check',
                '--disable-features=Translate',
                '--window-size=1440,900',
            ])
            print(f'[window] 已用 {Path(browser).name} 打开窗口 (pid={proc.pid})')
            proc.wait()   # 浏览器窗口关闭后退出
            return
        except Exception as e:
            print('[window] 浏览器 --app 启动失败：', e)

    # 3) 兜底：用默认浏览器打开
    print('[window] 未检测到 Edge/Chrome，改用默认浏览器打开')
    webbrowser.open(url)
    print(f'[window] 已打开：{url}')
    print('[window] 按 Ctrl+C 退出服务')
    try:
        while True:
            time.sleep(60)
    except KeyboardInterrupt:
        pass


def _auto_seed_towns_after_counties_ready():
    """等区县就位 → 后台补全乡镇/街道（仅首次）。"""
    if db.get_meta('towns_seeded') == '1':
        return
    # 等区县级数据基本就位（>2500 条说明 seed 区县已完成）
    for _ in range(120):   # 最多等 4 分钟
        if db.count_nodes_by_level().get(3, 0) >= 2500:
            break
        time.sleep(2)
    crawler.import_towns_all()
    db.set_meta('towns_seeded', '1')


def main():
    db.init_db()
    print('[init] DB:', db.DB_PATH)
    print('[init] MSG:', MSG_DIR)

    # 1. 同步：行政区基础树（省级；市/区县后台异步）
    seed.maybe_seed()

    # 2. 同步：把内置统计数据合并进 db（人口/面积/GDP/简介）
    try:
        added, n = enrich.maybe_enrich()
        if added:
            print(f'[enrich] 内置数据：填入 {added} 个字段，影响 {n} 个节点')
    except Exception as e:
        print('[enrich] 失败：', e)

    # 3. 后台：等区县就位后自动补全乡镇/街道
    threading.Thread(target=_auto_seed_towns_after_counties_ready, daemon=True).start()

    port = _find_free_port()
    t = threading.Thread(target=_run_flask, args=(port,), daemon=True)
    t.start()

    # 等服务起来
    deadline = time.time() + 5
    while time.time() < deadline:
        try:
            requests.get(f'http://127.0.0.1:{port}/api/seed/status', timeout=1)
            break
        except Exception:
            time.sleep(0.1)

    url = f'http://127.0.0.1:{port}/'
    print(f'[init] 服务监听 {url}')
    open_window(url)


if __name__ == '__main__':
    main()
