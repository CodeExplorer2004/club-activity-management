<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import EntityImage from '../components/EntityImage.vue'
import { activityApi } from '../api/activity'
import { announcementApi } from '../api/announcement'
import { clubApi } from '../api/club'
import { dashboardApi } from '../api/dashboard'
import { notificationApi } from '../api/notification'
import { Role } from '../constants/business'
import { session } from '../stores/session'
import { activityPhaseLabel } from '../utils/activityPresentation'
import { formatDateTime } from '../utils/dateTime'

const roleNames = { STUDENT: '普通学生', LEADER: '社团负责人', ADMIN: '系统管理员' }
const signedIn = computed(() => Boolean(session.state.token))
// 主区按管理员、负责人、学生排序；只影响首页布局，不产生额外权限或覆盖兼有角色。
const primaryRole = computed(() => !signedIn.value ? 'GUEST'
  : [Role.ADMIN, Role.LEADER, Role.STUDENT].find(role => session.hasRole(role)) || 'ACCOUNT')
const identity = computed(() => `${session.state.token}:${session.state.user?.roles?.join(',') || ''}`)
const roleLabels = computed(() => (session.state.user?.roles || []).map(role => roleNames[role] || role))
const today = new Intl.DateTimeFormat('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' }).format(new Date())
const intro = computed(() => ({
  ADMIN: { label: '管理工作台', description: '关注活动审核与社团运行，让校园活动有序开展。', to: '/admin/activity-audit', action: '处理活动审核' },
  LEADER: { label: '社团工作台', description: '处理入社申请，组织好每一场属于你们的活动。', to: '/leader/activities', action: '管理社团活动' },
  STUDENT: { label: '我的校园', description: '找到感兴趣的社团，在每一次参与中遇见同好。', to: '/activities', action: '探索校园活动' },
  GUEST: { label: '校园社团', description: '从一份兴趣出发，发现社团、参与活动，遇见更多可能。', to: '/login', action: '登录，开启校园生活' },
  ACCOUNT: { label: '个人首页', description: '浏览校园活动，查看消息与个人资料。', to: '/my/profile', action: '查看个人资料' },
})[primaryRole.value])

const icons = {
  review: 'M9 12l2 2 4-4M9 4h6m-9 0H5v16h14V4h-1M9 3h6v4H9z',
  club: 'M3 21h18M5 21V7l7-4 7 4v14M9 21v-6h6v6M9 9h.01M15 9h.01',
  people: 'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M16 3a4 4 0 0 1 0 8M22 21v-2a4 4 0 0 0-3-3.87M13 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0',
  activity: 'M8 2v4M16 2v4M3 10h18M5 4h14a2 2 0 0 1 2 2v14H3V6a2 2 0 0 1 2-2M8 14h3M8 18h6',
  message: 'M21 11.5a8.5 8.5 0 0 1-8.5 8.5H3l2.2-4A8.5 8.5 0 1 1 21 11.5M8 10h8M8 14h5',
  chart: 'M4 3v18h17M8 16v-4M13 16V8M18 16V5',
  check: 'M9 11l3 3L22 4M21 12v8H3V3h12',
  arrow: 'M5 12h14M13 6l6 6-6 6',
}

const resources = ref({})
const errors = ref({})
const loadingKeys = ref({})
const loading = computed(() => Object.values(loadingKeys.value).some(Boolean))
let latest = 0
let disposed = false

