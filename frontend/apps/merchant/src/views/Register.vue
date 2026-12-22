<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi, useUserStore } from '@xywm/shared'
import { IdentityBar } from '@xywm/fe/components'

/** 商家注册（FR-02-03，接口清单 2 POST /api/auth/register，role=MERCHANT） */
const router = useRouter()
const userStore = useUserStore()

const formRef = ref()
const form = ref({ phone: '', password: '', confirmPassword: '', nickname: '', shopName: '' })
const rules = {
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }, { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }],
  shopName: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入联系人昵称', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, max: 20, message: '密码长度需为 6~20 位', trigger: 'blur' }],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, cb) => (value === form.value.password ? cb() : cb(new Error('两次输入的密码不一致'))),
      trigger: 'blur'
    }
  ]
}

const submit = async () => {
  await formRef.value.validate()
  try {
    const data = await authApi.register({
      role: 'MERCHANT',
      phone: form.value.phone,
      password: form.value.password,
      nickname: form.value.nickname,
      shopName: form.value.shopName
    })
    userStore.setAuth(data.token, data)
    ElMessage.success('注册成功，请完善入驻申请')
    router.replace('/apply')
  } catch (e) { /* 拦截器已提示 */ }
}
</script>

<template>
  <div class="register-page">
    <div class="register-card">
      <IdentityBar expect-role="MERCHANT" />
      <div class="brand-title">商家入驻注册</div>
      <el-form ref="formRef" :model="form" :rules="rules" size="large">
        <el-form-item prop="phone">
          <el-input v-model="form.phone" placeholder="手机号（作为登录账号）" maxlength="11" />
        </el-form-item>
        <el-form-item prop="shopName">
          <el-input v-model="form.shopName" placeholder="店铺名称" maxlength="30" />
        </el-form-item>
        <el-form-item prop="nickname">
          <el-input v-model="form.nickname" placeholder="联系人昵称" maxlength="30" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="设置密码（6~20位）" />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" show-password placeholder="确认密码" />
        </el-form-item>
        <el-button type="primary" size="large" class="submit-btn" @click="submit">注册并入驻</el-button>
      </el-form>
      <div class="footer-links">
        <el-link type="primary" @click="router.push('/login')">已有账号？去登录</el-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.register-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: linear-gradient(135deg, #1f2d3d, #2c3e50); padding: 24px 0; }
.register-card { width: 400px; background: #fff; border-radius: 12px; padding: 32px; box-shadow: 0 10px 40px rgba(0,0,0,.2); }
.brand-title { text-align: center; font-size: 20px; font-weight: 700; margin-bottom: 24px; color: #1f2d3d; }
.submit-btn { width: 100%; margin-top: 8px; }
.footer-links { text-align: center; margin-top: 16px; }
</style>