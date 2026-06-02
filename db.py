"""SQLite 数据访问层"""
import sqlite3
import json
import time
import threading
from pathlib import Path

DB_PATH = Path(__file__).parent / 'data.db'

_lock = threading.Lock()
_local = threading.local()


def get_conn():
    conn = getattr(_local, 'conn', None)
    if conn is None:
        conn = sqlite3.connect(str(DB_PATH), check_same_thread=False, timeout=30)
        conn.row_factory = sqlite3.Row
        conn.execute('PRAGMA journal_mode=WAL')
        conn.execute('PRAGMA foreign_keys=ON')
        _local.conn = conn
    return conn


def init_db():
    conn = get_conn()
    with _lock:
        cur = conn.cursor()
        cur.executescript('''
        CREATE TABLE IF NOT EXISTS nodes (
            adcode          TEXT PRIMARY KEY,
            parent_adcode   TEXT,
            name            TEXT NOT NULL,
            level           INTEGER NOT NULL,
            lng             TEXT,
            lat             TEXT,
            info_json       TEXT DEFAULT '{}',
            categories_json TEXT DEFAULT '{}',
            photos_json     TEXT DEFAULT '[]',
            sort_order      INTEGER DEFAULT 0,
            created_at      INTEGER DEFAULT 0,
            updated_at      INTEGER DEFAULT 0
        );
        CREATE INDEX IF NOT EXISTS idx_parent ON nodes(parent_adcode);
        CREATE INDEX IF NOT EXISTS idx_level  ON nodes(level);

        CREATE TABLE IF NOT EXISTS photos (
            filename      TEXT PRIMARY KEY,
            original_name TEXT,
            size          INTEGER,
            mime          TEXT,
            created_at    INTEGER
        );

        CREATE TABLE IF NOT EXISTS geo_cache (
            adcode    TEXT PRIMARY KEY,
            geo_json  TEXT,
            cached_at INTEGER
        );

        CREATE TABLE IF NOT EXISTS meta (
            k TEXT PRIMARY KEY,
            v TEXT
        );
        ''')
        # 确保根节点存在
        row = cur.execute("SELECT 1 FROM nodes WHERE adcode='100000'").fetchone()
        if not row:
            now = int(time.time() * 1000)
            cur.execute(
                "INSERT INTO nodes(adcode,parent_adcode,name,level,info_json,created_at,updated_at)"
                " VALUES('100000', NULL, '中国', 0, ?, ?, ?)",
                (json.dumps({
                    '描述': '中华人民共和国',
                    '人口': '141175',
                    '面积': '9600000',
                    'GDP': '1260582'
                }, ensure_ascii=False), now, now)
            )
        conn.commit()


# ---------- 节点 CRUD ----------

def _row_to_node(row):
    if not row:
        return None
    return {
        'adcode': row['adcode'],
        'parent_adcode': row['parent_adcode'],
        'name': row['name'],
        'level': row['level'],
        'lng': row['lng'] or '',
        'lat': row['lat'] or '',
        'info': json.loads(row['info_json'] or '{}'),
        'categories': json.loads(row['categories_json'] or '{}'),
        'photos': json.loads(row['photos_json'] or '[]'),
        'sort_order': row['sort_order'],
    }


def get_node(adcode):
    cur = get_conn().cursor()
    row = cur.execute("SELECT * FROM nodes WHERE adcode=?", (adcode,)).fetchone()
    return _row_to_node(row)


def get_children(parent_adcode):
    cur = get_conn().cursor()
    rows = cur.execute(
        "SELECT * FROM nodes WHERE parent_adcode=? ORDER BY sort_order, adcode",
        (parent_adcode,)
    ).fetchall()
    return [_row_to_node(r) for r in rows]


def get_child_by_name(parent_adcode, name):
    cur = get_conn().cursor()
    row = cur.execute(
        "SELECT * FROM nodes WHERE parent_adcode=? AND name=? LIMIT 1",
        (parent_adcode, name)
    ).fetchone()
    return _row_to_node(row)


def get_tree():
    """构造完整树。一次性查全部，内存里拼。"""
    cur = get_conn().cursor()
    rows = cur.execute("SELECT * FROM nodes ORDER BY level, sort_order, adcode").fetchall()
    nodes = {r['adcode']: _row_to_node(r) for r in rows}
    for n in nodes.values():
        n['children'] = {}
    for n in nodes.values():
        if n['parent_adcode'] and n['parent_adcode'] in nodes:
            nodes[n['parent_adcode']]['children'][n['adcode']] = n
    root = nodes.get('100000')
    return {'100000': root} if root else {}