// 各区域独立落地结果；账号切换、刷新和卸载共同使旧请求失效。
async function load() {
  const request = ++latest
  const account = identity.value
  const loaders = {}
  if (primaryRole.value === Role.ADMIN) {
    loaders.summary = () => dashboardApi.summary()
    loaders.pending = () => activityApi.pending({ page: 1, size: 4 })
  } else if (primaryRole.value === Role.LEADER) {
    loaders.clubs = () => clubApi.leaderList({ page: 1, size: 1 })
    loaders.applications = () => clubApi.leaderApplications({ page: 1, size: 4, status: 'PENDING' })
    loaders.activities = () => activityApi.leaderList({ page: 1, size: 1, phase: 'ACTIVE' })
  } else {
    loaders.activities = () => activityApi.list({ page: 1, size: 4, phase: 'ACTIVE' })
    if (primaryRole.value === Role.STUDENT) {
      loaders.clubs = () => clubApi.myClubs({ page: 1, size: 1 })
      loaders.registrations = () => activityApi.myRegistrations({ page: 1, size: 1 })
      loaders.applications = () => clubApi.myApplications({ page: 1, size: 1 })
    }
  }
  if (signedIn.value) {
    loaders.announcements = () => announcementApi.list({ page: 1, size: 3 })
    loaders.messages = () => notificationApi.list({ page: 1, size: 3 })
    loaders.unread = () => notificationApi.unreadCount()
  }
  resources.value = {}
  errors.value = {}
  loadingKeys.value = Object.fromEntries(Object.keys(loaders).map(key => [key, true]))
  const current = () => !disposed && request === latest && account === identity.value
  await Promise.all(Object.entries(loaders).map(async ([key, fetch]) => {
    try {
      const response = await fetch()
      if (current()) resources.value[key] = response.data
    } catch {
      if (current()) errors.value[key] = true
    } finally {
      if (current()) loadingKeys.value[key] = false
    }
  }))
}

// 卡片使用服务端 total 或汇总字段，不能用首页少量记录计数；报名和申请均包含历史状态。
const stats = computed(() => {
  const definitions = {
    ADMIN: [
      ['pending', 'total', '待审核活动', '等待你处理的活动申请', '/admin/activity-audit', 'review', 'blue'],
      ['summary', 'userCount', '用户总数', '包含已封禁账号', '/admin/users', 'people', 'purple'],
      ['summary', 'clubCount', '启用社团', '当前正常运行的社团', '/admin/clubs', 'club', 'green'],
      ['summary', 'activityCount', '已通过活动', '累计审核通过，含已结束', '/activities?phase=ALL', 'activity', 'orange'],
    ],
    LEADER: [
      ['clubs', 'total', '负责社团', '本人负责且启用的社团', '/leader/members', 'club', 'blue'],
      ['applications', 'total', '待审入社申请', '负责社团的待处理申请', '/leader/join-applications', 'review', 'purple'],
      ['activities', 'total', '未结束活动', '含草稿、待审核和已驳回', '/leader/activities', 'activity', 'green'],
      ['unread', 'count', '未读消息', '审批结果与活动变动通知', '/my/notifications', 'message', 'orange'],
    ],
    STUDENT: [
      ['clubs', 'total', '我的社团', '已加入且启用的社团', '/my/clubs', 'club', 'blue'],
      ['registrations', 'total', '报名记录', '累计报名记录，含已取消', '/my/registrations', 'activity', 'purple'],
      ['applications', 'total', '入社申请', '全部申请记录，含已撤回', '/my/join-applications', 'review', 'green'],
      ['unread', 'count', '未读消息', '审批结果与活动变动通知', '/my/notifications', 'message', 'orange'],
    ],
  }
  return (definitions[primaryRole.value] || []).map(([key, field, label, description, to, icon, tone]) => ({
    key: label, label, description, to, icon, tone, value: resources.value[key]?.[field] ?? null,
    busy: Boolean(loadingKeys.value[key]), failed: Boolean(errors.value[key]),
  }))
})

