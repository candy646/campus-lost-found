# 校园失物招领平台（Campus Lost & Found）



![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.3-brightgreen)

一个面向校园场景的失物招领平台：学生可以发布「失物求助」或「招领信息」，管理员审核后展示在首页，

失主通过留言联系拾获者，物品归还后可将信息标记为「已归还」。项目采用 **Spring Boot 4 + Java 21 + MySQL 8 + Vue 3**

前后端分离架构，覆盖注册登录、信息发布、审核状态流转、多条件搜索分页、图片上传、数据可视化看板等完整业务闭环。



***

## 一、技术栈



| 层次   | 技术选型                                                                   |
| ---- | ---------------------------------------------------------------------- |
| 后端核心 | Spring Boot 4.1.3、Java 21（JDK 21 LTS）、Spring MVC RESTful JSON 接口       |
| 持久层  | Spring Data JPA（Hibernate 7）、MySQL 8（utf8mb4）                          |
| 安全鉴权 | Spring Security 7 + JWT（jjwt 0.12.6）、BCrypt 密码加密、RBAC 角色（USER / ADMIN） |
| 构建工具 | Maven 3.9+（`pom.xml` 统一管理依赖）                                           |
| 前端   | Vue 3.5 + Vite 7 + Element Plus 2.11 + Axios + Vue Router 4            |
| 图表   | ECharts 6（分类占比、7 日趋势、状态分布）                                             |

> 说明：任务书要求的版本号为 Spring Boot 4.1.11，该版本在 Maven 中央仓库尚未发布，
> 项目使用同一 4.1.x 主线的最新稳定版 
>
> **4.1.3**
>
> ，其余技术要求（Java 21 / MySQL 8 / Maven / 前后端分离）完全一致。

## 二、目录结构



```
campus-lost-found/
├── backend/                         # 后端工程（Spring Boot）
│   ├── pom.xml
│   ├── uploads/                     # 图片上传目录（含内置示例图 seed/）
│   └── src/main/
│       ├── java/com/dianchi/lostfound/
│       │   ├── LostFoundApplication.java
│       │   ├── common/              # 统一响应、分页、异常、业务异常
│       │   ├── config/              # 安全配置、静态资源映射
│       │   ├── controller/          # Auth / Item / Category / Stats / Upload
│       │   ├── dto/                 # 请求与响应对象（record）
│       │   ├── entity/              # User / Item / Category / Message
│       │   ├── repository/          # Spring Data JPA 仓储
│       │   ├── security/            # JWT 工具、认证过滤器、当前用户上下文
│       │   └── service/             # 业务逻辑（认证、信息、留言、统计、文件）
│       └── resources/application.yml
├── frontend/                        # 前端工程（Vue 3 + Vite）
│   ├── package.json
│   ├── vite.config.js               # 开发代理 /api、/uploads -> 8080
│   └── src/
│       ├── api/                     # axios 封装与接口定义
│       ├── components/              # NavBar、ItemCard
│       ├── router/                  # 路由与登录 / 管理员守卫
│       ├── store/                   # 登录态（localStorage）
│       └── views/                   # Home / Login / Register / Publish / Detail / MyPosts / Admin
├── sql/init.sql                     # MySQL 8 数据库初始化脚本（建库建表 + 初始数据）
├── .gitignore
└── README.md
```

## 三、数据库初始化



1. 启动 MySQL 8（默认端口 3306），准备可用的 root 账号；

2. 修改 `backend/src/main/resources/application.yml` 中的数据库账号密码（默认 `root / 123456`）；

3. 执行初始化脚本（脚本会自动建库 `campus_lost_found`、建表并写入演示数据）：



```
mysql -u root -p --default-character-set=utf8mb4 < sql/init.sql
```

脚本包含 6 张表：`sys_user`（用户）、`category`（分类）、`item`（失物 / 招领信息）、`message`（留言）、
`claim`（认领申请）、`notification`（站内通知），

并预置 4 个账号、5 个分类、10 条信息、3 条留言与 2 条认领记录。

## 四、启动方式

### 1. 后端（端口 8080）



```
cd backend
mvn clean package -DskipTests
java -jar target/campus-lost-found.jar
# 或开发模式：mvn spring-boot:run
```

### 2. 前端（端口 5173）



