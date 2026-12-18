# 社团活动管理系统

这是“基于 Spring Boot 的社团活动管理系统”的当前实现，采用前后端分离架构，已完成三角色核心业务流程，并补充账号与社团状态管理、社团 Logo、个人头像和站内消息。

## 1. 已实现功能

- 角色首页：管理员查看待审活动及管理概况，负责人查看负责社团、待审入社申请与未结束活动，学生查看社团与参与记录并浏览近期公开活动；共用快捷入口和最近消息，兼有多个角色时保留对应入口，访客可浏览活动并登录或注册。
- 已登录用户：查看个人资料、修改本人姓名、维护本人头像、验证原密码后修改密码并注销所有会话；分页查看本人消息、筛选已读／未读、标记单条或全部已读。
- 学生：注册、登录、浏览社团与活动、申请入社、查看我的入社申请与审批结果、查看我的社团及身份、普通成员退社、报名/取消报名、查看个人报名及活动取消说明、提交及查看本人评价。
- 社团负责人：审批入社申请、查看社团成员名单并移除普通成员、维护本人负责社团 Logo、创建与提交活动、撤回审核、开始前取消活动并处理报名、查看报名名单、逐人签到、按活动查看评分和文字反馈。
- 系统管理员：创建与编辑社团、启用／停用社团、交接负责人、封禁／解封其他账号、审核活动、按活动查看评价数与平均分、查看已有累计统计和 ECharts 图表。
- 后端规则：重复申请/报名限制、负责人数据范围、活动时间与状态校验、签到和评价资格校验。

## 2. 技术栈

- 后端：Java 21、Spring Boot 3.5、MyBatis-Plus、Sa-Token、MySQL、JUnit 5、H2。
- 前端：Vue 3、Vite、Vue Router、Axios、Element Plus、ECharts、Vitest。
- 认证说明：项目使用较轻量的 Sa-Token；`spring-security-crypto` 只用于 BCrypt 密码哈希，并未启用 Spring Security 登录体系。

## 3. 目录结构

```text
club-activity-management/
├── club-server/   Spring Boot 后端
├── club-web/      Vue 3 前端
└── README.md      本说明
```

## 4. 运行前提

- JDK 21
- Maven 3.6.3—3.x
- MySQL 8.x
- Node.js 22.12+（22.x）、24.x 或 26+ 与 npm（Vitest 5 的版本要求）

先在 MySQL 中建库：

```sql
CREATE DATABASE IF NOT EXISTS club_activity
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

开发配置默认使用 `root/123456` 连接本机 MySQL；本地默认值仅用于开发。若账号不同，可设置：

```powershell
$env:CLUB_DB_USERNAME = "你的用户名"
$env:CLUB_DB_PASSWORD = "你的密码"
```

也可用 `CLUB_DB_URL` 覆盖完整 JDBC 地址。配置位置是 `club-server/src/main/resources/application-dev.yml`。

## 5. 启动项目

先启动后端：

```powershell
cd club-server
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"
```

后端地址为 `http://localhost:8080`。首次启动会自动创建数据表、三个角色以及 dev profile 的本地演示管理员：

- 账号：`admin`
- 密码：`admin123`

该账号只用于本地演示。密码来自 `CLUB_DEMO_ADMIN_PASSWORD`（dev 默认 `admin123`）；其他 profile 未显式配置 `club.demo-admin.password` 时不会创建该账号。

再开一个终端启动前端：

```powershell
cd club-web
npm ci
npm run dev
```

浏览器打开 Vite 输出的地址（通常是 `http://localhost:5173`）。开发服务器会把 `/api` 请求代理到后端 8080 端口。

## 6. 推荐演示顺序

1. 注册两个十位数字学号账号，例如负责人候选人 `2026000001`、普通学生 `2026000002`。
2. 管理员登录，先在“用户管理”中确认账号，再到“社团管理”按学号或姓名搜索并选择负责人。
3. 学生登录，在“社团列表”提交入社申请。
4. 负责人重新登录，在“入社审批”通过申请。
5. 负责人在“活动管理”创建活动并提交审核。活动详情应写明流程和安全安排，时间顺序必须是“报名开始 < 报名截止 < 活动开始 < 活动结束”。若被驳回，可根据驳回理由编辑后重新提交。
6. 管理员在“活动审核”通过活动。
7. 学生在“活动列表”报名。
8. 负责人在“活动签到”选择本人负责且正在进行的活动，查询名单并签到。
9. 活动结束后，学生在“我的报名”提交 1—5 分评价。
10. 管理员在“统计看板”查看人数和社团活动分布。

