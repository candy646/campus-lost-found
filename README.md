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

脚本包含 4 张表：`sys_user`（用户）、`category`（分类）、`item`（失物 / 招领信息）、`message`（留言），

并预置 4 个账号、5 个分类、10 条信息与 3 条留言。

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

7. **管理后台**：待审核列表一键通过 / 驳回 + ECharts 数据看板（分类占比饼图、近 7 天发布趋势折线图、状态分布柱状图）。

## 六、接口概览



| 方法     | 路径                         | 说明                                                   | 权限       |
| ------ | -------------------------- | ---------------------------------------------------- | -------- |
| POST   | `/api/auth/register`       | 注册                                                   | 公开       |
| POST   | `/api/auth/login`          | 登录，返回 JWT                                            | 公开       |
| GET    | `/api/auth/me`             | 当前登录用户                                               | 登录       |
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

统一响应格式：`{ "code": 0, "message": "success", "data": ... }`，异常由全局异常处理器统一包装。

## 七、进阶加分项（已实现 4 项）



| 序号 | 加分方向            | 本项目实现                                                          |
| -- | --------------- | -------------------------------------------------------------- |
| 1  | RBAC 多角色权限与安全鉴权 | `USER / ADMIN` 双角色、JWT 认证过滤器、`/api/admin/**` 与状态审核接口防越权、前端路由守卫 |
| 2  | 高级多条件搜索与后端分页    | JPQL 动态条件 + 关键字模糊匹配 + `Pageable` 真实分页，前端分页器联动                  |
| 3  | 文件上传预览 / 数据导入导出 | 图片上传持久化到 `uploads/` 并通过 `/uploads/**` 访问，发布页支持上传预览             |
| 4  | 数据可视化统计看板       | ECharts 饼图 / 折线图 / 柱状图展示分类占比、7 日趋势、状态分布                        |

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