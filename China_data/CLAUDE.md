# CLAUDE.md

> 本文件是 **AI 助手(Claude Code)** 在本项目中的工作手册。
> 每次会话开始时,Claude 会读取它来了解项目背景、规范与工作流。
> 修改了项目结构 / 命令 / 规范后,请同步更新本文件。

---

## 1. 项目速览

- **名称**:全国信息查看平台(China Data)
- **形态**:前后端 + SQLite 一体化项目,单 jar 可部署
- **技术栈**:JDK 21 + Spring Boot 3.3 + MyBatis-Plus + SQLite ‖ Vue 3 + Vite + TS + Element Plus + ECharts + Leaflet
- **后端端口**:`9999`(`backend/src/main/resources/application.yml`)
- **前端开发端口**:`5173`,代理 `/api`、`/msg` 到 `localhost:9999`
- **默认管理员**:`admin / admin123`(首次启动自动创建)

---

## 2. 目录地图(关键路径速查)

```
China_data/
├── CLAUDE.md                       ← 你正在看的文件
├── README.md                       面向开发者的快速上手
├── docs/                           需求/原型/PRD/技术文档(每次开发先更新!)
│   ├── 01-需求分析.md
│   ├── 02-产品原型.md
│   ├── 03-PRD.md
│   ├── 04-后端技术文档.md
│   └── 05-前端技术文档.md
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/chinadata/
│       │   ├── ChinaDataApplication.java
│       │   ├── config/         AppProperties / WebConfig / SpaForwardController
│       │   ├── common/         R / BizException / GlobalExceptionHandler / Levels
│       │   ├── security/       JwtUtil / JwtAuthInterceptor / AuthContext
│       │   ├── controller/     按业务拆分:Auth / Node / Geo / Photo / Org / Ranking / History
│       │   ├── service/  + impl/
│       │   ├── mapper/         所有 BaseMapper 子接口
│       │   ├── entity/         一张表一个 PO
│       │   ├── dto/            所有 入参/出参 DTO
│       │   └── seed/SeedRunner.java     启动时建表 + 种子
│       └── resources/
│           ├── application.yml
│           ├── static/         前端 `npm run build` 产物落地点(由后端托管)
│           └── db/
│               ├── schema.sql           ← 表结构(幂等 IF NOT EXISTS)
│               ├── seed-region.sql      ← 根节点 + 34 省级
│               ├── seed-org.sql         ← 政府 + 人员 组织架构
│               └── seed-ranking.sql     ← 排行维度 + 示例条目
├── frontend/
│   ├── package.json
│   ├── vite.config.ts
│   ├── index.html
│   └── src/
│       ├── main.ts / App.vue
│       ├── api/                request.ts(Axios 拦截器) + 各模块
│       ├── stores/             Pinia:auth / tree
│       ├── router/index.ts     前台 / 后台 两套路由
│       ├── layouts/
│       │   ├── FrontLayout.vue  顶部 Tab:首页 / 国家结构 / 排行榜 / 历史沿革
│       │   └── AdminLayout.vue  侧边菜单后台
│       ├── views/
│       │   ├── front/          HomeView / CountryStructureView / RankingView / HistoryView
│       │   └── admin/          Login / Dashboard / Node / Org / Ranking / History
│       ├── components/         MindMap.vue 等可复用组件
│       └── styles/global.scss  深色科技风 / 浅色后台风 公共样式
└── data/
    ├── china_data.db           SQLite 数据库文件(首启自动建表/灌种子)
    └── photos/                 上传照片物理目录
```

---

## 3. 开发工作流(给 Claude 的硬约束)

> 接到任何需求(功能/优化/重构)时,**按顺序**执行,不要跳步:

### Step 1 — 先更新文档(必做)
1. 在 `docs/01-需求分析.md` 末尾追加"需求 N"小节,写清楚:用户故事、入口、影响范围。
2. 在 `docs/02-产品原型.md` 补充 ASCII / Markdown 线框图,**不要等代码写完才补图**。
3. 在 `docs/03-PRD.md` 列出数据模型(新表/字段)、API、错误码。
4. 在 `docs/04-后端技术文档.md` 同步建表 SQL、Mapper、Service、Controller 路径。
5. 在 `docs/05-前端技术文档.md` 标注新增页面、路由、组件、API 调用点。

