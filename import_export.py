"""Excel 模板导出 / 数据导入。

两个 sheet：
  1. 节点信息    每行 = 一个节点，路径列定位
  2. 分类信息    每行 = 一个分类条目，路径列定位到所属节点

路径列：从「省/直辖市」到「子项3」共 8 列，从左到右填到目标节点本身为止。
固定列：编码(可空) / 经度 / 纬度 / 人口 / 面积 / 简介 / 备注
其余表头都视为自定义 info 字段。
"""
import io
import re
import time
import uuid

from openpyxl import Workbook, load_workbook
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
from openpyxl.utils import get_column_letter
from openpyxl.comments import Comment

import db

LEVEL_HEADERS = ['省/直辖市', '市', '区/县', '乡镇/街道', '村/社区', '子项1', '子项2', '子项3']
ADCODE_HEADER = '编码(可空)'
LNG_HEADER = '经度'
LAT_HEADER = '纬度'
SYS_HEADERS = [ADCODE_HEADER, LNG_HEADER, LAT_HEADER]
DEFAULT_INFO_KEYS = ['人口', '面积', '简介', '备注']

CAT_LIST_SUGGESTED = ['政府', '历史', '人文', '统计', '个人',
                      '学校', '医院', '景点', '美食', '商家',
                      '招聘', '拼车', '租房', '二手', '通知', '其他']
CAT_HEADERS = LEVEL_HEADERS + ['分类', '标题', '内容']

SHEET_NODES = '节点信息'
SHEET_CATS = '分类信息'
SHEET_README = '使用说明'


def _walk_tree(root):
    """DFS 展开树为 [(path_names, node)]，不含根'中国'"""
    out = []

    def walk(node, path_names):
        if node['adcode'] != '100000':
            out.append((path_names, node))
        children = node.get('children') or {}
        for k in sorted(children.keys(),
                        key=lambda x: (children[x].get('sort_order', 0), x)):
            child = children[k]
            walk(child, path_names + [child['name']])

    walk(root, [])
    return out


def _level_path_cells(path_names):
    """把路径名映射到 LEVEL_HEADERS 列（最多 8 列）"""
    cells = ['' for _ in LEVEL_HEADERS]
    for i, n in enumerate(path_names[:len(LEVEL_HEADERS)]):
        cells[i] = n
    return cells


def _safe_str(v):
    if v is None:
        return ''
    return str(v).strip()


# ---------- 导出模板 ----------

def generate_template_bytes():
    tree = db.get_tree()
    root = tree.get('100000')
    flat = _walk_tree(root) if root else []

    # 收集所有自定义 info 字段（在默认列之后追加）
    extra_keys = []
    seen = set(DEFAULT_INFO_KEYS)
    for _, n in flat:
        for k in (n.get('info') or {}).keys():
            if k and k not in seen:
                seen.add(k); extra_keys.append(k)

    wb = Workbook()

    # ---------- Sheet README ----------
    sh = wb.active
    sh.title = SHEET_README
    notes = [
        '【全国信息查看平台 · Excel 导入说明】',
        '',
        '本文件共 3 个 Sheet：',
        '  1) 使用说明  — 当前页',
        '  2) 节点信息  — 主表，每行 = 一个区域 / 单位 / 等节点',
        '  3) 分类信息  — 每行 = 一个分类条目（政府/历史/人文/统计/个人/其他）',
        '',
        '【节点信息 Sheet 使用方式】',
        '  - 前 8 列是「路径」：从「省/直辖市」开始向右填，填到该节点本身为止',
        '    例如想表示「广州市天河区猎德街道」 → 在 省=广东省, 市=广州市, 区/县=天河区, 乡镇/街道=猎德街道 即可',
        '  - 「编码」可留空，自动生成 v_xxxx；标准行政编码（6 位）可填写',
        '  - 「经度/纬度」可空',
        '  - 其余列均为该节点的自定义信息字段（人口/面积/简介/备注 + 任意你新增的列名）',
        '  - 节点不存在则创建，已存在则按本行内容更新（不删除已有数据）',
        '',
        '【分类信息 Sheet 使用方式】',
        '  - 同样用前 8 列定位到所属节点',
        '  - 「分类」名可自由命名（如：政府/学校/招聘/拼车/医疗/景点/美食 …）',
        '    建议参考：政府、历史、人文、学校、医院、景点、美食、商家、招聘、拼车、租房、二手、通知、其他',
        '  - 「标题」+「内容」组成一条分类记录',
        '  - 已存在相同 (节点, 分类, 标题) 的记录将被内容覆盖；不删除其他记录',
        '',
        '【提示】',
        '  - 不要删除/修改第一行表头',
        '  - 同一父节点下名字必须唯一（系统按"父+名字"匹配）',
        '  - 留空的行会被自动跳过',
    ]
    for i, line in enumerate(notes, 1):
        cell = sh.cell(row=i, column=1, value=line)
        if i == 1:
            cell.font = Font(bold=True, size=14, color='0353A4')
        elif line.startswith('【'):
            cell.font = Font(bold=True, color='1890FF')
    sh.column_dimensions['A'].width = 90

    # ---------- Sheet 节点信息 ----------
    sh = wb.create_sheet(SHEET_NODES)
    headers = LEVEL_HEADERS + SYS_HEADERS + DEFAULT_INFO_KEYS + extra_keys
    _write_header(sh, headers, freeze_cols=len(LEVEL_HEADERS))
    for path_names, n in flat:
        row = _level_path_cells(path_names) + [
            n.get('adcode') if not str(n.get('adcode') or '').startswith('v_') else '',
            n.get('lng') or '',
            n.get('lat') or '',
        ]
        info = n.get('info') or {}
        for k in DEFAULT_INFO_KEYS:
            row.append(info.get(k, ''))
        for k in extra_keys:
            row.append(info.get(k, ''))
        sh.append(row)

    # ---------- Sheet 分类信息 ----------
    sh = wb.create_sheet(SHEET_CATS)
    _write_header(sh, CAT_HEADERS, freeze_cols=len(LEVEL_HEADERS))
    for path_names, n in flat:
        cats = n.get('categories') or {}
        # 导出所有分类（用户可能已自定义任意分类名）
        for cat_name in cats.keys():
            for item in (cats.get(cat_name) or []):
                row = _level_path_cells(path_names) + [
                    cat_name,
                    _safe_str(item.get('title')),
                    _safe_str(item.get('content')),
                ]
                sh.append(row)

    # 输出 bytes
    bio = io.BytesIO()
    wb.save(bio)
    return bio.getvalue()