`club-server/src/main/resources/db/seed.sql` 是可选教学脚本：注册 `2026000001` 后可以手动执行它，快速创建示例社团。正常演示更推荐走页面流程，因为这正是需要展示的核心业务。

### 完整演示数据

需要快速填充所有页面时，请先按上文初始化数据库表结构，再在停止后端后执行：

```powershell
mysql -u root -p --default-character-set=utf8mb4 club_activity --execute="source club-server/src/main/resources/db/reset-demo-data.sql"
```

该脚本会清除 `club_activity` 当前业务数据并重建以下本地演示账号，密码统一为 `admin123`：

| 账号 | 姓名 | 角色与用途 |
|---|---|---|
| `admin` | 系统管理员 | 用户查询、社团管理、活动审批、统计看板 |
| `2026000001` | 林晨 | 人工智能协会和摄影协会负责人 |
| `2026000002` | 周扬 | 羽毛球协会负责人 |
| `2026000003` | 陈曦 | 青年志愿者协会负责人 |
| `2026000004` | 王雨 | 普通学生，含报名、签到和评价数据 |
| `2026000005` | 李明 | 普通学生，含成员和活动记录 |
| `2026000006` | 赵悦 | 普通学生，含待审申请和签到数据 |
| `2026000007` | 孙浩 | 普通学生，含待审申请和活动记录 |
| `2026000008` | 刘佳 | 普通学生，含被驳回的入社申请 |

活动时间按脚本执行时刻动态生成；活动广场默认展示未结束活动，可切换阶段或查看全部、已结束活动，负责人页面还会展示草稿、待审核和已驳回活动。执行脚本后约 2 小时内，周扬可在“活动签到”中直接选择“羽毛球新生交流赛”完成一条签到；林晨当前没有进行中活动时，页面会明确提示。孙浩账号有一条可评价的已签到活动。脚本可以重复执行，每次都会恢复到同一组演示数据规模。

## 7. 运行测试

后端测试使用 H2，不依赖本机 MySQL：

```powershell
cd club-server
mvn verify
```

前端工具测试及生产构建：

```powershell
cd club-web
npm run lint
npm test -- --run
npm run build
npm audit
```

接口也可以用 Apifox 测试。登录接口成功后，把响应中的 token 配置到请求头 `satoken`，即可调用需要登录的接口。

## 8. 常见问题

- 后端提示数据库连接失败：确认 MySQL 已启动、库已创建、账号密码正确且账号有建表权限。
- 从未包含活动取消字段的版本升级：停止服务并备份数据库，确认 `activity_info` 尚无 `cancel_reason`、`cancelled_at` 两列后，一次性执行 `club-server/src/main/resources/db/migrate-activity-cancellation.sql`，再启动新版。脚本只加可空列，保留现有数据；新库使用当前schema无需再执行。代码回滚不撤销已经取消的活动或恢复报名，保留新增列和取消记录，业务恢复需另行确定范围。
- 从 2026-11-10 早期草稿版本升级：空库可直接删除后重建；若已保存演示数据，请先停止后端、备份数据库，再手动执行 `club-server/src/main/resources/db/migrate-draft-to-mvp.sql`，完成后重新启动。它会补齐索引和“每人每社团最多一条待审申请”约束。
- 页面提示 401 或跳回登录：登录状态已失效，重新登录；请求头名称必须是 `satoken`。
- 创建社团时找不到负责人：确认学生已完成注册且账号处于启用状态，再用十位学号或姓名搜索。已经负责其他社团的学生仍可被选择。
- 活动不能报名：必须已通过管理员审核，当前时间处于报名区间，并且仍有名额。
- 评价按钮不可用：只有已签到、活动已经结束且尚未评价的报名记录可以评价。
- Vite 构建提示 chunk 较大：当前前端全量引入 Element Plus；路由和统计页已按需加载，后续可针对实际加载耗时继续拆分组件与图表。提示不等于构建失败。

## 9. 当前功能边界与文档

当前没有实现公告、操作日志、Excel 导出、推荐算法、Redis 和微服务。站内消息已实现三类业务结果通知，不包含实时推送或定时提醒。