### Step 2 — 数据库迁移
- 改表结构:**修改 `backend/src/main/resources/db/schema.sql`**(保持 `IF NOT EXISTS`/可重复执行)。
- 不要写"ALTER TABLE",直接改 schema.sql + 删 `data/china_data.db`(开发期);若线上需迁移,补一份 `db/migration-vN.sql` 并在 `SeedRunner` 里幂等执行。

### Step 3 — 后端实现(自下而上)
顺序:`Entity → Mapper → Service(接口 + Impl) → Controller → DTO`。
- 实体放在 `entity/`,只对应 1 张表,字段大驼峰映射蛇形列。
- Service 接口写注释说明"做什么",`*Impl` 写实现。
- 所有写接口加 `@Transactional`,异常用 `throw new BizException("...")`。
- Controller:前台 `/api/xxx`(免鉴权),后台 `/api/admin/xxx`(JWT 拦截器自动拦截)。

### Step 4 — 前端实现(自上而下)
- 新增页面:`router/index.ts` 配路由 → 在 `views/` 写组件 → 在 `api/` 添调用。
- 后台菜单同步加到 `layouts/AdminLayout.vue`;前台 Tab 同步加到 `layouts/FrontLayout.vue`。
- Pinia 状态放 `stores/`,跨页共享数据(如行政区树)走 store。
- 表单优先 Element Plus 组件,图表统一用 ECharts(已封装 `MindMap.vue` 可参考)。

### Step 5 — 自检
- 后端:`mvn compile`(只编译,不跑 test);
- 前端:`vue-tsc --noEmit`(`npm run build` 已包含);
- 跑一遍页面,验证黄金路径。

---

## 4. 常用命令

| 场景 | 命令 |
|---|---|
| 启动后端(开发) | `cd backend && mvn spring-boot:run`  或  `start-backend.bat` |
| 启动前端(开发) | `cd frontend && npm install && npm run dev`  或  `start-frontend.bat` |
| 前端只编译类型检查 | `cd frontend && npx vue-tsc --noEmit` |
| 全量打包成单 jar | 项目根目录 `build-and-run.bat`(前端 build → 后端 package → 运行) |
| 重置数据库 | 删除 `data/china_data.db`(包括 `-shm` / `-wal`),重启后端会自动重建 |
| 查看后端日志 | 启动终端;`logback` 输出到控制台,`com.chinadata` 包默认 DEBUG |

---

## 5. 数据库与种子

- 数据库文件路径:`data/china_data.db`(相对工程根;后端用 `../data/china_data.db`,**因为后端工作目录是 `backend/`**)。
- 启动时 `SeedRunner` 顺序执行:`schema.sql` → 若 `node` 表空灌 `seed-region.sql` → 若 `org_node` 空灌 `seed-org.sql` → 若 `ranking_category` 空灌 `seed-ranking.sql` → 创建默认管理员。
- **重要**:种子 SQL 不要写依赖于"前一句插入返回 id"的写法,统一用 `INSERT ... SELECT id FROM ... WHERE name=?` 拿父 id。

### 行政区 adcode 规则
- 国家:`100000`
- 省:`<2 位>0000`
- 市:`<4 位>00`
- 区/县:完整 6 位
- 自定义(用户在后台添加的非行政节点):`v_<10 位 hex>`

---

## 6. 认证 & 权限

- 默认管理员:`admin / admin123`(`application.yml` 可改 `china-data.security.default-admin`)。
- 登录 `POST /api/auth/login { username, password }` → `{ token, user }`。
- 前端 token 存在 `localStorage.china_data_token`,Axios 拦截器自动加 `Authorization: Bearer xxx`。
- 后端 `JwtAuthInterceptor` 拦截 `/api/admin/**` 和 `/api/auth/me`。401 时前端跳 `/admin/login?redirect=...`。
- **新增后台接口** = URL 写 `/api/admin/xxx` 就够了,无需手动加鉴权注解。

---

## 7. API 约定

- 统一响应:Controller 返回 `R<T>`(`{ code, message, data }`)。
- 直接返回 `Map` / 实体也兼容(前端 `request.ts` 既支持包裹型也支持裸返回)。
- 错误:`throw new BizException(404, "节点不存在")`;`GlobalExceptionHandler` 会把 code 映射到 HTTP 状态码。
- 路径前缀:
  - `/api/**` 前台只读
  - `/api/admin/**` 后台写,需要 JWT
  - `/msg/**` 静态照片(走 `WebConfig.addResourceHandlers`)
  - 其他全部 forward 到 `index.html`(SPA 路由)