def _write_header(sh, headers, freeze_cols=0):
    fill = PatternFill('solid', fgColor='0353A4')
    font = Font(color='FFFFFF', bold=True)
    align = Alignment(horizontal='center', vertical='center')
    border = Border(
        left=Side(style='thin', color='B0B0B0'),
        right=Side(style='thin', color='B0B0B0'),
        top=Side(style='thin', color='B0B0B0'),
        bottom=Side(style='thin', color='B0B0B0'),
    )
    for i, h in enumerate(headers, 1):
        c = sh.cell(row=1, column=i, value=h)
        c.fill = fill; c.font = font; c.alignment = align; c.border = border
    sh.row_dimensions[1].height = 26
    for i, h in enumerate(headers, 1):
        col = get_column_letter(i)
        if h in LEVEL_HEADERS:
            sh.column_dimensions[col].width = 16
        elif h == ADCODE_HEADER:
            sh.column_dimensions[col].width = 14
        elif h in (LNG_HEADER, LAT_HEADER):
            sh.column_dimensions[col].width = 12
        elif h == '简介' or h == '内容' or h == '备注':
            sh.column_dimensions[col].width = 36
        elif h == '标题':
            sh.column_dimensions[col].width = 22
        else:
            sh.column_dimensions[col].width = 14
    # 冻结
    if freeze_cols:
        sh.freeze_panes = f'{get_column_letter(freeze_cols + 1)}2'
    else:
        sh.freeze_panes = 'A2'


# ---------- 导入 ----------

class ImportError_(Exception):
    pass


def _find_or_create_node(parent_adcode, name, level, *,
                         adcode=None, lng=None, lat=None,
                         info=None, allow_create=True):
    """按 (parent, name) 找节点，找不到则创建。返回 (node, created_bool)"""
    if not name:
        raise ImportError_('节点名称为空')
    existing = db.get_child_by_name(parent_adcode, name)
    if existing:
        # 更新字段
        changed = False
        if adcode and adcode != existing['adcode']:
            # 改 adcode
            if not db.update_node_adcode(existing['adcode'], adcode):
                raise ImportError_(f'编码 {adcode} 已被占用')
            existing['adcode'] = adcode
            changed = True
        if lng is not None and lng != existing.get('lng'):
            existing['lng'] = lng; changed = True
        if lat is not None and lat != existing.get('lat'):
            existing['lat'] = lat; changed = True
        if info:
            cur_info = dict(existing.get('info') or {})
            for k, v in info.items():
                if v != '' and cur_info.get(k) != v:
                    cur_info[k] = v; changed = True
            if changed:
                existing['info'] = cur_info
        if changed:
            db.upsert_node(existing)
        return existing, False

    if not allow_create:
        raise ImportError_(f'节点不存在：{name}')

    if not adcode:
        adcode = 'v_' + uuid.uuid4().hex[:10]
    node = {
        'adcode': adcode,
        'parent_adcode': parent_adcode,
        'name': name,
        'level': level,
        'lng': lng or '',
        'lat': lat or '',
        'info': info or {},
        'categories': {},
        'photos': [],
    }
    db.upsert_node(node)
    return node, True