项目文档：[需求分析](../docs/需求分析.md)、[系统设计](../docs/系统设计.md)、[数据库设计](../docs/数据库设计.md)、[接口设计](../docs/接口设计.md)、[测试说明](../docs/测试说明.md)。

[后续功能分阶段开发方案](后续功能开发方案.md)记录已完成五项扩展的实施边界及完成情况。早期《后续功能开发建议》为历史讨论材料，其中的“现状”、优先级和拟定规则不代表当前实现；功能与验收以本说明及上述项目文档为准。


## 10. 工程规范与部署配置

业务模块按 controller → service 接口 → service/impl → mapper 分层，角色与业务状态由枚举统一定义。所有可增长列表使用服务端分页，data 包含 records/total/page/size；阶段筛选在分页前执行。架构与工程约束见[系统设计](../docs/系统设计.md)，接口协议见[接口设计](../docs/接口设计.md)。

应用不默认启用开发配置。开发使用上述显式 dev 命令；部署使用 prod，并设置 CLUB_DB_URL、CLUB_DB_USERNAME、CLUB_DB_PASSWORD：

```powershell
java -jar club-server/target/club-server-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

prod 关闭自动建表，部署前通过受控 SQL 准备 schema，不创建演示管理员；数据库升级不依赖 CREATE TABLE IF NOT EXISTS 修改旧表。业务时区默认为 Asia/Shanghai，可使用 CLUB_TIME_ZONE 配置；演示 SQL 使用东八区，应与演示环境保持一致。

后端 mvn verify 包含 Java/Maven 版本校验、Checkstyle、测试和打包。前端 npm ci 根据 lockfile 安装，npm run lint 执行 ESLint，Vitest 覆盖请求、表单、分页和组件资源释放。H2 测试不替代部署 MySQL 的并发和迁移验收；索引升级文件为 `club-server/src/main/resources/db/migrate-engineering-indexes.sql`，旧库一次执行，新库 schema 已包含相同索引。

管理员可在用户管理封禁或解封其他账号。封禁使已有会话失效，账号与历史数据保留；解封后需重新登录。

管理员可在社团管理启用／停用社团；停用后公开社团隐藏且负责人不能继续操作，历史数据保留。停用前请在线下完成沟通和活动收尾，系统不自动取消活动或处理申请。

社团Logo由现任负责人在“我的社团”维护，支持JPG/PNG、最大2MB。图片目录通过 `CLUB_UPLOAD_IMAGE_DIR` 配置，默认相对后端启动目录的 `./uploads/images`；部署需持久保存该目录，并将 `/uploads/images/` 转发到后端。开发Vite已提供代理。

个人资料支持本人头像上传、更换、移除，使用与Logo相同的格式和大小限制。登录用户信息和管理端用户列表带可空 `avatarUrl`。

站内消息支持入社审批结果、活动审核结果及活动取消通知。所有登录角色在“我的消息”分页查看本人通知，顶部显示未读数，可标记单条或全部已读。不补发历史消息，不做实时推送。演示重置脚本已包含消息表。

### 后续功能的旧库升级（一个文件）

使用 [migrate-followup-features.sql](club-server/src/main/resources/db/migrate-followup-features.sql) 一次完成本次升级：给club_info增加logo_url、给sys_user增加avatar_url，并创建notification消息表。账号与社团状态字段原本已有，无需另加。

执行顺序：停止后端 → 备份项目库 → 在数据库工具中选中目标库（开发默认club_activity）→ 打开并执行该SQL文件全部内容 → 启动新版后端。文件不包含USE，不会自动切换或创建项目数据库；作用于执行时选中的库。现有用户、社团和活动记录保留。

新库直接使用当前schema.sql，不执行此升级脚本。若此前已经执行原三个分项脚本，本次升级已完成，无需再执行合并版。三个分项文件已合并移除，历史版本可在Git中查看。

### 公开活动详情

活动广场向所有访问者提供详情抽屉，展示完整安排、人数上限及时间。仅当前审核通过活动可公开查看；报名资格、重复报名和容量由报名接口最终校验。详情加载失败可重试，关闭或换活动后忽略旧响应。

管理员首页“已通过活动”跳转 `/activities?phase=ALL`，包含已结束的已通过活动。广场阶段与 URL `phase` 同步，普通菜单和非法值默认“未结束”，阶段变更重置分页。

数据统计保留启用社团的已通过活动计数，超过12个社团使用底部滑块浏览全部数据；悬浮展示完整名称和数量。空数据与加载失败分别呈现，失败可重试。
