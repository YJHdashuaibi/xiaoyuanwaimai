<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore, authApi } from '@xywm/shared'
import { IdentityBar } from '@xywm/fe/components'

/**
 * 学生注册（FR-01-01：手机号+密码注册，注册时选择身份角色）
 */
const router = useRouter()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const form = ref({ phone: '', password: '', confirmPassword: '', nickname: '' })

const validateConfirm = (rule, value, callback) => {
  if (value !== form.value.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const rules = {
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }, { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, max: 20, message: '密码长度6-20位', trigger: 'blur' }],
  confirmPassword: [{ required: true, message: '请再次输入密码', trigger: 'blur' }, { validator: validateConfirm, trigger: 'blur' }]
}

const handleRegister = async () => {
  await formRef.value.validate()
  loading.value = true
  try {
    const data = await authApi.register({
      phone: form.value.phone,
      password: form.value.password,
      nickname: form.value.nickname,
      role: 'STUDENT'
    })
    userStore.setAuth(data.token, data)
    ElMessage.success('注册成功')
    router.replace('/')
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="register-page">
    <div class="register-card">
      <IdentityBar expect-role="STUDENT" />
      <h1 class="brand">校园外卖</h1>
      <p class="subtitle">学生账号注册</p>
      <el-form ref="formRef" :model="form" :rules="rules" size="large" label-position="top">
        <el-form-item prop="nickname" label="昵称">
          <el-input v-model="form.nickname" placeholder="请输入昵称" maxlength="20" />
        </el-form-item>
        <el-form-item prop="phone" label="手机号">
          <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" />
        </el-form-item>
        <el-form-item prop="password" label="密码">
          <el-input v-model="form.password" type="password" placeholder="设置登录密码（6-20位）" show-password />
        </el-form-item>
        <el-form-item prop="confirmPassword" label="确认密码">
          <el-input v-model="form.confirmPassword" type="password" placeholder="再次输入密码" show-password />
        </el-form-item>
        <el-button type="primary" size="large" class="register-btn" :loading="loading" @click="handleRegister">注 册</el-button>
      </el-form>
      <div class="footer-links">
        <RouterLink to="/login">已有账号，去登录</RouterLink>
      </div>
    </div>
  </div>
</template>

<style scoped>
.register-page {
  min-height: 100vh;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(160deg, #ff7315 0%, #ff9a3c 55%, #ffd08a 100%);
}
.register-card {
  width: 380px; padding: 32px; background: #fff; border-radius: 12px; box-shadow: 0 12px 40px rgba(0,0,0,.15);
}
.brand { font-size: 24px; color: #ff7315; text-align: center; margin-bottom: 4px; }
.subtitle { text-align: center; color: #999; margin-bottom: 20px; font-size: 13px; }
.register-btn { width: 100%; }
.footer-links { display: flex; justify-content: center; margin-top: 16px; }
.footer-links a { color: #ff7315; text-decoration: none; font-size: 14px; }
</style>