// 主列表保留各接口排序：待审活动按创建时间升序、待审申请降序、公开活动按开始时间升序。
const workSource = computed(() => primaryRole.value === Role.ADMIN ? 'pending' : primaryRole.value === Role.LEADER ? 'applications' : 'activities')
const workFailed = computed(() => Boolean(errors.value[workSource.value]))
const workLoading = computed(() => Boolean(loadingKeys.value[workSource.value]))
const work = computed(() => ({
  ADMIN: { title: '待审核活动', subtitle: '按创建时间先后，优先处理较早的活动', to: '/admin/activity-audit', action: '前往审核', empty: '当前没有待审核活动', hint: '新的活动申请提交后，会显示在这里。' },
  LEADER: { title: '待审入社申请', subtitle: '来自你负责社团的新申请', to: '/leader/join-applications', action: '前往处理', empty: '当前没有待审入社申请', hint: '同学提交入社申请后，会显示在这里。' },
})[primaryRole.value] || { title: '校园活动速览', subtitle: '未结束的公开活动，按开始时间排序', to: '/activities', action: '浏览活动', empty: '暂时没有可展示的活动', hint: '新的活动通过审核后，可以在活动广场查看。' })
const workItems = computed(() => (resources.value[workSource.value]?.records || []).map(row => primaryRole.value === Role.LEADER ? {
  id: row.id, title: `${row.realName} · ${row.clubName}`, subtitle: row.applyReason,
  detail: `申请于 ${formatDateTime(row.createdAt)}`, badge: '待审核', tone: 'orange',
} : {
  id: row.id, title: row.title, subtitle: row.clubName,
  detail: `${formatDateTime(row.startAt)} · ${row.location}`,
  badge: primaryRole.value === Role.ADMIN ? '待审核' : activityPhaseLabel(row.phase),
  tone: primaryRole.value === Role.ADMIN ? 'orange' : row.phase === 'REGISTRATION_OPEN' ? 'green' : 'blue',
}))
const messages = computed(() => resources.value.messages?.records || [])
const announcements = computed(() => resources.value.announcements?.records || [])
// 快捷入口按实际持有角色叠加，负责人仍可进入学生页面；访客只获得公开入口。
const links = computed(() => {
  const items = []
  if (session.hasRole(Role.ADMIN) && signedIn.value) items.push(
    ['活动审核', '/admin/activity-audit', 'review', '处理活动发布申请'],
    ['社团管理', '/admin/clubs', 'club', '维护社团与负责人'],
    ['用户管理', '/admin/users', 'people', '管理账号使用状态'],
    ['数据统计', '/admin/dashboard', 'chart', '查看校园活动概况'],
  )
  if (session.hasRole(Role.LEADER) && signedIn.value) items.push(
    ['入社审批', '/leader/join-applications', 'review', '处理社团加入申请'],
    ['活动管理', '/leader/activities', 'activity', '创建与管理社团活动'],
    ['活动签到', '/leader/attendance', 'check', '记录活动参与情况'],
    ['社团成员', '/leader/members', 'people', '查看与管理成员'],
  )
  if (session.hasRole(Role.STUDENT) && signedIn.value) items.push(
    ['我的社团', '/my/clubs', 'club', '查看已加入的社团'],
    ['我的活动', '/my/registrations', 'activity', '查看报名与参与记录'],
    ...(primaryRole.value === Role.STUDENT ? [
      ['入社申请', '/my/join-applications', 'review', '跟进入社审批结果'],
      ['活动广场', '/activities', 'chart', '发现感兴趣的活动'],
    ] : []),
  )
  if (!items.length) items.push(
    ['社团广场', '/clubs', 'club', '寻找与你志趣相投的社团'],
    ['活动广场', '/activities', 'activity', '探索正在发生的校园活动'],
  )
  return items.map(([label, to, icon, description]) => ({ label, to, icon, description }))
})

watch(identity, load, { immediate: true })
onBeforeUnmount(() => { disposed = true; latest++ })
</script>