---

## 8. 编码规范

### Java
- 包名 `com.chinadata.<模块>`,严禁裸 `Map<String,Object>` 当 DTO,业务请加 `dto/XxxDTO`。
- Service 接口与实现分离,`@RequiredArgsConstructor` 注入。
- 写库前 `BizException` 校验业务规则,不要在 Controller 里写业务逻辑。
- 时间统一 `Long`(`System.currentTimeMillis()`),不用 `Date`。
- JSON 字段在 SQLite 中存 TEXT,使用 Fastjson2:`JSON.toJSONString(map)` / `JSON.parseObject(s, new TypeReference<>(){})`。

### Vue / TS
- `<script setup lang="ts">` + Composition API,**不要写 Options API**。
- 组件文件名大驼峰(`HomeView.vue`),路由 name 用小写连字符(`admin-nodes`)。
- 接口类型放 `api/<module>.ts` 顶部 `export interface`,组件再 `import type`。
- Pinia store 使用 setup 写法(`defineStore('xxx', () => { ... })`)。
- 样式用 SCSS 局部 scoped;**v1.7 起为冰川蓝高级风**(OpenAI / Apple / NASA 风),通过 CSS 变量取色(定义在 `styles/global.scss`):
  ```
  --c-primary:       #0284c7  冰川蓝(按钮/链接)
  --c-primary-deep:  #0c4a6e  深海蓝(标题/强调)
  --c-primary-light: #38bdf8  亮蓝(高亮)
  --c-primary-soft:  #e0f2fe  极浅冰雾(悬停/选中)
  --c-primary-glow:  rgba(2,132,199,.15)
  --c-accent:        #475569  石板灰(辅色)
  --c-accent-soft:   #f1f5f9
  --c-bg:            #f8fafc  苹果浅灰白
  --c-card:          #ffffff
  --c-text:          #0f172a  深蓝黑(主文字)
  --c-text-soft:     #475569  次文字
  --c-text-dim:      #94a3b8  弱文字
  --c-divider:       #e2e8f0
  --c-border:        #cbd5e1
  ```
- **设计原则(高级感关键)**:
  - **少用发光**:统一用 `--shadow-sm/md/lg` 苹果层叠柔和阴影
  - **避免大字距**:`letter-spacing` 用 0 或 .5px,不用 2-4px 的"科技大屏"字距
  - **圆角统一**:卡片 10px、按钮/标签 6-8px
  - **字体**:`-apple-system, BlinkMacSystemFont, "SF Pro Text"`(全局)
  - **数字**:`font-feature-settings: "tnum"` 让数字等宽 + 整齐
- 在 SCSS 里直接 `color: var(--c-primary)` 使用 —— **不要硬编码颜色十六进制**。

### Git(若启用)
- 提交格式:`feat(模块): xxx` / `fix(模块): xxx` / `docs: xxx` / `chore: xxx`。
- 一次提交一件事,不要把"功能+重构+文档"塞一个 commit。

---

## 9. 常见任务速查

### 加一张新表
1. `schema.sql` 加 `CREATE TABLE IF NOT EXISTS ...`
2. 加 `entity/XxxPO.java`、`mapper/XxxMapper.java`、`service/XxxService.java` + Impl
3. 删本地 `data/china_data.db` 重启
4. 文档对应章节追加

### 加一个前台页面
1. `views/front/XxxView.vue`
2. `router/index.ts` 在 `FrontLayout` children 加路由,`meta.tab = 'xxx'`
3. `layouts/FrontLayout.vue` 的 `tabs` 数组加一项(label / icon / path)
4. `docs/02-产品原型.md` 补线框

### 加一个后台管理页
1. `views/admin/XxxMgmtView.vue`
2. `router/index.ts` 在 `AdminLayout` children 下加路由,**保留 `meta.auth: true` 由父级继承**
3. `layouts/AdminLayout.vue` 的 `el-menu` 加一项
4. API 调用路径 `/api/admin/xxx`(自动鉴权)

### 改默认管理员密码
- 改 `application.yml`:`china-data.security.default-admin.password`
- **仅首次有效**:已存在的 admin 不会被改,需要手动在 `sys_user` 表更新或加管理 API

