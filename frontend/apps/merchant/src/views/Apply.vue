<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { merchantApi, buildFormData, AUDIT_STATUS_MAP, SHOP_CATEGORY_MAP } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 入驻申请（FR-02-01/02，接口清单 11/12/13）
 * 未申请/被驳回：填写并提交；审核中：查看进度；已通过：引导至店铺管理
 */
const loading = ref(false)
const submitting = ref(false)
const refreshing = ref(false)
const status = ref(null)

// certFile 为 File 原始对象，提交时经 buildFormData 转 multipart（接口清单 11）
const formRef = ref()
const form = ref({
  shopName: '',
  shopAddress: '',
  shopCategory: 'FAST_FOOD',
  contactName: '',
  contactPhone: '',
  description: '',
  certList: []
})

const rules = {
  shopName: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  shopAddress: [{ required: true, message: '请输入营业地址', trigger: 'blur' }],
  shopCategory: [{ required: true, message: '请选择店铺分类', trigger: 'change' }],
  contactName: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  contactPhone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }, { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

const categoryOptions = Object.entries(SHOP_CATEGORY_MAP).map(([v, i]) => ({ value: v, label: i.label }))
const certTypeOptions = [
  { label: '营业执照', value: 'LICENSE' },
  { label: '食品经营许可证', value: 'FOOD_CERT' }
]

const isPending = computed(() => status.value?.auditStatus === 'PENDING')
const isRejected = computed(() => status.value?.auditStatus === 'REJECTED')
const isApproved = computed(() => status.value?.auditStatus === 'APPROVED')
const showForm = computed(() => !status.value || isRejected.value)

const fetchStatus = async () => {
  loading.value = true
  try {
    status.value = await merchantApi.getApplyStatus()
  } catch (e) {
    status.value = null
  } finally {
    loading.value = false
  }
}
onMounted(fetchStatus)

const addCertFile = (u) => {
  const okExt = /\.(png|jpe?g|gif|webp|bmp)$/i.test(u.name)
  if (!okExt) {
    ElMessage.error('仅支持图片格式：jpg/png/gif/webp/bmp')
    return
  }
  if (u.size / 1024 / 1024 > 10) {
    ElMessage.error('文件大小不能超过10MB')
    return
  }
  const hasLicense = form.value.certList.some((c) => c.certType === 'LICENSE')
  form.value.certList.push({ certType: hasLicense ? 'FOOD_CERT' : 'LICENSE', file: u.raw })
}

const submitApply = async () => {
  await formRef.value.validate()
  if (!form.value.certList.length) {
    ElMessage.warning('请上传至少一张资质证明图片')
    return
  }
  submitting.value = true
  try {
    const formData = buildFormData({
      shopName: form.value.shopName.trim(),
      shopAddress: form.value.shopAddress.trim(),
      shopCategory: form.value.shopCategory,
      contactName: form.value.contactName.trim(),
      contactPhone: form.value.contactPhone,
      description: form.value.description.trim() || undefined,
      certTypes: form.value.certList.map((c) => c.certType),
      certFiles: form.value.certList.map((c) => c.file)
    })
    const res = await merchantApi.submitApply(formData)
    const id = res?.id
    ElMessage.success('入驻申请已提交，请等待平台审核')
    if (id) {
      status.value = { latestApplyId: id, applyNo: res.applyNo, auditStatus: res.auditStatus, hasShop: false }
    } else {
      fetchStatus()
    }
  } catch (e) { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}

const retryStatus = async () => {
  if (refreshing.value) return
  refreshing.value = true
  try {
    const s = await merchantApi.getApplyStatus()
    const prev = status.value ? { ...status.value } : null
    status.value = s
    const changed = !prev || prev.applyNo !== s?.applyNo || prev.auditStatus !== s?.auditStatus
    if (changed) {
      ElMessage.success('审核状态已更新')
    } else {
      ElMessage.success('已是最新审核状态')
    }
  } catch (e) {
    ElMessage.error('刷新失败，请稍后重试')
  } finally {
    refreshing.value = false
  }
}
</script>

<template>
  <div v-loading="loading" class="apply-page">
    <!-- 待审核 / 已通过 -->
    <el-card v-if="status && showForm === false" shadow="never" class="status-card">
      <template #header><span>入驻审核进度</span></template>
      <div class="status-line">
        <StatusTag :map="AUDIT_STATUS_MAP" :value="status.auditStatus" />
        <span class="apply-no" v-if="status.applyNo">申请编号：{{ status.applyNo }}</span>
      </div>
      <div v-if="isRejected && status.rejectReason" class="reject-reason">
        <el-alert type="error" :closable="false" title="驳回原因" :description="status.rejectReason" show-icon />
      </div>
      <div v-if="isApproved" class="approved-tip">
        <el-alert type="success" :closable="false" title="审核已通过" description="您已成功入驻，可前往店铺管理设置店铺信息并上架菜品。" show-icon />
        <el-button type="primary" class="go-btn" @click="$router.push('/shop')">前往店铺管理</el-button>
      </div>
      <div class="refresh-line">
        <el-button size="small" text type="primary" :loading="refreshing" @click="retryStatus">刷新审核状态</el-button>
      </div>
    </el-card>

    <!-- 提交表单 -->
    <el-card v-else shadow="never" class="form-card">
      <template #header><span>提交入驻申请</span></template>
      <el-alert type="info" :closable="false" show-icon class="tip">
        提交后将由平台审核（通常 1-3 个工作日内完成）。审核通过后即可开始营业。
      </el-alert>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="form">
        <el-form-item label="店铺名称" prop="shopName">
          <el-input v-model="form.shopName" maxlength="30" placeholder="如：老王黄焖鸡" />
        </el-form-item>
        <el-form-item label="营业地址" prop="shopAddress">
          <el-input v-model="form.shopAddress" maxlength="100" placeholder="如：校内商业街 A 栋 105" />
        </el-form-item>
        <el-form-item label="店铺分类" prop="shopCategory">
          <el-select v-model="form.shopCategory" style="width: 100%">
            <el-option v-for="c in categoryOptions" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系人" prop="contactName">
          <el-input v-model="form.contactName" maxlength="20" />
        </el-form-item>
        <el-form-item label="联系电话" prop="contactPhone">
          <el-input v-model="form.contactPhone" maxlength="11" />
        </el-form-item>
        <el-form-item label="店铺简介">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="选填，介绍店铺特色" />
        </el-form-item>
        <el-form-item label="资质证明">
          <div class="cert-list">
            <div v-for="(cert, idx) in form.certList" :key="idx" class="cert-item">
              <el-select v-model="cert.certType" class="cert-type">
                <el-option v-for="t in certTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
              <span class="cert-name">{{ cert.file.name }}</span>
              <el-button size="small" text type="danger" @click="form.certList.splice(idx, 1)">移除</el-button>
            </div>
            <div v-if="form.certList.length < 5" class="cert-add">
              <el-upload
                :show-file-list="false"
                :auto-upload="false"
                accept="image/*"
                :on-change="addCertFile"
              >
                <el-button size="small"><el-icon><Plus /></el-icon> 添加资质图片</el-button>
              </el-upload>
            </div>
          </div>
          <div class="form-tip">支持营业执照、食品经营许可证等图片，最多 5 张</div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" :loading="submitting" @click="submitApply">提交入驻申请</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<style scoped>
.apply-page { max-width: 720px; }
.status-card .status-line { display: flex; align-items: center; gap: 12px; }
.apply-no { color: #999; font-size: 13px; }
.reject-reason { margin-top: 12px; }
.approved-tip { margin-top: 12px; }
.go-btn { margin-top: 12px; }
.refresh-line { margin-top: 12px; }
.form-card :deep(.tip) { margin-bottom: 20px; }
.form { margin-top: 8px; }
.cert-list { display: flex; flex-direction: column; gap: 8px; width: 100%; }
.cert-item { display: flex; align-items: center; gap: 10px; }
.cert-type { width: 160px; }
.cert-name { flex: 1; color: #333; font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.form-tip { color: #999; font-size: 12px; margin-top: 6px; }
</style>