<template>
  <div class="workspace">
    <header class="workspace-heading">
      <div>
        <p class="eyebrow">校园社团 · {{ intro.label }}</p>
        <h1>{{ signedIn ? '从这里，开始今天的社团生活' : '让兴趣相遇，让校园更精彩' }}</h1>
      </div>
      <button class="refresh-button" type="button" :disabled="loading" @click="load">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M20 7v5h-5M4 17v-5h5M6 7a7 7 0 0 1 12-1l2 3M4 15l2 3a7 7 0 0 0 12-1" />
        </svg>
        {{ loading ? '更新中' : '刷新概览' }}
      </button>
    </header>
    <section class="welcome-panel" aria-label="工作台介绍">
      <div class="welcome-content">
        <div v-if="signedIn" class="identity-row">
          <EntityImage :src="session.state.user?.avatarUrl" :name="session.state.user?.realName" :size="52" />
          <div>
            <h2>你好，{{ session.state.user?.realName }}</h2>
            <div class="role-labels">
              <span v-for="label in roleLabels" :key="label">{{ label }}</span>
              <span v-if="!roleLabels.length">校园用户</span>
            </div>
          </div>
        </div>
        <h2 v-else>你的下一份热爱，就在这里。</h2>
        <p>{{ intro.description }}</p>
        <router-link class="primary-link" :to="intro.to">
          {{ intro.action }}
          <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="icons.arrow" /></svg>
        </router-link>
      </div>
      <div class="welcome-calendar" aria-label="今日日期">
        <div class="calendar-mark">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path :d="icons.activity" />
          </svg>
        </div>
        <span class="calendar-caption">每一份参与，都值得期待</span>
        <strong>{{ today }}</strong>
        <span>连接兴趣，记录成长</span>
      </div>
    </section>
    <section v-if="stats.length" class="stats-grid" aria-label="数据概览" aria-live="polite">
      <router-link
        v-for="stat in stats" :key="stat.key" :to="stat.to"
        class="stat-card" :class="stat.tone"
        :aria-label="`${stat.label}：${stat.busy ? '加载中' : stat.failed ? '暂不可用' : stat.value}`"
      >
        <div class="stat-top">
          <span>{{ stat.label }}</span>
          <span class="icon-tile">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path :d="icons[stat.icon]" />
            </svg>
          </span>
        </div>
        <div v-if="stat.busy" class="skeleton stat-placeholder" aria-label="加载中" />
        <strong v-else class="stat-value" :class="{ 'value-unavailable': stat.failed }">{{ stat.failed ? '暂不可用' : stat.value }}</strong>
        <p>{{ stat.description }}</p>
      </router-link>
    </section>
    <section v-if="signedIn" class="panel announcements" aria-labelledby="announcements-title">
      <div class="panel-heading">
        <h2 id="announcements-title">通知公告</h2>
        <router-link class="text-link" to="/announcements">查看更多 →</router-link>
      </div>
      <div v-if="loadingKeys.announcements" class="message-empty" role="status">正在加载公告…</div>
      <div v-else-if="errors.announcements" class="message-empty" role="status">
        公告暂时无法加载。<button type="button" class="text-button" @click="load">重试</button>
      </div>
      <p v-else-if="!announcements.length" class="message-empty">暂无公告</p>
      <ul v-else class="announcement-list">
        <li v-for="item in announcements" :key="item.id">
          <router-link :to="{ path: '/announcements', query: { id: item.id } }">
            <span class="status-badge" :class="item.clubId ? 'green' : 'blue'" :title="item.clubName">{{ item.clubName || '全校' }}</span>
            <span class="announcement-title" :title="item.title">{{ item.title }}</span>
            <time>{{ formatDateTime(item.publishedAt) }}</time>
          </router-link>
        </li>
      </ul>
    </section>
    <div class="workspace-columns">
      <section class="panel work-panel" aria-labelledby="work-title">
        <div class="panel-heading">
          <div>
            <h2 id="work-title">{{ work.title }}</h2>
            <p>{{ work.subtitle }}</p>
          </div>
          <router-link class="text-link" :to="work.to">查看全部 <span aria-hidden="true">→</span>
          </router-link>
        </div>
        <div v-if="workLoading" class="list-skeleton" aria-label="正在加载列表">
          <div v-for="n in 4" :key="n" class="skeleton" />
        </div>
        <div v-else-if="workFailed" class="empty-state" role="status">
          <span class="empty-icon">!</span>
          <h3>列表暂时无法加载</h3>
          <p>可以稍后重试，或通过常用入口继续操作。</p>
          <button type="button" class="secondary-button" @click="load">重新加载</button>
        </div>
        <div v-else-if="!workItems.length" class="empty-state">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path :d="icons.check" />
          </svg>
          <h3>{{ work.empty }}</h3>
          <p>{{ work.hint }}</p>
          <router-link class="text-link" :to="work.to">{{ work.action }} →</router-link>
        </div>
        <ul v-else class="work-list">
          <li v-for="item in workItems" :key="item.id">
            <div class="work-item-top">
              <h3>{{ item.title }}</h3>
              <span class="status-badge" :class="item.tone">{{ item.badge }}</span>
            </div>
            <p class="item-subtitle">{{ item.subtitle }}</p>
            <div class="work-item-bottom">
              <span>{{ item.detail }}</span>
              <router-link class="text-link" :to="work.to">{{ work.action }} →</router-link>
            </div>
          </li>
        </ul>
      </section>
      <aside class="workspace-side">
        <section class="panel" aria-labelledby="links-title">
          <div class="panel-heading">
            <div>
              <h2 id="links-title">常用入口</h2>
              <p>把常用的事，放在触手可及的地方</p>
            </div>
          </div>
          <div class="shortcut-grid">
            <router-link v-for="link in links" :key="link.to" :to="link.to" class="shortcut" :title="link.description">
              <span class="shortcut-icon">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path :d="icons[link.icon]" />
                </svg>
              </span>
              <span>{{ link.label }}</span>
            </router-link>
          </div>
        </section>
        <section v-if="signedIn" class="panel" aria-labelledby="messages-title">
          <div class="panel-heading">
            <div>
              <h2 id="messages-title">最近消息</h2>
              <p>不错过每一个重要结果</p>
            </div>
            <router-link class="text-link" to="/my/notifications">全部 →</router-link>
          </div>
          <div v-if="loadingKeys.messages" class="message-skeleton" aria-label="正在加载消息">
            <div v-for="n in 3" :key="n" class="skeleton" />
          </div>
          <div v-else-if="errors.messages" class="message-empty" role="status">
            消息暂时无法加载。<button type="button" class="text-button" @click="load">重试</button>
          </div>
          <p v-else-if="!messages.length" class="message-empty">暂无消息，审批结果和活动变动会在这里通知你。</p>
          <ul v-else class="message-list">
            <li v-for="message in messages" :key="message.id">
              <router-link to="/my/notifications">
                <span class="message-dot" :class="{ unread: !message.isRead }" />
                <div>
                  <h3>
                    {{ message.title }}<span v-if="!message.isRead" class="unread-label">未读</span>
                  </h3>
                  <p>{{ message.content }}</p>
                  <time>{{ formatDateTime(message.createdAt) }}</time>
                </div>
              </router-link>
            </li>
          </ul>
        </section>
        <section v-else class="join-panel">
          <h2>找到同好，一起出发</h2>
          <p>注册后即可申请加入社团、报名活动，留下属于自己的校园记录。</p>
          <router-link class="primary-link" to="/register">注册学生账号 <span aria-hidden="true">→</span>
          </router-link>
        </section>
      </aside>
    </div>
    <p v-if="signedIn && session.hasRole(Role.STUDENT) && !session.hasRole(Role.LEADER)" class="workspace-note">如果刚被设置为社团负责人，请退出后重新登录以更新角色与菜单。</p>
  </div>