### 让前端打包后被后端托管
- `vite.config.ts` 已配 `outDir: ../backend/src/main/resources/static`
- `WebConfig.addResourceHandlers` 把 `/assets/**` 指到了 `classpath:/static/assets/`
- `SpaForwardController` 把 `/`、`/country-structure`、`/admin/**` 等转发到 `index.html`
- **如果加了新的前台路由**,记得在 `SpaForwardController` 的 `@GetMapping` 列表里追加(否则刷新会 404)

---

## 10. 不要做的事

- ❌ **不要把"后台管理"按钮放回前台首页**(架构约束,管理员要走 `/admin` 独立入口)。
- ❌ 不要在 Controller 直接拼 SQL —— 走 Mapper / MyBatis-Plus 条件构造器。
- ❌ 不要在 Service 里捕获异常然后吃掉,要么不 catch,要么 catch 后 `throw new BizException(...)`。
- ❌ 不要给业务表加无意义的 `version` 乐观锁(SQLite 单连接池,没必要)。
- ❌ 不要为了"未来可能用到"提前抽接口/抽基类;遵守 YAGNI。
- ❌ 不要写中文注释"// 这里 + 1 是因为..."—— 把原因放进 commit message 或 PR 描述。
- ❌ 不要混用 `axios` 和 `fetch`;统一用 `@/api/request.ts` 实例。

---

## 11. 联调 & 调试

| 现象 | 排查 |
|---|---|
| 启动报 `Failed to load driver org.sqlite.JDBC` | 检查 `pom.xml` 有 `sqlite-jdbc` 依赖,Maven 仓库未下完整 |
| 启动报 `database is locked` | 关掉占用 db 的工具(DB Browser for SQLite 等),或检查 `journal_mode=WAL` 是否生效 |
| 401 未登录 | 浏览器 `localStorage` 删 `china_data_token` 重新登录;后端 secret 改了所有旧 token 失效 |
| Vue 路由刷新 404 | 看 `SpaForwardController` 是否覆盖了新路径 |
| GeoJSON 加载失败 | 外网不可达 → `geo_cache` 没缓存;手动跑 `curl https://geo.datav.aliyun.com/areas_v3/bound/100000_full.json` 验证 |
| 上传照片 413 | `application.yml` 的 `spring.servlet.multipart.max-file-size` |

---

## 12. TODO / 占位模块

| 模块 | 状态 | 说明 |
|---|---|---|
| 历史沿革 | 📋 预留 | 表 `history_event` 已建,前后台占位页已有,内容采集待补 |
| 数据导入/导出 Excel | ❌ 未迁移 | 原 Python 项目有 `import_export.py`,可后续迁移 |
| 行政区爬取(乡镇/村) | ❌ 未迁移 | 原 `crawler.py` 异步爬取 4/5 级,目前手工录入 |
| 角色/权限细分 | ❌ | 当前只有 admin 单角色,如需 RBAC 需扩展 `sys_user.role` + 资源表 |

---

## 13. 版本变更

### v1.7(2026-05-14)
- **整体换色 v5**:薄荷清新 → **冰川蓝高级风(OpenAI · Apple · NASA)**
  - 主色 `#0284c7` 冰川蓝,文字 `#0f172a` 深蓝黑,背景 `#f8fafc` 苹果灰白
  - **明显去除发光阴影、大字距、卡通渐变**,改用苹果层叠柔和阴影 + 极小字距 + 数字等宽
  - 顶栏:磨砂玻璃 + 简洁文字按钮(Tab 激活态:浅蓝色块,无发光)
  - 登录页卡片:去四角发光装饰、按钮去渐变 → 纯色冰川蓝
  - ECharts visualMap:浅冰蓝 → 深蓝(`#e0f2fe → #0284c7`)
  - 雷达扫描放慢、降透明度、变蓝色
  - HUD 角标改为磨砂玻璃感小标签,不再发光

### v1.6(2026-05-14)
- **整体换色 v4**:深空科技 → 薄荷清新(白底 + 翡翠绿 + 天青)(v1.7 又换冰川蓝)
  - 主色 `#10b981` 翡翠绿,副 `#06b6d4` 天青;背景 `#f0fdfa` 薄荷白
  - 整套通过 CSS 变量定义,各组件硬编码深色已全部批量替换为浅色版
