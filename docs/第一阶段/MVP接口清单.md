# 社团活动管理系统 MVP 接口清单

## 一、统一约定

- 基础地址：`http://localhost:8080`
- 请求与响应：JSON
- 登录请求头：`satoken: 登录接口返回的 token`
- 成功响应：`{"code":0,"message":"success","data":...}`
- 角色代码：`STUDENT`、`LEADER`、`ADMIN`
- 时间格式：`yyyy-MM-dd'T'HH:mm:ss`，例如 `2026-11-10T18:30:00`

公开接口不要求登录；其余接口必须携带 token。前端路由守卫只改善交互，真正的权限校验始终以后端为准。

所有增长列表接受 `page`（默认 1）、`size`（默认 10，范围 1—100），并返回：

```json
{"code":0,"message":"success","data":{"records":[],"total":0,"page":1,"size":10}}
```

参数类型或范围错误返回 HTTP 400；所有路径 ID 必须为正数。失败响应保留 `code/message`，HTTP 状态与错误语义一致。已登录账号被停用后，保护接口返回 403；账号不存在返回 401。业务列表以 ID 补齐稳定排序，超出末页返回空 records 并保留 total。

## 二、认证接口

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| POST | `/api/auth/register` | 公开 | 学生注册，默认获得 STUDENT 角色 |
| POST | `/api/auth/login` | 公开 | 登录并返回 token 与用户信息 |
| POST | `/api/auth/logout` | 登录 | 注销当前会话 |
| GET | `/api/auth/me` | 登录 | 获取当前用户 ID、学号、姓名和角色 |

注册请求示例：

```json
{
  "studentNo": "2026000002",
  "realName": "张同学",
  "password": "student123"
}
```

## 三、社团与入社申请

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/api/admin/users?keyword=&page=&size=` | ADMIN | 分页查询用户及角色，包含停用账号 |
| GET | `/api/admin/users/leader-candidates?keyword=&page=&size=` | ADMIN | 分页查询可担任负责人的启用学生 |
| GET | `/api/leader/clubs?keyword=&page=&size=` | LEADER | 分页查询本人负责且启用的社团 |
| GET | `/api/admin/clubs` | ADMIN | 查询社团及负责人姓名、学号等管理信息 |
| GET | `/api/clubs` | 公开 | 查询启用的社团列表 |
| GET | `/api/clubs/{id}` | 公开 | 查询社团详情 |
| POST | `/api/admin/clubs` | ADMIN | 创建社团并指定从注册用户中选择的负责人 |
| POST | `/api/clubs/{clubId}/join-applications` | STUDENT | 提交入社申请 |
| GET | `/api/me/join-applications` | STUDENT | 查看我的入社申请 |
| GET | `/api/leader/join-applications` | LEADER | 查询本人负责社团的全部申请记录 |
| PATCH | `/api/leader/join-applications/{id}` | LEADER | 通过或拒绝申请 |

创建社团请求：

```json
{
  "name": "人工智能协会",
  "description": "技术交流与项目实践",
  "leaderUserId": 2
}
```

审批请求统一使用：

```json
{
  "decision": "APPROVE",
  "reason": "符合条件"
}
```

`decision` 只能为 `APPROVE` 或 `REJECT`；拒绝时必须填写原因。

同一学生被驳回后可以重新申请，每轮申请保留独立记录；数据库只限制同一学生对同一社团同时最多存在一条 `PENDING` 记录。

## 四、活动创建与审核

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/api/activities` | 公开 | 查询已审核通过的活动 |
| GET | `/api/activities/{id}` | 公开 | 查询已发布活动详情 |
| GET | `/api/leader/activities` | LEADER | 查询本人负责社团的活动 |
| POST | `/api/leader/activities` | LEADER | 创建草稿活动 |
| PUT | `/api/leader/activities/{id}` | LEADER | 修改本人负责社团的草稿或已驳回活动 |
| POST | `/api/leader/activities/{id}/submit` | LEADER | 提交管理员审核 |
| GET | `/api/admin/activities/pending` | ADMIN | 查询待审活动 |
| PATCH | `/api/admin/activities/{id}/decision` | ADMIN | 审批活动 |

创建或修改活动请求：

```json
{
  "clubId": 1,
  "title": "人工智能应用交流会",
  "description": "分享课程项目和应用案例",
  "location": "教学楼 A101",
  "capacity": 50,
  "signupStartAt": "2026-11-11T08:00:00",
  "signupEndAt": "2026-11-15T18:00:00",
  "startAt": "2026-11-16T14:00:00",
  "endAt": "2026-11-16T17:00:00"
}
```

`GET /api/activities` 与 `GET /api/leader/activities` 支持 `phase`：`ALL`（默认）、`ACTIVE`、`NOT_OPEN`、`REGISTRATION_OPEN`、`WAITING_START`、`IN_PROGRESS`、`FINISHED`。阶段筛选先于分页执行；公开列表始终只返回已审核通过的活动。`ACTIVE` 包含尚未结束的活动，恰好等于结束时刻仍算进行中。

活动 MVP 中可达的持久化状态为 `DRAFT/PENDING/REJECTED/APPROVED`；报名中、进行中、已结束由后端根据时间动态计算。取消活动属于后续功能，当前活动状态枚举不预先添加不可达状态。

活动修改不能变更所属社团，并且只有该社团负责人可以修改 `DRAFT` 或 `REJECTED` 状态的活动。已驳回活动修改时保留驳回理由，重新提交审核后清除旧理由。

## 五、报名、签到与评价

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| POST | `/api/activities/{activityId}/registrations` | STUDENT | 报名活动 |
| PATCH | `/api/registrations/{registrationId}/cancel` | STUDENT | 取消本人报名 |
| GET | `/api/me/registrations` | STUDENT | 查询我的报名及评价资格 |
| GET | `/api/leader/activities/{activityId}/registrations` | LEADER | 查询对应活动报名名单 |
| PATCH | `/api/leader/registrations/{registrationId}/check-in` | LEADER | 为报名学生签到 |
| POST | `/api/activities/{activityId}/reviews` | STUDENT | 对已结束且已签到活动评价 |

评价请求：

```json
{
  "score": 5,
  "content": "活动组织清晰，内容很有收获。"
}
```

## 六、统计接口

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/api/admin/dashboard` | ADMIN | 用户、社团、活动、报名、签到、评价数量及社团活动分布 |

## 七、建议的 Apifox 调试顺序

1. 注册负责人和学生。
2. 管理员登录，保存 token，创建社团。
3. 学生登录，保存 token，提交入社申请。
4. 负责人登录，审批申请并创建、提交活动。
5. 管理员审核活动。
6. 学生报名；负责人签到；活动结束后学生评价。
7. 管理员查询统计。

建议分别建立 `adminToken`、`leaderToken`、`studentToken` 三个环境变量，通过前置脚本或手动切换写入请求头 `satoken`。

