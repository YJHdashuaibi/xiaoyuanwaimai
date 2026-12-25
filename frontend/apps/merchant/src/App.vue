<script setup>
import { onMounted } from 'vue'
import { useUserStore, authApi } from '@xywm/shared'

const userStore = useUserStore()

// 挂载时从后端静默同步最新个人资料，确保刷新后展示数据库真实值（资料持久化兜底）
onMounted(async () => {
  if (!userStore.isLoggedIn) return
  try {
    const info = await authApi.getMyInfo()
    userStore.setUserInfo(info)
  } catch (e) {
    /* token 失效等由请求拦截器统一处理 */
  }
})
</script>

<template>
  <router-view />
</template>

<style>
* { margin: 0; padding: 0; box-sizing: border-box; }
body { background: #f5f7fa; font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif; }
</style>