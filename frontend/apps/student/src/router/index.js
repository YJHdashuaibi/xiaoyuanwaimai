import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@xywm/shared'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('../views/Register.vue')
  },
  {
    path: '/',
    name: 'home',
    component: () => import('../views/Home.vue')
  },
  {
    path: '/shop/:id',
    name: 'shopDetail',
    component: () => import('../views/ShopDetail.vue')
  },
  {
    path: '/dish/:id',
    name: 'dishDetail',
    component: () => import('../views/DishDetail.vue')
  },
  {
    path: '/cart',
    name: 'cart',
    component: () => import('../views/Cart.vue')
  },
  {
    path: '/checkout',
    name: 'checkout',
    component: () => import('../views/Checkout.vue')
  },
  {
    path: '/payment',
    name: 'payment',
    component: () => import('../views/Payment.vue')
  },
  {
    path: '/orders',
    name: 'orders',
    component: () => import('../views/OrderList.vue')
  },
  {
    path: '/orders/:id',
    name: 'orderDetail',
    component: () => import('../views/OrderDetail.vue')
  },
  {
    path: '/reviews/:orderId',
    name: 'reviewCreate',
    component: () => import('../views/ReviewCreate.vue')
  },
  {
    path: '/complaints',
    name: 'complaints',
    component: () => import('../views/ComplaintList.vue')
  },
  {
    path: '/complaint/:orderId',
    name: 'complaintCreate',
    component: () => import('../views/ComplaintCreate.vue')
  },
  {
    path: '/addresses',
    name: 'addresses',
    component: () => import('../views/AddressList.vue')
  },
  {
    path: '/mine',
    name: 'mine',
    component: () => import('../views/Mine.vue')
  },
  {
    path: '/member',
    name: 'member',
    component: () => import('../views/Member.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 全局前置守卫：除登录/注册/首页/详情外需登录（接口设计文档 §1.2 认证拦截）
const needAuth = ['cart', 'checkout', 'payment', 'orders', 'orderDetail', 'reviewCreate', 'complaints', 'complaintCreate', 'addresses', 'member', 'mine']

router.beforeEach((to) => {
  const userStore = useUserStore()
  if (needAuth.includes(to.name)) {
    if (!userStore.isLoggedIn) {
      return { path: '/login', query: { redirect: to.fullPath } }
    }
    // 跨端切换后本地存有其他角色时，回到本端登录页重新选择身份（三端身份互斥）
    if (userStore.role && userStore.role !== 'STUDENT') {
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }
  return true
})

export default router