```
cd frontend
npm install
npm run dev
```

浏览器访问 `http://localhost:5173`。Vite 已配置 `/api`、`/uploads` 代理到 8080，前后端联调无需额外配置跨域。

### 3. 默认测试账号



| 角色  | 用户名        | 密码         | 说明           |
| --- | ---------- | ---------- | ------------ |
| 管理员 | `admin`    | `admin123` | 信息审核、数据看板    |
| 学生  | `zhangsan` | `123456`   | 发布信息、留言、标记归还 |
| 学生  | `lisi`     | `123456`   | 同上           |
| 学生  | `wangwu`   | `123456`   | 同上           |

## 五、核心功能与业务闭环



1. **注册 / 登录**：用户名唯一校验、BCrypt 加密存储，登录签发 JWT，前端路由守卫拦截未登录访问；

2. **信息发布**：选择「失物 / 招领」、分类、地点、时间并上传图片，提交后进入 `PENDING`（待审核）；

3. **审核状态流转**：管理员审核 → `PUBLISHED`（已发布）或 `REJECTED`（已驳回）；发布者归还物品后可标记 → `RETURNED`（已归还）；

4. **信息检索**：关键字模糊搜索（标题 / 描述 / 地点）+ 类型 + 分类组合筛选，MySQL 真实分页并与前端分页器联动；

5. **详情与留言**：浏览量自增、站内留言联系拾获者（多表关联 `item` ↔ `message` ↔ `sys_user`）；

6. **我的发布**：按状态筛选、编辑（修改后重新进入待审核）、删除、标记归还；

7. **管理后台**：待审核列表一键通过 / 驳回、全部信息管理（按状态 / 关键字筛选、下架、删除）、用户管理（禁用 / 解禁、重置密码）、审核留痕（审核人、审核时间、驳回理由）+ ECharts 数据看板（分类占比饼图、近 7 天发布趋势折线图、状态分布柱状图）；

8. **认领核验闭环**：失主在详情页提交「认领申请」（物品特征、丢失地点时间、凭证照片）→ 发布者或管理员核验 → 通过后信息自动进入 `RETURNED` 并记录认领人，同一物品的其他待审申请自动关闭并通知；已物归原主的信息在后台只保留「查看」（并显示认领人），不再提供编辑与下架操作；

9. **留言审核**：留言提交后为 `PENDING`，仅本人可见并标注「待审核」，管理员通过后才公开显示，驳回需填写理由；

10. **站内通知**：信息审核结果、留言审核结果、认领申请与核验结果、管理员待办都写入 `notification` 表，顶部铃铛显示未读数并支持一键全部已读。

11. **收藏关注**：详情页可一键「收藏 / 取消收藏」并显示收藏人数，在「我的发布 → 我收藏的」中集中跟进，信息被删除时收藏记录级联清理；

12. **违规举报**：同学可对虚假、广告、过期信息提交举报原因，后台「举报处理」按待处理 / 已下架 / 已忽略筛选，核实后可直接下架并通知举报人，全站未知地址回落到 404 页面。

13. **下架信息保留期**：信息被下架后仅在后台保留 7 天（列表中不再提供查看 / 编辑，只显示「等待发布者重新提交」与剩余天数），期满由定时任务（每日 03:00）自动清除，连带清理留言、认领、收藏与举报记录，并站内通知发布者；管理员可在商品管理页手动触发「清理超期下架」。

14. **失物台账管理**：拾获物品入库建账，登记入库编号（如 `LF-2026-0006`）、存放位置与出库去向；台账页按「在库保管 / 已出库归还 / 全部」查看，物品去向与归还时间、经办人一查便知。

15. **认领核验与归还登记**：管理后台「认领核验」集中处理全站待核验申请，核对失主身份、物品特征与凭证照片后通过（自动登记归还并写入认领人）或驳回（附理由）；「归还登记」记录归还时间、经办人与交接备注，形成可追溯的归还台账。

16. **留言管理**：后台可查看全量留言（按全部 / 待审核 / 已通过 / 已驳回 + 关键字检索），通过后才会公开，违规留言可直接删除并站内通知留言人。

17. **基础数据统计**：数据看板除分类占比、7 日趋势、状态分布外，新增认领成功率、平均审核时效、在库保管数量，以及高发地点 Top5、高发时段分布，可直接用于向学校汇报。