- **新增:实时天气大屏系统**
  - 后端 `WeatherService` + `/api/weather` + `/api/weather/overview`,内存缓存 60s
  - 多源支持:`application.yml` 配 `china-data.weather.provider`:`mock`(默认,无 key 即可)/ `openweather` / `qweather`
  - 真接入只需填 `WEATHER_API_KEY` 环境变量 + 改 `provider`,代码无需改
  - 首页右下角"统计排行"→ 改为「实时天气」面板:当前节点大卡(emoji + 温度 + 体感/湿度/风) + 全国主要省份列表
  - 前端 3s 轮询(后端缓存兜底,不会真打外网 60s 一次)
  - 标题右侧 `● LIVE · Ns` 倒计时小动画
- **地图大屏动画**:
  - 中心**雷达扫描**(`conic-gradient` + 旋转动画)+ 3 道光环
  - 地图 ECharts 叠加 `effectScatter` 系列:**每个省会一个发光天气图标**,带 ripple 波纹(全国级显示 34 个,省级显示 1 个)
  - 角落 HUD 标签:左上 `⎡ 区域 REAL-TIME`、右下 `N STATIONS ⎦`
- **WeatherDTO 字段**:adcode / city / lng / lat / temp / feelsLike / weather / icon(emoji) / humidity / windDir / windSpeed / updatedAt / source

### v1.5(2026-05-14)
- **整体换色 v3**:浅色质感 → 深空科技(黑底 + 青光 + 冰白)(v1.6 又换回浅色)
  - 主色 `#22d3ee` 亮青 + `#06b6d4` 青;副 `#f0abfc` 紫粉
  - 页面底深太空 `#050a18`,带网格纹理 + 青蓝径向光晕
  - `.glass-panel` 改回深色玻璃(带四角青光装饰)
  - 所有 ECharts(地图 / 排行柱状 / 思维导图)tooltip、label、line、area 都改为深空青风
  - Element Plus 表格 / 弹窗 / 输入框 全部覆盖深色主题
  - 后台所有 card 改为深色玻璃,文字色用 CSS 变量

### v1.4(2026-05-14)
- **整体换色 v2**:深色科技风 → **浅色质感(白底 + 紫粉渐变)**(v1.5 又换回深色)
  - 主色:`#8b5cf6`(紫罗兰)+ `#f43f5e`(玫粉)
  - 在 `styles/global.scss` 用 CSS 变量统一定义,各组件已替换硬编码颜色
- **修复 #1**:`MindMap` 在对话框/标签页切换后只渲染左上角一小块 → 加 `ResizeObserver` 监听容器尺寸,自动 `chart.resize()`
- **修复 #2**:后台单位列表点"人员"按钮弹窗体验不好 → 改为切换为**内联 persons 视图**(中间区域同布局),保留前台依然弹窗
  - 新组件 `PersonMindMap.vue`(纯思维导图)
  - `PersonMindMapDialog.vue` 包一层 dialog 给前台用
  - 后台 `OrgMgmtView` 加 `mode='persons'` 状态:中间区域显示该单位下属的人员关系图;点击人员节点 → 右侧编辑表单;顶部"+ 添加人员"按钮;面包屑显示当前单位
- **MindMap 配色更新**:浅色 label 底 + 紫色边 + 紫色连线 + 浅紫到深紫的视觉变量(visualMap)

### v1.3(2026-05-14)
- **布局**:架构页去掉左侧栏,**"国家架构 / 个人架构"切换 + 导航路径** 全部上移到顶部一行
- **思维导图**:`MindMap` 默认改回 `collapsible: true`,`initialDepth: 2`,默认就是"点击展开/折叠"的常规行为
- **省级实体特殊处理**:点击具体省份(如「广东省」「新疆维吾尔自治区」)**不再展开思维导图**,而是切换为**单位列表视图**(新组件 `UnitListView`)
- **单位列表视图**(深色科技风,前后台共用):
  - 按 4 大分类(政府工作部门/派出机构/直属事业单位/其他重要机构)分组展示
  - 每行:单位名称 / 单位官网(可点跳转)/ 人员组成(按钮 → 弹窗)/ 位置(adcode → 跳地图首页)/ 备注
  - 后台模式(`:editable="true"`)额外有 编辑 / 删除 / + 新增单位 / + 新增分类 按钮
- **人员关系图**(新组件 `PersonMindMapDialog`):
  - 在单位行点「人员组成」打开弹窗
  - 内嵌 `MindMap`,以单位节点为根,展示其下属人员子树
  - 节点支持头像:`org_node.photo` 字段不空时,`MindMap` 用 `symbol: 'image://...'` 显示
