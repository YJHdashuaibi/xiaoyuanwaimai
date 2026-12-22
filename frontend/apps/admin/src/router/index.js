import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@xywm/shared'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    children: [
      {
        path: '',
        name: 'dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '运营总览' }
      },
      {
        path: '/audit/apply',
        name: 'auditApply',
        component: () => import('../views/AuditApply.vue'),
        meta: { title: '入驻审核' }
      },
      {
        path: '/audit/shop',
        name: 'auditShop',
        component: () => import('../views/AuditShop.vue'),
        meta: { title: '资质复核' }
      },
      {
        path: '/audit/records',
        name: 'auditRecords',
        component: () => import('../views/AuditRecords.vue'),
        meta: { title: '审核记录' }
      },
      {
        path: '/complaints',
        name: 'complaints',
        component: () => import('../views/Complaints.vue'),
        meta: { title: '投诉处理' }
      },
      {
        path: '/users',
        name: 'users',
        component: () => import('../views/Users.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: '/shops',
        name: 'shops',
        component: () => import('../views/Shops.vue'),
        meta: { title: '商家管理' }
      },
      {
        path: '/orders',
        name: 'adminOrders',
        component: () => import('../views/Orders.vue'),
        meta: { title: '订单监管' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  if (to.meta.public) return true
  if (!userStore.isLoggedIn) return { path: '/login', query: { redirect: to.fullPath } }
  if (userStore.role && userStore.role !== 'ADMIN') {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router