<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore, authApi, memberApi, PORTAL_ORIGIN, DEFAULT_AVATAR } from '@xywm/shared'
import { ImageUpload } from '@xywm/fe/components'

/**
 * 我的（FR-01-03，接口清单 3/4/5）
 * 个人资料展示与修改、头像上传（先传图后回填）、改密码、退出登录
 */
const router = useRouter()
const userStore = useUserStore()

const userInfo = ref(null)
const memberInfo = ref(null)
const profileDialog = ref(false)
const pwdDialog = ref(false)
const profileForm = ref({ nickname: '', avatar: '' })
const pwdForm = ref({ oldPassword: '', newPassword: '', confirmPassword: '' })

const fetchInfo = async () => {
  try {
    userInfo.value = await authApi.getMyInfo()
  } catch (e) { /* 拦截器已提示 */ }
}
const fetchMember = async () => {
  try {
    memberInfo.value = await memberApi.getMyMember()
  } catch (e) { /* 拦截器已提示 */ }
}
onMounted(() => { fetchInfo(); fetchMember() })

const openProfile = () => {
  profileForm.value = {
    nickname: userInfo.value?.nickname || '',
    avatar: userInfo.value?.avatar || ''
  }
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

const handleLogout = async () => {
  try {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
  } catch (e) { return }
  userStore.reset()
  // 退出后回到总部门户，便于切换身份进入其他端
  window.location.href = PORTAL_ORIGIN
}

// 返回总端门户便捷切换身份（script 上下文内才能直接访问 window）
const goPortal = () => { window.location.href = PORTAL_ORIGIN }
</script>

<template>
  <div class="mine-page">
    <div class="profile-header">
      <el-avatar :size="64" :src="userInfo?.avatar || DEFAULT_AVATAR" class="avatar">
        <template #default>{{ (userInfo?.nickname || '我').slice(0, 1) }}</template>
      </el-avatar>
      <div class="profile-info">
        <div class="nickname">{{ userInfo?.nickname || '未登录' }}</div>
        <div class="phone">{{ userInfo?.phone || '-' }}</div>
      </div>
      <el-button v-if="userStore.isLoggedIn" size="small" round @click="openProfile">编辑资料</el-button>
    </div>

    <!-- 会员入口（B-10） -->
    <div class="member-entry" :class="{ active: memberInfo?.active }" @click="router.push('/member')">
      <el-icon :size="24"><Medal /></el-icon>
      <div class="member-entry-info">
        <div class="member-entry-title">校园外卖会员</div>
        <div class="member-entry-desc">
          {{ memberInfo?.active
            ? `生效中 · ${memberInfo.cycleType === 'YEAR' ? '年度' : '月度'}会员 · ${(memberInfo.endTime || '').replace('T', ' ').slice(0, 10)} 到期`
            : '开通会员享专享优惠券与优先配送' }}
        </div>
      </div>
      <el-icon class="arrow"><ArrowRight /></el-icon>
    </div>

    <el-card class="menu-card" shadow="never">
      <div class="menu-item" @click="router.push('/orders')">
        <el-icon><List /></el-icon>
        <span>我的订单</span>
        <el-icon class="arrow"><ArrowRight /></el-icon>
      </div>
      <div class="menu-item" @click="router.push('/addresses')">
        <el-icon><LocationInformation /></el-icon>
        <span>收货地址</span>
        <el-icon class="arrow"><ArrowRight /></el-icon>
      </div>
      <div class="menu-item" @click="router.push('/complaints')">
        <el-icon><Warning /></el-icon>
        <span>我的投诉</span>
        <el-icon class="arrow"><ArrowRight /></el-icon>
      </div>
      <div class="menu-item" @click="openPwd">
        <el-icon><Key /></el-icon>
        <span>修改密码</span>
        <el-icon class="arrow"><ArrowRight /></el-icon>
      </div>
    </el-card>

    <div class="logout">
      <el-button v-if="userStore.isLoggedIn" type="danger" plain size="large" class="action-btn" @click="handleLogout">
        退出该身份
      </el-button>
      <el-button v-else type="primary" size="large" class="action-btn" @click="router.push('/login')">去登录</el-button>
      <el-button class="action-btn" size="large" plain @click="goPortal">
        切换其他身份
      </el-button>
    </div>

    <el-dialog v-model="profileDialog" title="编辑个人资料" width="88%" append-to-body>
      <div class="avatar-row">
        <span class="label">头像</span>
        <ImageUpload v-model="profileForm.avatar" :width="72" :height="72" round />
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

    <el-dialog v-model="pwdDialog" title="修改密码" width="88%" append-to-body>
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
.mine-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 90px; }
.profile-header {
  display: flex; align-items: center; gap: 14px;
  background: linear-gradient(135deg, #ff7315, #ff9a3c);
  border-radius: var(--radius-lg); padding: 24px 16px; color: #fff;
  box-shadow: 0 4px 16px rgba(255, 115, 21, 0.28);
}
.avatar { border: 2px solid #fff; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.2); }
.profile-info { flex: 1; }
.nickname { font-size: 18px; font-weight: 600; }
.phone { font-size: 13px; opacity: .85; margin-top: 2px; }
.menu-card { margin-top: 12px; box-shadow: var(--shadow-card); }
.member-entry {
  display: flex; align-items: center; gap: 12px;
  margin-top: 12px; padding: 16px 14px; border-radius: var(--radius-lg);
  background: linear-gradient(135deg, #2b2b33, #43434d); color: #fff; cursor: pointer;
  box-shadow: var(--shadow-card); transition: transform 0.2s, opacity 0.2s;
}
.member-entry.active { background: linear-gradient(135deg, #d6a441, #f0c75e); }
.member-entry:active { transform: scale(0.99); opacity: 0.9; }
.member-entry-info { flex: 1; }
.member-entry-title { font-size: 16px; font-weight: 700; }
.member-entry-desc { font-size: 12px; opacity: 0.9; margin-top: 3px; }
.member-entry .arrow { color: rgba(255, 255, 255, 0.8); }
.menu-item {
  display: flex; align-items: center; gap: 12px; padding: 14px 8px;
  font-size: 15px; cursor: pointer; border-bottom: 1px solid #f5f5f5;
  transition: background 0.2s, padding-left 0.2s;
}
.menu-item:last-child { border-bottom: none; }
.menu-item:hover { background: rgba(255, 115, 21, 0.05); padding-left: 12px; }
.menu-item:active { background: rgba(255, 115, 21, 0.1); }
.menu-item .el-icon:first-child { color: var(--brand); }
.menu-item span { flex: 1; }
.arrow { color: #ccc; transition: transform 0.2s; }
.menu-item:hover .arrow { transform: translateX(3px); color: var(--brand); }
.logout { display: flex; gap: 12px; margin-top: 16px; }
.action-btn { flex: 1; min-width: 0; }
.avatar-row { display: flex; align-items: center; gap: 12px; }
.label { color: #666; }
</style>