- **数据模型**:
  - `org_node` 加 `photo` TEXT 字段
  - SeedRunner `migrateSchema` 自动 ALTER 加列
  - **不会自动重灌**已有的 entity 数据;**想要看到新的"人员节点"示例,需要删 `data/china_data.db` 重启**
- **后台 OrgMgmtView 同步**:
  - 中间区域同前台:思维导图 ↔ 列表视图自动切换
  - 编辑面板加 `头像/照片` 字段,支持 URL 直填 + **「上传」按钮调用 `/api/admin/photo`** 直接上传图片
- **点击行为变更**:
  - 普通节点 → ECharts 内置展开/折叠
  - **省级实体** → 切换列表视图
  - 人员/单位实体 → 单击不再打开官网(避免误操作),改在列表里点"官网"按钮跳转

### v1.2(2026-05-14)
- **重命名**:顶部 Tab "国家结构" → **"架构"**;前台二级 segmented "政府组织架构 / 人员组织架构" → **"国家架构 / 个人架构"**
- **架构数据模型重写**:
  - `org_node` 表加 3 字段:`node_type`(category/entity)、`region_adcode`、`link_url`、`icon`
  - **删除** `org_member` 表及所有 Java/前端代码 —— 成员现在统一存在 org_node 里(node_type='entity')
  - `SeedRunner` 增加 `migrateSchema()`,老库自动 ALTER 加新列
  - `SeedRunner` 检测库中是否有 `node_type='entity'` 节点,没有视为旧版数据 → 清空 `org_node` 重灌
- **多层级种子数据**:政府架构含 5 层:中国 → 中央/省级行政区 → 省/直辖市/自治区/特别行政区 → 34 个具体省级行政区 → 4 大机构分类(政府工作部门/派出机构/直属事业单位/其他重要机构)→ 具体厅局部门;新疆/北京/广东 已写完整模板,其他省份在后台按模板补充
- **API 变更**:`GET /api/org/tree?type=gov&rootId=N` —— rootId 不为空时返回子树(单个 OrgNodeDTO);新增 `GET /api/org/node/{id}` 取单节点;**删除** `/api/org/members*` 和 `/api/admin/org/member*`
- **前台 `CountryStructureView` 重写**:
  - 去掉右侧栏,中间思维导图占满
  - 左侧改"国家架构 / 个人架构"切换 + **导航路径(面包屑)** + 返回上级按钮
  - 点击节点 → 切换思维导图的根为该节点(基于内存树本地裁剪,无需再请求)
  - 真叶子(无子节点)如带 `linkUrl` 则打开新窗口;有 `regionAdcode` 显示"在地图中查看"
- **后台 `OrgMgmtView` 重写为思维导图模式**:
  - 中间 MindMap(同前台样式)
  - 右侧编辑面板,支持选中节点直接编辑 + 「+ 添加子节点」+ 删除
  - 支持设置 `nodeType`(分类/实体)、`regionAdcode`、`linkUrl`、`icon`

### v1.1(2026-05-14)
- **修复**:首页右侧"下级区域"列表过长无法滚动 → `.children-panel` 加 `max-height: 42%` + `ul.scroll overflow-y:auto`
- **修复**:下钻后左侧概览全 0(因为 user 树尚未灌入市/区) → `statCards` 直接子级数改用 `currentGeo.features.length`
- **增强**:统计排行默认选中 `GDP`(若可选字段含),否则 `人口` → `面积`
- **修复**:末级节点 GeoJSON 拉不到时弹错 toast → `request.ts` 增加 `silent` 选项,`fetchGeoJson` 静默 fallback 到实景
- **修复**:`MindMap` 点击事件用错误的 `dataType==='node'` 判断 → 改为判 `params.data.name`
- **新增**:`org_member` 表 + API:`GET /api/org/members`、`POST /api/admin/org/member`、`DELETE /api/admin/org/member/{id}`
- **新增**:前台 `CountryStructureView` 右侧显示该层级的"成员/实例"卡片,有 `link_url` 可点开链接,有 `region_adcode` 可跳地图
- **新增**:后台 `OrgMgmtView` 在节点编辑器下方增加成员表格 + 增删改弹窗
- **新增**:`HomeView` 支持 `?goto=adcode` query 参数,跨页跳转钻取