</template>

<style scoped>
.workspace { max-width: 1480px; margin: 0 auto; padding: 16px 24px 30px; color: #233149; }
.workspace svg { width: 20px; height: 20px; fill: none; stroke: currentColor; stroke-width: 1.7; stroke-linecap: round; stroke-linejoin: round; flex-shrink: 0; }
.workspace-heading { display: flex; align-items: center; justify-content: space-between; gap: 20px; margin-bottom: 22px; }
.eyebrow { color: #738198; font-size: 13px; margin: 0 0 8px; letter-spacing: 1px; }
.workspace-heading h1 { font-size: 24px; line-height: 1.4; letter-spacing: -.5px; margin: 0; font-weight: 650; }
.refresh-button, .secondary-button { display: inline-flex; align-items: center; justify-content: center; gap: 7px; background: white; border: 1px solid #dce3ed; border-radius: 8px; padding: 9px 13px; font: inherit; font-size: 13px; color: #53627a; cursor: pointer; white-space: nowrap; }
.refresh-button:disabled { opacity: .6; cursor: wait; }
.welcome-panel { position: relative; display: flex; justify-content: space-between; align-items: center; gap: 24px; padding: 28px 32px; background: #fff; border: 1px solid #e3e9f2; border-radius: 14px; overflow: hidden; }
.welcome-panel::before { content: ''; position: absolute; left: 0; top: 32px; bottom: 32px; width: 4px; background: #4278eb; border-radius: 0 4px 4px 0; }
.welcome-content { min-width: 0; }
.identity-row { display: flex; align-items: center; gap: 14px; }
.welcome-content h2 { font-size: 23px; margin: 0; font-weight: 650; overflow-wrap: anywhere; }
.role-labels { display: flex; gap: 6px; flex-wrap: wrap; margin-top: 7px; }
.role-labels span { padding: 2px 7px; border-radius: 4px; font-size: 11px; background: #f0f4fb; color: #607796; }
.welcome-content > p { color: #7b8799; font-size: 14px; line-height: 1.8; margin: 16px 0 18px; }
.primary-link { display: inline-flex; gap: 12px; align-items: center; font-size: 13px; background: #396fe4; color: white; border-radius: 7px; padding: 10px 16px; font-weight: 500; }
.primary-link:hover { background: #285ac7; }
.primary-link svg { width: 16px; height: 16px; }
.welcome-calendar { flex-shrink: 0; min-width: 230px; text-align: right; display: flex; align-items: flex-end; flex-direction: column; color: #8793a6; font-size: 12px; gap: 7px; }
.welcome-calendar strong { color: #425a80; font-size: 19px; font-weight: 500; }
.calendar-mark { width: 48px; height: 48px; border-radius: 14px; background: #eff4ff; display: grid; place-items: center; color: #7194da; margin-bottom: 2px; transform: rotate(-7deg); }
.calendar-mark svg { width: 25px; height: 25px; }
.stats-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 16px; margin-top: 20px; }
.stat-card { background: #fff; border: 1px solid #e4e9f1; padding: 19px 20px 17px; border-radius: 12px; transition: border-color .15s, box-shadow .15s; }
.stat-card:hover { border-color: #b8cdf8; box-shadow: 0 4px 14px #233e7410; }
.stat-top { display: flex; justify-content: space-between; align-items: center; color: #69788f; font-size: 13px; gap: 8px; }
.icon-tile { width: 34px; height: 34px; border-radius: 9px; display: grid; place-items: center; }
.blue .icon-tile { color: #4f7fe6; background: #eff4ff; }
.purple .icon-tile { color: #9675d8; background: #f5f0ff; }
.green .icon-tile { color: #34a386; background: #eaf8f3; }
.orange .icon-tile { color: #d49b40; background: #fff6e9; }
.stat-value { display: block; font-size: 31px; font-weight: 650; margin-top: 7px; line-height: 1.4; font-variant-numeric: tabular-nums; }
.stat-value.value-unavailable { font-size: 20px; color: #929eaf; padding: 8px 0; }
.stat-card p { font-size: 11px; color: #8b96a7; margin: 5px 0 0; line-height: 1.7; }
.workspace-columns { display: grid; grid-template-columns: minmax(0, 1.5fr) minmax(320px, 1fr); gap: 20px; margin-top: 22px; align-items: start; }
.panel { background: white; border: 1px solid #e4e9f1; border-radius: 12px; overflow: hidden; }
.panel-heading { padding: 20px 22px 17px; display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.panel h2 { font-size: 16px; margin: 0; font-weight: 650; }
.panel-heading p { font-size: 12px; color: #8a96a8; margin: 7px 0 0; }
.text-link, .text-button { color: #4c7bd8; font-size: 12px; white-space: nowrap; }
.text-link:hover, .text-button:hover { color: #2455b5; }
.text-button { border: 0; background: transparent; cursor: pointer; padding: 3px 5px; font-family: inherit; }
.workspace-side { display: grid; gap: 20px; }
.announcements { margin-top: 20px; }
.announcement-list { list-style: none; margin: 0; padding: 0 22px 8px; }
.announcement-list a { display: flex; align-items: center; gap: 14px; border-top: 1px solid #f0f3f8; padding: 10px 0; font-size: 14px; }
.announcement-list a:hover { color: #396fe4; }
.announcement-list .status-badge { max-width: 25%; }
.announcement-list span { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.announcement-title { flex: 1; }
.announcement-list time { color: #738198; font-size: 12px; }
.shortcut-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); padding: 0 14px 18px; gap: 7px; }
.shortcut { display: flex; flex-direction: column; align-items: center; gap: 9px; font-size: 12px; padding: 12px 0 8px; border-radius: 8px; color: #5d6d84; }
.shortcut:hover { background: #f5f8fe; color: #396fe4; }
.shortcut-icon { width: 40px; height: 40px; display: grid; place-items: center; background: #f3f6fb; color: #6884ae; border-radius: 11px; }
.work-list, .message-list { list-style: none; margin: 0; padding: 0 22px; }
.work-list li { padding: 19px 0; border-top: 1px solid #f0f3f8; }
.work-item-top { display: flex; align-items: flex-start; gap: 12px; justify-content: space-between; }
.work-item-top h3 { margin: 0; font-size: 14px; font-weight: 550; line-height: 1.65; overflow-wrap: anywhere; }
.status-badge { border-radius: 5px; font-size: 11px; white-space: nowrap; padding: 4px 7px; line-height: 1.4; }
.status-badge.orange { color: #bc8a35; background: #fff7e9; }
.status-badge.blue { color: #587fc5; background: #f0f5ff; }
.status-badge.green { color: #319b79; background: #edf9f3; }
.item-subtitle { margin: 7px 0 12px; font-size: 12px; color: #7c8a9f; line-height: 1.7; overflow-wrap: anywhere; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.work-item-bottom { display: flex; gap: 12px; justify-content: space-between; align-items: baseline; color: #98a3b4; font-size: 11px; line-height: 1.7; }
.work-item-bottom > span { overflow-wrap: anywhere; min-width: 0; }
.message-list { padding-bottom: 5px; }
.message-list li { border-top: 1px solid #f0f3f8; }
.message-list a { display: flex; align-items: flex-start; gap: 9px; padding: 14px 0; }
.message-list a > div { min-width: 0; width: 100%; }
.message-dot { width: 6px; height: 6px; flex-shrink: 0; margin-top: 7px; background: #dce3ed; border-radius: 50%; }
.message-dot.unread { background: #5b8deb; }
.message-list h3 { margin: 0; font-size: 12px; font-weight: 550; line-height: 1.6; color: #52627c; }
.unread-label { color: #5b86d4; font-size: 10px; font-weight: normal; margin-left: 8px; }
.message-list p { margin: 5px 0 7px; color: #8b97a9; font-size: 11px; line-height: 1.7; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; overflow-wrap: anywhere; }
.message-list time { color: #a0aaba; font-size: 10px; }
.empty-state { padding: 55px 22px 60px; text-align: center; border-top: 1px solid #f0f3f8; }
.empty-state > svg { width: 34px; height: 34px; color: #9fb7dd; margin-bottom: 5px; }
.empty-state h3 { font-size: 14px; font-weight: 500; margin: 12px 0; color: #697d9b; }
.empty-state p { font-size: 12px; line-height: 1.8; color: #9aa5b5; margin: 0 0 20px; }
.empty-icon { width: 34px; height: 34px; display: inline-grid; place-items: center; border: 2px solid #d5a35c; color: #b98945; border-radius: 50%; }
.message-empty { color: #8b97a9; font-size: 12px; line-height: 1.9; padding: 0 22px 22px; margin: 0; }
.join-panel { border: 1px solid #dce7fb; border-radius: 12px; background: #edf3ff; padding: 25px; }
.join-panel h2 { font-size: 17px; margin: 0 0 12px; color: #3c5d93; }
.join-panel p { font-size: 13px; line-height: 1.9; margin: 0 0 20px; color: #768aa9; }
.workspace-note { margin: 20px 0 0; font-size: 11px; color: #8f9caf; }
.skeleton { background: #f0f3f8; border-radius: 5px; }
.stat-placeholder { width: 65px; height: 38px; margin-top: 12px; }
.list-skeleton { padding: 0 22px 20px; display: grid; gap: 18px; }
.list-skeleton .skeleton { height: 94px; }
.message-skeleton { padding: 0 22px 20px; display: grid; gap: 14px; }
.message-skeleton .skeleton { height: 56px; }
.workspace a:focus-visible, .workspace button:focus-visible { outline: 3px solid #92b7ff; outline-offset: 4px; }
@media (max-width: 1250px) { .workspace { padding: 12px 10px 25px; } .stats-grid { gap: 12px; } .stat-card { padding: 16px; } .workspace-columns { grid-template-columns: minmax(0, 1.35fr) minmax(300px, 1fr); gap: 16px; } .welcome-panel { padding: 25px; } }
@media (max-width: 850px) { .stats-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } .workspace-columns { grid-template-columns: 1fr; } .welcome-calendar { display: none; } .workspace-heading h1 { font-size: 20px; } }
</style>
