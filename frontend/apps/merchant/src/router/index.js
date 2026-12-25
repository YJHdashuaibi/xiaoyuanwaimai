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
    path: '/register',
    name: 'register',
    component: () => import('../views/Register.vue'),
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
        meta: { title: '工作台' }
      },
      {
        path: '/apply',
        name: 'apply',
        component: () => import('../views/Apply.vue'),
        meta: { title: '入驻申请' }
      },
      {
        path: '/shop',
        name: 'shop',
        component: () => import('../views/ShopManage.vue'),
        meta: { title: '店铺管理' }
      },
      {
        path: '/menu',
        name: 'menu',
        component: () => import('../views/MenuManage.vue'),
        meta: { title: '菜单管理' }
      },
      {
        path: '/coupon',
        name: 'coupon',
        component: () => import('../views/CouponManage.vue'),
        meta: { title: '优惠券管理' }
      },
      {
        path: '/orders',
        name: 'merchantOrders',
        component: () => import('../views/Orders.vue'),
        meta: { title: '订单管理' }
      },
      {
        path: '/orders/:id',
        name: 'merchantOrderDetail',
        component: () => import('../views/OrderDetail.vue'),
        meta: { title: '订单详情' }
      },
      {
        path: '/profile',
        name: 'profile',
        component: () => import('../views/Profile.vue'),
        meta: { title: '账号设置' }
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
  if (userStore.role && userStore.role !== 'MERCHANT') {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router