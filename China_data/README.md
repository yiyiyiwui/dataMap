# 全国信息查看平台(重构版)

> Spring Boot 3 + JDK 21 + Vue 3 + Vite + SQLite,前后端 + 数据库一体化项目

## 目录结构

```
China_data/
├── docs/                # 需求分析、PRD、产品原型、前后端技术文档
├── backend/             # Spring Boot 3 后端(JDK 21,Maven)
├── frontend/            # Vue 3 + Vite + TS + Element Plus + ECharts
├── data/
│   ├── china_data.db    # SQLite 数据库(首次启动自动生成)
│   └── photos/          # 上传照片的物理目录
└── README.md
```

## 功能模块

前台(顶部 Tab 切换):

- 🗺️ **首页** — 行政区数据地图(原系统功能,完整迁移)
- 🏛️ **国家结构** — 政府组织架构 / 人员组织架构思维导图(新增)
- 🏆 **排行榜** — 医院 / 学校 / 企业 / 景区 / 生态等多维排行(新增)
- 📜 **历史沿革** — 预留模块

后台(独立访问 `/admin`,不在前台 Tab 显露):

- 区域节点管理(树形 CRUD + 自定义字段 + 照片)
- 组织架构管理
- 排行榜维度/条目管理
- 历史沿革管理
- 默认账号:`admin` / `admin123`(首次启动自动创建)

## 一、开发模式

> 需要本机有 **JDK 21+**、**Maven 3.9+**、**Node.js 18+**(推荐 20+)

### 1. 启动后端

```bash
cd backend
# 用 IDE 直接运行 ChinaDataApplication 也可
mvn spring-boot:run
```

后端启动后:

- 自动建表(`backend/src/main/resources/db/schema.sql`)
- 自动导入根节点 + 34 省级、组织架构、排行榜种子数据
- 自动创建默认管理员
- API: `http://localhost:8080/api/...`
- 上传照片访问: `http://localhost:8080/msg/<filename>`

### 2. 启动前端

```bash
cd frontend
npm install
npm run dev
# 访问 http://localhost:5173
```

前端 `/api`、`/msg` 通过 Vite 代理到 `8080`,无需关心跨域。

## 二、生产打包(一份 jar 跑全部)

### 1. 构建前端,产物直接打入后端 resources/static

```bash
cd frontend
npm install
npm run build              # outDir 已指向 ../backend/src/main/resources/static
```

### 2. 打包后端

```bash
cd backend
mvn clean package -DskipTests
```

得到 `backend/target/china-data.jar`。

### 3. 运行

```bash
java -jar backend/target/china-data.jar
# 默认监听 8080
```

打开浏览器:

- 前台:`http://localhost:8080/`
- 后台:`http://localhost:8080/admin/login`

## 三、配置项(application.yml)

| 配置 | 默认 | 说明 |
|---|---|---|
| `server.port` | 8080 | HTTP 端口 |
| `spring.datasource.url` | `jdbc:sqlite:../data/china_data.db` | SQLite 文件路径(相对工作目录) |
| `china-data.storage.photo-dir` | `../data/photos` | 照片存放目录 |
| `china-data.security.jwt.secret` | (内置默认) | JWT 密钥,**生产请覆盖** |
| `china-data.security.default-admin.password` | `admin123` | 首次启动管理员密码 |

支持通过环境变量覆盖:

```bash
CHINA_DATA_DB=/var/app/china.db \
CHINA_DATA_PHOTO_DIR=/var/app/photos \
JWT_SECRET=please-change-me \
java -jar china-data.jar
```

## 四、API 列表

详见 `docs/04-后端技术文档.md`。

## 五、与原系统差异

| 项 | 原 | 现 |
|---|---|---|
| 技术栈 | Python Flask + 原生 JS | Spring Boot 3 + Vue 3 + TS |
| 数据库 | SQLite | SQLite(沿用) |
| 后台入口 | 首页右上角按钮 | **独立 URL `/admin`** |
| 鉴权 | 无 | JWT |
| 顶部 Tab | 无 | 首页/国家结构/排行榜/历史沿革 |
| 国家结构 | 无 | 思维导图,后台可编辑 |
| 排行榜 | 临时:从节点字段算 | 独立模块,后台可编辑 |
| 历史沿革 | 无 | 预留 |