## 六、接口概览



| 方法     | 路径                         | 说明                                                   | 权限       |
| ------ | -------------------------- | ---------------------------------------------------- | -------- |
| POST   | `/api/auth/register`       | 注册                                                   | 公开       |
| POST   | `/api/auth/login`          | 登录，返回 JWT                                            | 公开       |
| GET    | `/api/auth/me`             | 当前登录用户                                               | 登录       |
| GET    | `/api/auth/profile`        | 个人中心资料（含发布 / 认领统计）                                    | 登录       |
| PUT    | `/api/auth/profile`        | 修改昵称、手机号                                             | 本人       |
| PUT    | `/api/auth/password`       | 修改密码（校验原密码）                                          | 本人       |
| GET    | `/api/categories`          | 分类列表                                                 | 公开       |
| GET    | `/api/items`               | 分页 + 多条件查询（type/categoryId/status/keyword/page/size） | 公开       |
| GET    | `/api/items/{id}`          | 详情（浏览量 +1）                                           | 公开       |
| GET    | `/api/items/mine`          | 我的发布（可按状态筛选）                                         | 登录       |
| POST   | `/api/items`               | 发布信息                                                 | 登录       |
| PUT    | `/api/items/{id}`          | 编辑信息（重置为待审核）                                         | 本人 / 管理员 |
| DELETE | `/api/items/{id}`          | 删除信息                                                 | 本人 / 管理员 |
| PATCH  | `/api/items/{id}/status`   | 状态流转（审核 / 标记归还）                                      | 管理员 / 本人 |
| GET    | `/api/items/{id}/messages` | 信息留言列表                                               | 公开       |
| POST   | `/api/items/{id}/messages` | 发表留言                                                 | 登录       |
| POST   | `/api/upload`              | 图片上传（返回可访问 URL）                                      | 登录       |
| GET    | `/api/stats/overview`      | 统计看板数据                                               | 公开       |
| POST   | `/api/items/{id}/claims`   | 提交认领申请（特征 / 丢失地点时间 / 凭证）                              | 登录       |
| GET    | `/api/items/{id}/claims`   | 某条信息的认领申请列表                                          | 发布者 / 管理员 |
| GET    | `/api/claims/mine`         | 我提交的认领申请                                             | 登录       |
| PATCH  | `/api/claims/{id}/review`  | 核验认领（通过 → 信息置为已归还 / 驳回附理由）                           | 发布者 / 管理员 |
| PATCH  | `/api/claims/{id}/cancel`  | 申请人撤回自己的待核验申请（状态置为已撤回，并通知发布者）                          | 申请人      |
| GET    | `/api/notifications`       | 我的站内通知（分页）                                           | 登录       |
| GET    | `/api/notifications/unread-count` | 未读通知数量                                       | 登录       |
| PATCH  | `/api/notifications/{id}/read` | 单条标为已读                                          | 本人       |
| PATCH  | `/api/notifications/read-all` | 全部标为已读                                           | 登录       |
| GET    | `/api/admin/items`         | 全部信息（状态 / 关键字筛选）                                     | 管理员      |
| PATCH  | `/api/admin/items/{id}/status` | 审核 / 下架，记录审核人与理由                                 | 管理员      |
| DELETE | `/api/admin/items/{id}`    | 删除违规信息（级联清理留言与认领）                                    | 管理员      |
| GET    | `/api/admin/messages`      | 留言审核列表                                               | 管理员      |
| PATCH  | `/api/admin/messages/{id}/status` | 留言通过 / 驳回（附理由）                                 | 管理员      |
| GET    | `/api/admin/users`         | 用户列表（用户名 / 昵称 / 手机号检索）                                | 管理员      |
| PATCH  | `/api/admin/users/{id}/enabled` | 禁用 / 解禁账号                                       | 管理员      |
| PATCH  | `/api/admin/users/{id}/password` | 重置密码为 123456                                    | 管理员      |
| POST   | `/api/items/{id}/favorite` | 收藏 / 取消收藏（切换），返回最新状态与收藏数                              | 登录       |
| GET    | `/api/items/{id}/favorite` | 当前用户对该信息的收藏状态与收藏数                                     | 登录       |
| GET    | `/api/favorites/mine`      | 我收藏的信息列表                                              | 登录       |
| POST   | `/api/items/{id}/reports`  | 举报不实信息（附举报原因）                                         | 登录       |
| GET    | `/api/admin/reports`       | 举报列表（待处理 / 已下架 / 已忽略）                                  | 管理员      |
| GET    | `/api/admin/reports/pending-count` | 待处理举报数（侧栏角标）                                  | 管理员      |
| PATCH  | `/api/admin/reports/{id}`  | 处理举报（核实并下架 / 忽略），结果通知举报人                              | 管理员      |
| POST   | `/api/admin/items/cleanup` | 手动清理下架满 7 天的信息（定时任务每日 03:00 自动执行）                       | 管理员      |
| PATCH  | `/api/admin/items/{id}/ledger` | 失物台账登记（入库编号 / 存放位置 / 出库去向）                              | 管理员      |
| PATCH  | `/api/admin/items/{id}/return` | 归还登记（写入归还时间、经办人与备注）                                    | 管理员      |
| GET    | `/api/admin/claims`        | 认领核验列表（可按状态筛选）                                          | 管理员      |
| GET    | `/api/admin/stats/extra`   | 认领成功率、平均审核时效、高发地点与高发时段                                  | 管理员      |
| DELETE | `/api/admin/messages/{id}` | 管理员删除违规留言并通知留言人                                          | 管理员      |