def _row_dict(headers, row):
    return { headers[i]: (row[i] if i < len(row) else None) for i in range(len(headers)) }


def _strip_path(row_d):
    """从 row_d 取路径列，返回去除尾部空白的路径名列表"""
    p = []
    for h in LEVEL_HEADERS:
        v = _safe_str(row_d.get(h))
        p.append(v)
    # 截到最后一个非空
    while p and not p[-1]:
        p.pop()
    return p


def import_workbook(file_obj):
    """解析 Excel 并导入。返回统计结果。"""
    wb = load_workbook(file_obj, data_only=True)

    result = {
        'nodes_created': 0,
        'nodes_updated': 0,
        'cats_added': 0,
        'cats_updated': 0,
        'errors': [],
    }

    # ---------- 节点 sheet ----------
    if SHEET_NODES in wb.sheetnames:
        sh = wb[SHEET_NODES]
        rows = list(sh.values)
        if rows:
            headers = [_safe_str(h) for h in rows[0]]
            sys_idx = {h: i for i, h in enumerate(headers)}
            for ri, row in enumerate(rows[1:], 2):
                try:
                    row_d = _row_dict(headers, row)
                    path = _strip_path(row_d)
                    if not path:
                        continue
                    adcode = _safe_str(row_d.get(ADCODE_HEADER))
                    lng = _safe_str(row_d.get(LNG_HEADER))
                    lat = _safe_str(row_d.get(LAT_HEADER))
                    info = {}
                    for k, v in row_d.items():
                        if k in LEVEL_HEADERS or k in SYS_HEADERS or not k:
                            continue
                        sv = _safe_str(v)
                        if sv:
                            info[k] = sv

                    # 沿路径找/建节点（除目标外的祖先：不带 adcode/lng/lat/info）
                    parent_ad = '100000'
                    for i, name in enumerate(path[:-1]):
                        anc_node, created = _find_or_create_node(
                            parent_ad, name, i + 1)
                        if created: result['nodes_created'] += 1
                        parent_ad = anc_node['adcode']

                    # 目标节点
                    target_level = len(path)
                    _, created = _find_or_create_node(
                        parent_ad, path[-1], target_level,
                        adcode=adcode or None,
                        lng=lng, lat=lat, info=info)
                    if created:
                        result['nodes_created'] += 1
                    else:
                        result['nodes_updated'] += 1
                except Exception as e:
                    result['errors'].append(f'[节点信息] 第 {ri} 行：{e}')

    # ---------- 分类 sheet ----------
    if SHEET_CATS in wb.sheetnames:
        sh = wb[SHEET_CATS]
        rows = list(sh.values)
        if rows:
            headers = [_safe_str(h) for h in rows[0]]
            for ri, row in enumerate(rows[1:], 2):
                try:
                    row_d = _row_dict(headers, row)
                    path = _strip_path(row_d)
                    if not path:
                        continue
                    cat = _safe_str(row_d.get('分类'))
                    title = _safe_str(row_d.get('标题'))
                    content = _safe_str(row_d.get('内容'))
                    if not cat:
                        raise ImportError_('分类列为空')
                    if len(cat) > 16:
                        raise ImportError_(f'分类名「{cat}」过长（最多 16 字）')
                    if not title and not content:
                        continue

                    # 找节点（不创建祖先以外的；分类条目必须挂在已存在的节点上）
                    parent_ad = '100000'
                    for i, name in enumerate(path):
                        nd = db.get_child_by_name(parent_ad, name)
                        if not nd:
                            # 没有就创建（容错），祖先视为级别
                            nd, created = _find_or_create_node(parent_ad, name, i + 1)
                            if created: result['nodes_created'] += 1
                        parent_ad = nd['adcode']
                    node = db.get_node(parent_ad)
                    cats = node.get('categories') or {}
                    if not isinstance(cats.get(cat), list):
                        cats[cat] = []
                    items = cats[cat]
                    # 用 title 匹配是否已存在
                    existing = next((it for it in items if (it.get('title') or '') == title), None)
                    if existing:
                        if existing.get('content') != content:
                            existing['content'] = content
                            result['cats_updated'] += 1
                    else:
                        items.append({
                            'id': 'c_' + uuid.uuid4().hex[:10],
                            'title': title,
                            'content': content,
                            'photos': [],
                        })
                        result['cats_added'] += 1
                    node['categories'] = cats
                    db.upsert_node(node)
                except Exception as e:
                    result['errors'].append(f'[分类信息] 第 {ri} 行：{e}')

    return result
