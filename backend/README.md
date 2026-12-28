# mask-backend

商汤 SenseNebula-AIE 边缘节点「口罩佩戴合规检测 + 帽饰穿搭辅助」后端（Spring Boot 2.7.18 + MyBatis-Plus 3.5.3.1 + MySQL 8，JDK 17）。

## 启动

1. 建库（MySQL root/123456）——新库用 `schema.sql`（已含 v2 的表/触发器/规则），已有库只需执行升级脚本：
   ```
   mysql -uroot -p --default-character-set=utf8mb4 -e "source D:/Users/lenovo/Desktop/sangtang/mask-backend/sql/schema.sql"
   mysql -uroot -p --default-character-set=utf8mb4 -e "source D:/Users/lenovo/Desktop/sangtang/mask-backend/sql/upgrade_v2.sql"
   mysql -uroot -p --default-character-set=utf8mb4 -e "source D:/Users/lenovo/Desktop/sangtang/mask-backend/sql/upgrade_v3.sql"
   ```
2. IDEA 打开本目录，运行 `com.sangtang.mask.MaskApplication`（端口 8099）。

## 数据链路

```
盒子 192.168.1.101:80
 ├─ 1037 拉取：@Scheduled 每 60s 增量拉取（CaptureSyncTask）
 └─ 774 推送：POST http://192.168.1.204:8099/receiver（multipart: key/json/snap/snap_frame/img）
        ↓
capture_record（snap_id 去重）
        ↓ 触发器
mask_check → stat_daily
        ↓ 触发器（mask_level=1/2）
mask_alert（违规告警，handled=0/1）
        ↓
/api/captures、/api/alerts、/api/outfit、/api/stats/**  →  Vue 前端
```

## 接口

### 口罩合规
| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/captures?pageNum=1&pageSize=10&maskLevel=&channel=&startTime=&endTime=` | 抓拍分页（联 mask_check） |
| GET | `/api/captures/{id}` | 单条详情（含 raw_json） |
| GET | `/api/stats/summary?date=yyyy-MM-dd` | 当日汇总 |
| GET | `/api/stats/daily?startDate=&endDate=` | 按日统计 |
| GET | `/api/stats/cap-distribution` | 帽型分布 |
| POST | `/api/sync?startTime=&endTime=` | 手动触发 1037 拉取 |
| POST | `/api/session/refresh` | 盒子会话强制重登 |
| POST | `/receiver` | 盒子 774/775 推送入口 |

### v2 新增
| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/alerts?pageNum=1&pageSize=10&handled=0&maskLevel=` | 口罩违规告警分页（handled 0未处理/1已处理） |
| GET | `/api/alerts/summary` | 未处理告警汇总（unhandled / nose / none） |
| POST | `/api/alerts/{alertId}/handle?note=已提醒` | 标记告警已处理 |
| GET | `/api/outfit/{recordId}` | 单条抓拍的穿搭建议（无则按规则生成） |
| GET | `/api/outfit/list?pageNum=1&pageSize=10` | 穿搭建议分页 |
| POST | `/api/outfit/generate` | 批量为无建议的抓拍生成穿搭建议 |
| GET | `/api/stats/trend?days=7` | 近 N 天合规趋势 |
| GET | `/api/stats/hourly?date=yyyy-MM-dd` | 某日按小时分布 |
| GET | `/api/stats/profile?date=yyyy-MM-dd` | 人群画像（性别 / 年龄段 / 表情） |

### v3 新增：人像识别
| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/persons/summary?date=yyyy-MM-dd` | 人脸汇总：白名单命中 / 黑名单 / 陌生人 / 活体 / 非活体 + 命中人员排行 |
| GET | `/api/persons/alerts?pageNum=1&pageSize=10&handled=0&alertType=` | 人像告警分页（alertType：1黑名单 2陌生人库 3非活体） |
| GET | `/api/persons/alerts/summary` | 人像告警未处理汇总 |
| POST | `/api/persons/alerts/{alertId}/handle?note=` | 标记人像告警已处理 |

`/api/captures` 新增筛选参数：`identityType`（0陌生人 1白名单命中 2黑名单）、`aliveType`（1非活体 2活体）、`alarmType`、`personName`；返回字段新增 `threshold/libType/aliveType/alarmType/identityType/personName/personGender/personAge/quality`。

身份判定规则（`CaptureSyncService.decideIdentity`）：`alarm_type=2/3` → 陌生人；`alarm_type=1` → `lib_type=1` 黑名单 / 否则白名单命中；无 `alarm_type`（1037）时按 `similarity >= threshold` 判白名单命中，否则陌生人。注意未命中的记录盒子也会填 `person_name`（最相似人名），不能作为命中依据。

## 穿搭规则（OutfitService）

盒子 774 人体推送实际只带 `cap_style`（帽型）与 `coat_color`（上装颜色），没有 `cap_color`，因此规则按「帽型 × 上装颜色」设计，规则文案存于 `advice_rule`（rule_code：`CAP_NONE_*` / `CAP_BASEBALL_*` / `CAP_HAT_*` / `CAP_SAFETY` / `CAP_UNKNOWN`），结果写入 `outfit_advice`。

## 关键配置（application.yml）

- `box.channel=2`（实测人脸抓拍通道）
- `box.push-key=KEY`（与盒子 Web「数据推送」的 Http_Key 一致）
- `server.port=8099`（与盒子推送 Http_Url 的端口一致）
- `box.pull-enabled=true` 控制是否定时拉取