统一响应格式：`{ "code": 0, "message": "success", "data": ... }`，异常由全局异常处理器统一包装。

## 七、进阶加分项（已实现 10 项）



| 序号 | 加分方向            | 本项目实现                                                          |
| -- | --------------- | -------------------------------------------------------------- |
| 1  | RBAC 多角色权限与安全鉴权 | `USER / ADMIN` 双角色、JWT 认证过滤器、`/api/admin/**` 与状态审核接口防越权、前端路由守卫 |
| 2  | 高级多条件搜索与后端分页    | JPQL 动态条件 + 关键字模糊匹配 + `Pageable` 真实分页，前端分页器联动                  |
| 3  | 文件上传预览 / 数据导入导出 | 图片上传持久化到 `uploads/` 并通过 `/uploads/**` 访问，发布页支持上传预览             |
| 4  | 数据可视化统计看板       | ECharts 饼图 / 折线图 / 柱状图展示分类占比、7 日趋势、状态分布                        |
| 5  | 业务流程闭环（认领核验）    | 认领申请 → 凭证照片 → 发布者 / 管理员核验 → 自动置为已归还并记录认领人，其余申请自动关闭          |
| 6  | 站内通知与审核留痕       | `notification` 表 + 铃铛未读数；信息 / 留言 / 认领均记录审核人、审核时间与驳回理由            |
| 7  | 收藏关注与个人中心       | `favorite` 表唯一约束防重复收藏，收藏数展示与「我收藏的」集中管理；个人中心含资料修改、修改密码与发布 / 认领统计 |
| 8  | 违规举报与内容治理       | 同学举报 → 后台待处理角标 → 核实下架（复用下架逻辑，下架后不可由管理员上架）或忽略 → 结果通知举报人；全站 404 兜底 |
| 9  | 失物台账与归还登记       | 入库编号 / 存放位置 / 出库去向台账化，认领核验通过或手动归还登记均留痕（时间、经办人、备注） |
| 10 | 运营数据统计             | 认领成功率、平均审核时效、在库数量、高发地点 Top5 与高发时段分布，支撑向学校汇报与巡查优化 |

## 八、Git 提交说明

仓库按「工程骨架 → 后端业务 → 安全鉴权 → 前端页面 → 文档」分阶段提交，每个 Commit 对应一个可运行的阶段，

便于查看真实开发轨迹：



```
git log --oneline
```

## 九、常见问题



1. **端口占用**：后端 8080、前端 5173，可分别修改 `application.yml` 的 `server.port` 与 `vite.config.js` 的 `server.port`；

2. **图片不显示**：确认后端工作目录为 `backend/`（`uploads` 相对于启动目录），或修改 `app.upload-dir` 为绝对路径；

3. **登录 401**：JWT 默认有效期 24 小时，过期后重新登录即可；

4. **中文乱码**：数据库需使用 `utf8mb4`，JDBC 连接串已指定 `characterEncoding=UTF-8`。