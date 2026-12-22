<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { authApi, useUserStore, PORTAL_ORIGIN } from '@xywm/shared'
import { ImageUpload } from '@xywm/fe/components'

/**
 * 商家账号设置（接口清单 3/4/5）
 */
const router = useRouter()
const userStore = useUserStore()

const userInfo = ref(null)
const profileDialog = ref(false)
const pwdDialog = ref(false)

const profileForm = ref({ nickname: '', avatar: '' })
const pwdForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

const fetchInfo = async () => {
  try {
    userInfo.value = await authApi.getMyInfo()
  } catch (e) { /* 拦截器已提示 */ }
}
onMounted(fetchInfo)

const openProfile = () => {
  profileForm.value = { nickname: userInfo.value?.nickname || '', avatar: userInfo.value?.avatar || '' }
  profileDialog.value = true
}

const saveProfile = async () => {
  if (!profileForm.value.nickname.trim()) {
    ElMessage.warning('昵称不能为空')
    return
  }
  try {
    await authApi.updateMyInfo({ nickname: profileForm.value.nickname.trim(), avatar: profileForm.value.avatar })
    ElMessage.success('保存成功')
    profileDialog.value = false
    userStore.setUserInfo({ nickname: profileForm.value.nickname, avatar: profileForm.value.avatar })
    fetchInfo()
  } catch (e) { /* 拦截器已提示 */ }
}

const openPwd = () => {
  pwdForm.value = { oldPassword: '', newPassword: '', confirmPassword: '' }
  pwdDialog.value = true
}

const savePwd = async () => {
  if (pwdForm.value.newPassword !== pwdForm.value.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  if (pwdForm.value.newPassword.length < 6 || pwdForm.value.newPassword.length > 20) {
    ElMessage.warning('新密码长度需为 6~20 位')
    return
  }
  try {
    await authApi.changePassword({ oldPassword: pwdForm.value.oldPassword, newPassword: pwdForm.value.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    pwdDialog.value = false
    userStore.reset()
    router.replace('/login')
  } catch (e) { /* 拦截器已提示 */ }
}

const handleLogout = () => {
  userStore.reset()
  // 退出后回到总部门户，便于切换身份进入其他端
  window.location.href = PORTAL_ORIGIN
}
</script>

<template>
  <div class="profile-page">
    <el-card shadow="never" class="info-card">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="账号（手机号）">{{ userInfo?.phone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="昵称">{{ userInfo?.nickname || '-' }}</el-descriptions-item>
        <el-descriptions-item label="角色">商家</el-descriptions-item>
      </el-descriptions>
      <div class="actions">
        <el-button type="primary" @click="openProfile">编辑资料</el-button>
        <el-button @click="openPwd">修改密码</el-button>
        <el-button type="danger" plain @click="handleLogout">退出登录</el-button>
      </div>
    </el-card>

    <el-dialog v-model="profileDialog" title="编辑个人资料" width="480px" append-to-body>
      <div class="avatar-row">
        <span class="label">头像</span>
        <ImageUpload v-model="profileForm.avatar" :width="72" :height="72" />
      </div>
      <el-form label-position="top" style="margin-top: 12px">
        <el-form-item label="昵称">
          <el-input v-model="profileForm.nickname" maxlength="30" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="profileDialog = false">取消</el-button>
        <el-button type="primary" @click="saveProfile">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pwdDialog" title="修改密码" width="480px" append-to-body>
      <el-form label-position="top">
        <el-form-item label="原密码">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="pwdForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认新密码">
          <el-input v-model="pwdForm.confirmPassword" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialog = false">取消</el-button>
        <el-button type="primary" @click="savePwd">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.profile-page { max-width: 720px; }
.actions { margin-top: 20px; display: flex; gap: 12px; }
.avatar-row { display: flex; align-items: center; gap: 12px; }
.label { color: #666; }
</style>