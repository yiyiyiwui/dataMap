# PRD - 产品需求文档

| 项 | 内容 |
|---|---|
| 产品 | 全国信息查看平台 |
| 版本 | v1.0(重构) |
| 作者 | China-Data Team |
| 更新 | 2026-05-14 |

## 一、术语

- **adcode**:行政区划编码,国家=`100000`、省=2 位 + `0000`、市=4 位 + `00`、区/县=完整 6 位、镇/村以 `_` 后缀拼接或 `v_xxx` 自定义码。
- **节点(Node)**:树上的一个行政区域;
- **分类条目(Category Entry)**:节点下的某个分类(如"医院")的列表项,每项含标题/内容/照片。

## 二、用户故事(US)

### US-01 浏览地图(C 端)
> 作为访客,我希望进入首页就能看到中国地图,点击省份可下钻到市,持续下钻直到无更细一级的区。每个区域可以看到该地区的人口/面积/GDP 等关键数据。

### US-02 查看节点详情(C 端)
> 我希望点"详情"能看到该区域的多维分类信息(医院列表、景区列表等),并能看到每个条目的照片。

### US-03 查看国家结构(C 端,新增)
> 作为对国家行政体系不了解的用户,我希望在"国家结构"页看到一个清晰的思维导图,知道"国-省-市-区"分别是什么、对应的领导职级。

### US-04 查看排行榜(C 端,新增)
> 我希望看到这个城市/省份的医院、学校、景区、企业、生态等多维排行。

### US-05 维护数据(后台)
> 作为管理员,我希望通过独立的后台地址登录,然后:
> - 增删改区域节点、上传照片;
> - 编辑国家结构两棵树(政府/人员);
> - 维护排行榜的维度和条目。

## 三、功能详细需求

### F1 首页(数据地图)
继承原版,具体不再赘述。差异点:
- 不再显示"后台管理"按钮;
- 加上顶部 Tab 切换栏;
- 后端 API 路径统一加 `/api/` 前缀,数据结构维持兼容(`adcode`、`info`、`categories`、`photos`)。

### F2 国家结构

数据模型:`org_tree`
```
id          INTEGER PK
tree_type   TEXT     -- 'gov'政府架构 / 'person'人员架构
parent_id   INTEGER  -- 父节点
name        TEXT     -- 节点名称,如"省"、"省长"
title       TEXT     -- 显示标题,如"省级行政区"
description TEXT     -- 该层级的含义说明
sort_order  INTEGER
```

API:
- `GET  /api/org/tree?type=gov` —— 获取整棵树
- `GET  /api/org/members?orgNodeId=N` —— **(v1.1 新增)** 获取该层级对应的成员/实例列表
- `POST /api/admin/org/node` —— 新建节点(需登录)
- `PUT  /api/admin/org/node/{id}` —— 更新
- `DELETE /api/admin/org/node/{id}` —— 删除(连同子树)
- `POST /api/admin/org/member` —— **(v1.1 新增)** 新建/更新成员
- `DELETE /api/admin/org/member/{id}` —— **(v1.1 新增)** 删除成员

### F2.1 v1.1 增强 — 节点对应的成员/实例

> 痛点:导图只展示"分类层级",但用户希望"我点击省 → 看到全国 34 个省的列表 + 政府官网"。

数据模型:`org_member`
```
id            INTEGER PK
org_node_id   INTEGER  关联 org_node.id
region_adcode TEXT     可选 — 关联行政区,点击可跳转地图首页
name          TEXT     名称(省份/人员)
position      TEXT     类型/职位
link_url      TEXT     政府官网/介绍链接
avatar        TEXT     图标 emoji
description   TEXT     备注
sort_order    INTEGER
```

前台行为:
- 点击导图节点 → 右侧 panel 加载 `/api/org/members?orgNodeId=该节点 id`
- 列表卡片:`avatar | name + position | description | linkUrl`
- 有 `link_url` 时点卡片打开新标签;有 `region_adcode` 时显示「地图」按钮,跳转 `/?goto=adcode`

后台行为:
- 选中树中节点,下方"对应行政区/政府"或"对应任职人员"区块出现表格
- 增删改查弹窗

种子数据(初始化时插入):

**政府组织架构(gov)**
```
中国
├── 省 / 直辖市 / 自治区 / 特别行政区
│   ├── 地级市 / 州 / 盟
│   │   ├── 县 / 区 / 县级市 / 旗
│   │   │   ├── 乡 / 镇 / 街道
│   │   │   │   └── 村委会 / 居委会
```

**人员组织架构(person)**
```
国务院总理
├── 省长 / 自治区主席 / 直辖市市长
│   ├── 厅长 / 局长(省直部门)
│   ├── 市长(地级市)
│   │   ├── 局长(市直部门)
│   │   ├── 区/县长
│   │   │   ├── 乡长 / 镇长 / 街道办主任
│   │   │   │   └── 村主任 / 居委会主任
```

### F3 排行榜

数据模型:
```
ranking_category
id, code, name, icon, sort_order

ranking_item
id, category_id, region_adcode, rank, name, score, unit, description, link_adcode
```

API:
- `GET  /api/ranking/categories` —— 维度列表
- `GET  /api/ranking/items?categoryCode=hospital&region=130000`
- `POST /api/admin/ranking/category` / item

种子维度:`hospital(医院)`、`school(学校)`、`enterprise(企业)`、`scenic(景区)`、`ecology(生态)`。

### F4 历史沿革(预留)
- 表 `history_event(id, region_adcode, year, title, summary)`;
- 前端页面仅占位。

### F5 后台

- 登录 `POST /api/auth/login { username, password }` → 返回 JWT
- 默认账号 `admin / admin123`(首次启动如不存在则自动创建);
- 所有 `/api/admin/**` 路径需校验 JWT。

## 四、接口规范

- 统一响应包装:
```json
{ "code": 0, "message": "ok", "data": <T> }
```
- 错误码:`0` 成功;`401` 未登录;`403` 权限;`400` 参数错误;`500` 服务器错。

## 五、里程碑

| 阶段 | 内容 | 估算 |
|---|---|---|
| M1 | 后端骨架 + SQLite 初始化 + 节点/Geo API | 2d |
| M2 | 前端骨架 + 首页地图迁移 | 2d |
| M3 | 国家结构(前后端) | 1d |
| M4 | 排行榜(前后端) | 1d |
| M5 | 后台 + 登录 + 各管理页 | 2d |
| M6 | 历史沿革占位 + README + 打包 | 0.5d |