def upsert_node(node):
    """新增或更新节点"""
    conn = get_conn()
    with _lock:
        now = int(time.time() * 1000)
        cur = conn.cursor()
        existing = cur.execute("SELECT created_at FROM nodes WHERE adcode=?",
                               (node['adcode'],)).fetchone()
        info_json = json.dumps(node.get('info') or {}, ensure_ascii=False)
        cats_json = json.dumps(node.get('categories') or {}, ensure_ascii=False)
        photos_json = json.dumps(node.get('photos') or [], ensure_ascii=False)
        if existing:
            cur.execute(
                "UPDATE nodes SET parent_adcode=?, name=?, level=?, lng=?, lat=?, "
                "info_json=?, categories_json=?, photos_json=?, sort_order=?, updated_at=? "
                "WHERE adcode=?",
                (node.get('parent_adcode'), node['name'], node['level'],
                 node.get('lng') or '', node.get('lat') or '',
                 info_json, cats_json, photos_json,
                 node.get('sort_order') or 0, now, node['adcode'])
            )
        else:
            cur.execute(
                "INSERT INTO nodes(adcode,parent_adcode,name,level,lng,lat,info_json,"
                "categories_json,photos_json,sort_order,created_at,updated_at) "
                "VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                (node['adcode'], node.get('parent_adcode'), node['name'], node['level'],
                 node.get('lng') or '', node.get('lat') or '',
                 info_json, cats_json, photos_json,
                 node.get('sort_order') or 0, now, now)
            )
        conn.commit()


def bulk_insert_nodes(nodes):
    """批量插入（用于 seed），存在则跳过"""
    conn = get_conn()
    with _lock:
        now = int(time.time() * 1000)
        cur = conn.cursor()
        rows = []
        for n in nodes:
            rows.append((
                n['adcode'], n.get('parent_adcode'), n['name'], n['level'],
                n.get('lng') or '', n.get('lat') or '',
                json.dumps(n.get('info') or {}, ensure_ascii=False),
                json.dumps(n.get('categories') or {}, ensure_ascii=False),
                json.dumps(n.get('photos') or [], ensure_ascii=False),
                0, now, now
            ))
        cur.executemany(
            "INSERT OR IGNORE INTO nodes(adcode,parent_adcode,name,level,lng,lat,info_json,"
            "categories_json,photos_json,sort_order,created_at,updated_at) "
            "VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
            rows
        )
        conn.commit()
        return cur.rowcount


def update_node_adcode(old_adcode, new_adcode):
    """改 adcode（前提：新 adcode 不存在）"""
    conn = get_conn()
    with _lock:
        cur = conn.cursor()
        exists = cur.execute("SELECT 1 FROM nodes WHERE adcode=?", (new_adcode,)).fetchone()
        if exists:
            return False
        cur.execute("UPDATE nodes SET parent_adcode=? WHERE parent_adcode=?", (new_adcode, old_adcode))
        cur.execute("UPDATE nodes SET adcode=? WHERE adcode=?", (new_adcode, old_adcode))
        conn.commit()
        return True


def delete_node(adcode):
    """递归删除节点及其子树，返回被删除节点列表（含 photos）"""
    if adcode == '100000':
        return []
    conn = get_conn()
    deleted = []
    with _lock:
        cur = conn.cursor()
        # 收集所有要删的 adcode
        to_delete = [adcode]
        i = 0
        while i < len(to_delete):
            current = to_delete[i]
            children = cur.execute(
                "SELECT adcode FROM nodes WHERE parent_adcode=?", (current,)
            ).fetchall()
            to_delete.extend(c['adcode'] for c in children)
            i += 1
        # 收集 photos 引用以便外部清理
        for ad in to_delete:
            row = cur.execute(
                "SELECT photos_json, categories_json FROM nodes WHERE adcode=?", (ad,)
            ).fetchone()
            if row:
                deleted.append({
                    'adcode': ad,
                    'photos': json.loads(row['photos_json'] or '[]'),
                    'categories': json.loads(row['categories_json'] or '{}')
                })
        # 删
        cur.executemany("DELETE FROM nodes WHERE adcode=?", [(ad,) for ad in to_delete])
        conn.commit()
    return deleted


# ---------- 照片 ----------

def add_photo(filename, original_name, size, mime):
    conn = get_conn()
    with _lock:
        conn.execute(
            "INSERT OR REPLACE INTO photos(filename,original_name,size,mime,created_at) "
            "VALUES(?,?,?,?,?)",
            (filename, original_name, size, mime, int(time.time() * 1000))
        )
        conn.commit()


def remove_photo(filename):
    conn = get_conn()
    with _lock:
        conn.execute("DELETE FROM photos WHERE filename=?", (filename,))
        conn.commit()


# ---------- GeoJSON 缓存 ----------

def get_geo_cache(adcode):
    cur = get_conn().cursor()
    row = cur.execute("SELECT geo_json FROM geo_cache WHERE adcode=?", (adcode,)).fetchone()
    return row['geo_json'] if row else None


def set_geo_cache(adcode, geo_json_text):
    conn = get_conn()
    with _lock:
        conn.execute(
            "INSERT OR REPLACE INTO geo_cache(adcode,geo_json,cached_at) VALUES(?,?,?)",
            (adcode, geo_json_text, int(time.time() * 1000))
        )
        conn.commit()


# ---------- meta ----------

def get_meta(key, default=None):
    cur = get_conn().cursor()
    row = cur.execute("SELECT v FROM meta WHERE k=?", (key,)).fetchone()
    return row['v'] if row else default


def set_meta(key, value):
    conn = get_conn()
    with _lock:
        conn.execute("INSERT OR REPLACE INTO meta(k,v) VALUES(?,?)", (key, str(value)))
        conn.commit()


def count_nodes_by_level():
    cur = get_conn().cursor()
    rows = cur.execute("SELECT level, COUNT(*) AS c FROM nodes GROUP BY level").fetchall()
    return {r['level']: r['c'] for r in rows}
