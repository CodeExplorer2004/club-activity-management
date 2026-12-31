import { Role } from '../constants/business'
import { createRouter, createWebHistory } from 'vue-router'
import { session } from '../stores/session'
const LoginView = () => import('../views/auth/LoginView.vue')
const RegisterView = () => import('../views/auth/RegisterView.vue')
import AppLayout from '../layout/AppLayout.vue'
const HomeView = () => import('../views/HomeView.vue')
const ClubListView = () => import('../views/club/ClubListView.vue')
const AdminClubView = () => import('../views/club/AdminClubView.vue')
const JoinApplicationView = () => import('../views/club/JoinApplicationView.vue')
const MyApplicationView = () => import('../views/club/MyApplicationView.vue')
const MyClubView = () => import('../views/club/MyClubView.vue')
const LeaderMemberView = () => import('../views/club/LeaderMemberView.vue')
const ActivityListView = () => import('../views/activity/ActivityListView.vue')
const LeaderActivityView = () => import('../views/activity/LeaderActivityView.vue')
const AdminActivityAuditView = () => import('../views/activity/AdminActivityAuditView.vue')
const MyRegistrationView = () => import('../views/activity/MyRegistrationView.vue')
const MyReviewView = () => import('../views/activity/MyReviewView.vue')
const FeedbackView = () => import('../views/activity/FeedbackView.vue')
const AttendanceView = () => import('../views/activity/AttendanceView.vue')
const AdminDashboardView = () => import('../views/dashboard/AdminDashboardView.vue')
const AdminUserView = () => import('../views/user/AdminUserView.vue')
const NotificationView = () => import('../views/user/NotificationView.vue')
const AnnouncementView = () => import('../views/user/AnnouncementView.vue')
const ProfileView = () => import('../views/user/ProfileView.vue')

const router = createRouter({
  history: createWebHistory(),
  // meta.public 表示无需登录；meta.roles 为空表示任意登录角色可访问，只做体验层限制，真正校验在后端。
  routes: [
    { path: '/login', component: LoginView, meta: { public: true } },
    { path: '/register', component: RegisterView, meta: { public: true } },
    {
      path: '/',
      component: AppLayout,
      children: [
        { path: '', component: HomeView, meta: { public: true } },
        { path: 'clubs', component: ClubListView, meta: { public: true } },
        { path: 'activities', component: ActivityListView, meta: { public: true } },
        { path: 'announcements', component: AnnouncementView },
        { path: 'my/profile', component: ProfileView },
        { path: 'my/notifications', component: NotificationView },
        { path: 'my/registrations', component: MyRegistrationView, meta: { roles: [Role.STUDENT] } },
        { path: 'my/reviews', component: MyReviewView, meta: { roles: [Role.STUDENT] } },
        { path: 'my/join-applications', component: MyApplicationView, meta: { roles: [Role.STUDENT] } },
        { path: 'my/clubs', component: MyClubView, meta: { roles: [Role.STUDENT] } },
        { path: 'admin/clubs', component: AdminClubView, meta: { roles: [Role.ADMIN] } },
        { path: 'admin/users', component: AdminUserView, meta: { roles: [Role.ADMIN] } },
        { path: 'admin/activity-audit', component: AdminActivityAuditView, meta: { roles: [Role.ADMIN] } },
        { path: 'admin/feedback', component: FeedbackView, props: { admin: true }, meta: { roles: [Role.ADMIN] } },
        { path: 'admin/dashboard', component: AdminDashboardView, meta: { roles: [Role.ADMIN] } },
        { path: 'leader/join-applications', component: JoinApplicationView, meta: { roles: [Role.LEADER] } },
        { path: 'leader/members', component: LeaderMemberView, meta: { roles: [Role.LEADER] } },
        { path: 'leader/activities', component: LeaderActivityView, meta: { roles: [Role.LEADER] } },
        { path: 'leader/attendance', component: AttendanceView, meta: { roles: [Role.LEADER] } },
        { path: 'leader/feedback', component: FeedbackView, props: { admin: false }, meta: { roles: [Role.LEADER] } },
      ],
    },
  ],
})

// 全局前置守卫：未登录跳转登录页并记录原地址，角色不匹配时回到首页。
router.beforeEach((to) => {
  const needsLogin = !to.meta.public
  if (needsLogin && !session.state.token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const roles = to.meta.roles
  if (roles?.length && !roles.some((role) => session.hasRole(role))) {
    return '/'
  }
  return true
})

export default router
