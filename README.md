# 基于边缘智能节点的口罩佩戴合规检测与帽饰穿搭辅助系统

> 项目周期：2026-12-21 ~ 2026-12-28
>
> 技术栈：Spring Boot 2.7.18 + MyBatis-Plus 3.5 + MySQL 8 + Vue 2 + Element UI + ECharts 4 + 商汤 SenseNebula-AIE 边缘智能节点

## 项目简介

对接商汤 SenseNebula-AIE 智能边缘节点（HTTP 接口 257 登录、1037 人脸抓拍查询、774 布控结果推送、516 相机查询等），实现：

- **口罩佩戴合规检测**：`st_respirator` 三态映射（规范佩戴 / 露鼻 / 未佩戴），入库触发器自动生成判定 `mask_check`、违规告警 `mask_alert` 与每日统计 `stat_daily`；
- **口罩告警处理**：未处理/已处理、露鼻/未佩戴筛选，标记处理（`/api/alerts`）；
- **人像识别**：白名单命中 / 黑名单告警 / 陌生人（未命中）/ 活体·非活体（`alive_type`），人像告警 `person_alert`（`/api/persons`）；
- **帽饰穿搭建议**：基于人体抓拍的帽型 `cap_style` × 上装颜色 `coat_color` 生成穿搭建议（`/api/outfit`）；
- **统计分析看板**：口罩合规率、近 N 天趋势、分时分布、帽型分布、人群画像（性别/年龄/表情）、白名单命中排行；
- **抓拍图片**：优先读后端 `uploads/`（774 推送落盘），本地没有时 302 到盒子 `/ws/`。

## 目录结构

```
mask-compliance-system/
├── backend/                     # Spring Boot 后端（端口 8099）
│   ├── pom.xml
│   ├── sql/                     # schema.sql + upgrade_v2.sql + upgrade_v3.sql
│   └── src/main/java/com/sangtang/mask/
│       ├── client/              # BoxSessionManager(257 会话) / BoxClient(1037 调用)
│       ├── controller/          # 抓拍 / 口罩告警 / 人像 / 穿搭 / 统计 / 同步 / 推送接收
│       ├── service/             # 抓拍同步、774 推送处理、穿搭规则
│       ├── mapper/  entity/  dto/  config/  task/
│       └── MaskApplication.java
├── frontend/                    # Vue2 + Element UI + ECharts（端口 8080）
│   └── src/
│       ├── views/               # 数据看板 / 抓拍记录 / 口罩告警 / 人像告警 / 穿搭建议 / 统计分析
│       ├── layout/  components/  api/  utils/  router/
└── docs/                        # 需求分析、概要设计、数据库设计、综合展示报告
```

## 快速开始

### 1. 数据库（MySQL 8）

```sql
-- root / 123456（按需改 backend/src/main/resources/application.yml）
source backend/sql/schema.sql       -- 新库一步到位（已含 v2/v3 结构）
-- 已有旧库则依次执行 upgrade_v2.sql、upgrade_v3.sql
```

### 2. 后端

```bash
cd backend
mvn spring-boot:run          # 或 IDEA 运行 com.sangtang.mask.MaskApplication
# http://localhost:8099
```
配置见 `backend/src/main/resources/application.yml`（`box.ip=192.168.1.101`、`box.channel=2`、`box.push-key=KEY`）。

### 3. 前端

```bash
cd frontend
npm install
npm run dev                  # Node 17+ 需先设置 NODE_OPTIONS=--openssl-legacy-provider
# http://localhost:8080  （/api 代理到 http://127.0.0.1:8099）
```

## 主要接口

| 模块 | 接口 |
|---|---|
| 抓拍 | `GET /api/captures`、`GET /api/captures/{id}`、`GET /api/captures/{id}/image`、`GET /api/captures/{id}/frame` |
| 口罩告警 | `GET /api/alerts`、`GET /api/alerts/summary`、`POST /api/alerts/{id}/handle` |
| 人像识别 | `GET /api/persons/summary`、`GET /api/persons/alerts`、`GET /api/persons/alerts/summary`、`POST /api/persons/alerts/{id}/handle` |
| 穿搭建议 | `GET /api/outfit/{recordId}`、`GET /api/outfit/list`、`POST /api/outfit/generate` |
| 统计 | `GET /api/stats/summary`、`/daily`、`/trend`、`/hourly`、`/profile`、`/cap-distribution` |
| 同步/接收 | `POST /api/sync`、`POST /api/session/refresh`、`POST /receiver`（盒子 774/775 推送） |

## 数据链路

```
盒子 192.168.1.101:80
 ├─ 1037 拉取：@Scheduled 每 60s 增量拉取（CaptureSyncTask）
 └─ 774 推送：POST http://<本机IP>:8099/receiver（key/json/snap/snap_frame）
        ↓
capture_record（snap_id 去重）→ 触发器 → mask_check / mask_alert / stat_daily / person_alert
        ↓
/api/** → Vue 前端（数据看板 / 表格 / 图表 / 统计分析）
```