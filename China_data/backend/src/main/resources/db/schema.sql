-- ========================================================
-- 全国信息查看平台 SQLite 建表(幂等)
-- ========================================================

CREATE TABLE IF NOT EXISTS node (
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
CREATE INDEX IF NOT EXISTS idx_node_parent ON node(parent_adcode);
CREATE INDEX IF NOT EXISTS idx_node_level  ON node(level);

CREATE TABLE IF NOT EXISTS geo_cache (
    adcode    TEXT PRIMARY KEY,
    geo_json  TEXT,
    cached_at INTEGER
);

CREATE TABLE IF NOT EXISTS photo (
    filename      TEXT PRIMARY KEY,
    original_name TEXT,
    size          INTEGER,
    mime          TEXT,
    created_at    INTEGER
);

CREATE TABLE IF NOT EXISTS meta (
    k TEXT PRIMARY KEY,
    v TEXT
);

-- 架构类型(可自定义增减,默认两条:国家架构 gov / 个人架构 person)
CREATE TABLE IF NOT EXISTS org_tree (
    code        TEXT PRIMARY KEY,                 -- 内部 key,如 gov / person / custom1
    name        TEXT NOT NULL,                    -- 显示名,如 "国家架构"
    icon        TEXT,                             -- emoji
    description TEXT,
    sort_order  INTEGER DEFAULT 0,
    created_at  INTEGER DEFAULT 0,
    updated_at  INTEGER DEFAULT 0
);

-- 架构(节点表):统一的树状结构,所有节点(分类、实体、机构)都在这张表
CREATE TABLE IF NOT EXISTS org_node (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    tree_type     TEXT NOT NULL,                  -- gov(国家架构) / person(个人架构)
    parent_id     INTEGER,
    name          TEXT NOT NULL,
    title         TEXT,                           -- 小标签,如"省级行政区"、"厅局级正职"
    description   TEXT,                           -- 含义/简介
    node_type     TEXT DEFAULT 'node',            -- node(普通树节点) / category(容器节点下的分类) / data(分类里的数据行)
    has_categories INTEGER DEFAULT 0,              -- 1 = 这是一个容器节点,它的子是 category
    region_adcode TEXT,                           -- 关联行政区(实体节点,用于跳地图)
    link_url      TEXT,                           -- 外链(政府官网 / 人员介绍)
    icon          TEXT,                           -- 图标 emoji
    photo         TEXT,                           -- 头像/单位照片 URL(可用 /msg/xxx 或绝对 URL)
    birth_date    TEXT,                           -- 出生年月(自由文本,如 "1980-01")
    phone         TEXT,                           -- 联系方式 / 单位电话
    email         TEXT,                           -- 邮箱
    address       TEXT,                           -- 单位地址 / 个人住址
    purpose       TEXT,                           -- 用途 / 职能说明
    unit_type     TEXT,                           -- 单位类型(政府机关/事业单位/国企/...)
    parent_dept   TEXT,                           -- 上级主管部门
    admin_level   TEXT,                           -- 所属层级(国家级/省级/市级/区县级/乡镇级)
    jurisdiction  TEXT,                           -- 管辖范围(全国/全省/特定区域 等)
    extra_json    TEXT DEFAULT '{}',              -- 自定义字段(用户自己加的 KV,如 军衔=少校)
    fields_json   TEXT DEFAULT '[]',              -- 分类节点的"子单位字段模板"(字段名清单)
    sort_order    INTEGER DEFAULT 0,
    created_at    INTEGER DEFAULT 0,
    updated_at    INTEGER DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_org_tree   ON org_node(tree_type);
CREATE INDEX IF NOT EXISTS idx_org_parent ON org_node(parent_id);

-- 排行榜
CREATE TABLE IF NOT EXISTS ranking_category (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    code        TEXT UNIQUE NOT NULL,
    name        TEXT NOT NULL,
    icon        TEXT,
    description TEXT,
    sort_order  INTEGER DEFAULT 0
);

CREATE TABLE IF NOT EXISTS ranking_item (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    category_id   INTEGER NOT NULL,
    region_adcode TEXT,
    rank_no       INTEGER,
    name          TEXT NOT NULL,
    score         REAL,
    unit          TEXT,
    description   TEXT,
    link_adcode   TEXT,
    sort_order    INTEGER DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_rank_cat ON ranking_item(category_id);
CREATE INDEX IF NOT EXISTS idx_rank_reg ON ranking_item(region_adcode);

-- 历史沿革(预留)
CREATE TABLE IF NOT EXISTS history_event (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    region_adcode TEXT,
    year          INTEGER,
    title         TEXT NOT NULL,
    summary       TEXT,
    sort_order    INTEGER DEFAULT 0
);

-- 用户
CREATE TABLE IF NOT EXISTS sys_user (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    username     TEXT UNIQUE NOT NULL,
    password     TEXT NOT NULL,
    display_name TEXT,
    role         TEXT DEFAULT 'admin',
    created_at   INTEGER DEFAULT 0
);
