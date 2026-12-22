<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { shopApi, buildFormData, SHOP_CATEGORY_MAP, SHOP_ZONE_MAP, mapLabel } from '@xywm/shared'
import { ImageUpload } from '@xywm/fe/components'

/**
 * 店铺管理（FR-03-01/02/05，接口清单 22~25）
 * 店铺基础信息查看与编辑、营业状态切换、资质变更（重新审核）
 */
const router = useRouter()

const loading = ref(false)
const shop = ref(null)
const editDialog = ref(false)
const certDialog = ref(false)
const saving = ref(false)
const submittingCert = ref(false)

const formRef = ref()
const form = ref({})

const categoryOptions = Object.entries(SHOP_CATEGORY_MAP).map(([v, i]) => ({ value: v, label: i.label }))
const zoneOptions = Object.entries(SHOP_ZONE_MAP).map(([v, i]) => ({ value: v, label: i.label }))
const certTypeOptions = [
  { label: '营业执照', value: 'LICENSE' },
  { label: '食品经营许可证', value: 'FOOD_CERT' }
]
const certList = ref([])
const certRemark = ref('')
const attachList = ref([])

const businessStatusOptions = [
  { label: '营业中', value: 1 },
  { label: '休息中', value: 0 }
]

// 编辑表单规则
const rules = {
  minPrice: [{ pattern: /^\d+(\.\d{1,2})?$/, message: '请输入正确的金额', trigger: 'blur' }],
  deliveryFee: [{ pattern: /^\d+(\.\d{1,2})?$/, message: '请输入正确的金额', trigger: 'blur' }]
}

const fetchShop = async () => {
  loading.value = true
  try {
    shop.value = await shopApi.getMyShop()
    if (shop.value === null || shop.value === undefined) {
      ElMessage.warning('您还未通过入驻审核，请先提交入驻申请')
      router.replace('/apply')
    }
  } catch (e) {
    shop.value = null
  } finally {
    loading.value = false
  }
}
onMounted(fetchShop)

const openEdit = () => {
  const s = shop.value
  form.value = {
    name: s.name,
    logo: s.logo,
    category: s.category,
    address: s.address,
    contactPhone: s.contactPhone,
    description: s.description,
    minPrice: s.minPrice ? (s.minPrice / 100).toFixed(2) : '',
    deliveryFee: s.deliveryFee ? (s.deliveryFee / 100).toFixed(2) : '',
    deliveryRange: s.deliveryRange,
    notices: s.notices,
    estimatedDeliveryMin: s.estimatedDeliveryMin,
    openTime: s.openTime,
    closeTime: s.closeTime
  }
  editDialog.value = true
}

const saveShop = async () => {
  await formRef.value.validate()
  saving.value = true
  try {
    const payload = {
      name: form.value.name || undefined,
      logo: form.value.logo || undefined,
      category: form.value.category || undefined,
      zone: form.value.zone || undefined,
      address: form.value.address || undefined,
      contactPhone: form.value.contactPhone || undefined,
      description: form.value.description || undefined,
      minPrice: form.value.minPrice !== '' ? Math.round(Number(form.value.minPrice) * 100) : undefined,
      deliveryFee: form.value.deliveryFee !== '' ? Math.round(Number(form.value.deliveryFee) * 100) : undefined,
      deliveryRange: form.value.deliveryRange || undefined,
      notices: form.value.notices || undefined,
      estimatedDeliveryMin: form.value.estimatedDeliveryMin || undefined,
      openTime: form.value.openTime || undefined,
      closeTime: form.value.closeTime || undefined
    }
    await shopApi.updateShopInfo(payload)
    ElMessage.success('店铺信息已更新')
    editDialog.value = false
    fetchShop()
  } catch (e) { /* 拦截器已提示 */ } finally {
    saving.value = false
  }
}

const switchStatus = async () => {
  try {
    await shopApi.switchBusinessStatus({ businessStatus: shop.value.businessStatus === 1 ? 0 : 1 })
    ElMessage.success(shop.value.businessStatus === 1 ? '已休息' : '已开始营业')
    fetchShop()
  } catch (e) { /* 拦截器已提示 */ }
}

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
  const hasLicense = certList.value.some((c) => c.certType === 'LICENSE')
  certList.value.push({ certType: hasLicense ? 'FOOD_CERT' : 'LICENSE', file: u.raw })
}

const addAttachFile = (u) => {
  const okExt = /\.(png|jpe?g|gif|webp|bmp|pdf|docx?|xlsx?|pptx?|txt)$/i.test(u.name)
  if (!okExt) {
    ElMessage.error('附件仅支持图片/PDF/Word/Excel/PowerPoint/TXT 格式')
    return
  }
  if (u.size / 1024 / 1024 > 10) {
    ElMessage.error('附件文件大小不能超过10MB')
    return
  }
  attachList.value.push(u.raw)
}

const openCert = () => {
  certList.value = []
  certRemark.value = ''
  attachList.value = []
  certDialog.value = true
}

const submitCert = async () => {
  if (!certList.value.length) {
    ElMessage.warning('请选择新的资质图片')
    return
  }
  submittingCert.value = true
  try {
    const formData = buildFormData({
      certTypes: certList.value.map((c) => c.certType),
      certFiles: certList.value.map((c) => c.file),
      remark: certRemark.value || undefined,
      attachFiles: attachList.value
    })
    await shopApi.submitShopCert(formData)
    ElMessage.success('资质变更已提交，等待平台复核')
    certDialog.value = false
    fetchShop()
  } catch (e) { /* 拦截器已提示 */ } finally {
    submittingCert.value = false
  }
}
</script>

<template>
  <div v-loading="loading" class="shop-page">
    <!-- 基础信息卡片 -->
    <el-card v-if="shop" shadow="never" class="shop-card">
      <div class="shop-head">
        <div class="shop-logo">
          <el-image :src="shop.logo || ''" fit="cover">
            <template #error>
              <div class="logo-fallback">{{ (shop.name || '店').slice(0, 1) }}</div>
            </template>
          </el-image>
        </div>
        <div class="shop-main">
          <div class="shop-name">{{ shop.name }}</div>
          <div class="shop-tags">
            <el-tag size="small" effect="plain">{{ mapLabel(SHOP_CATEGORY_MAP, shop.category) }}</el-tag>
            <el-tag v-if="shop.status === 0" size="small" type="danger">已被禁用</el-tag>
            <el-tag v-else size="small" :type="shop.businessStatus === 1 ? 'success' : 'info'">
              {{ shop.businessStatus === 1 ? '营业中' : '休息中' }}
            </el-tag>
            <el-tag v-if="shop.auditStatus === 'PENDING_REVIEW'" size="small" type="warning">资质复核中</el-tag>
          </div>
          <div class="shop-meta">地址：{{ shop.address }} · 电话：{{ shop.contactPhone }}</div>
        </div>
        <div class="shop-actions">
          <el-button type="primary" @click="openEdit">编辑信息</el-button>
          <el-button :type="shop.businessStatus === 1 ? 'warning' : 'success'"
              :disabled="shop.status === 0" @click="switchStatus">
            {{ shop.status === 0 ? '已被禁用' : (shop.businessStatus === 1 ? '切换休息' : '开始营业') }}
          </el-button>
          <el-button @click="openCert">提交资质变更</el-button>
        </div>
      </div>

      <el-descriptions :column="2" border class="desc">
        <el-descriptions-item label="起送价">¥{{ (shop.minPrice / 100).toFixed(2) }}</el-descriptions-item>
        <el-descriptions-item label="配送费">¥{{ (shop.deliveryFee / 100).toFixed(2) }}</el-descriptions-item>
        <el-descriptions-item label="配送范围">{{ shop.deliveryRange || '-' }}</el-descriptions-item>
        <el-descriptions-item label="预计送达">{{ shop.estimatedDeliveryMin || '-' }} 分钟</el-descriptions-item>
        <el-descriptions-item label="营业时间">{{ shop.openTime }} ~ {{ shop.closeTime }}</el-descriptions-item>
        <el-descriptions-item label="店铺状态">{{ shop.status === 1 ? '启用' : '停用' }}</el-descriptions-item>
        <el-descriptions-item label="店铺公告" :span="2">{{ shop.notices || '-' }}</el-descriptions-item>
        <el-descriptions-item label="店铺简介" :span="2">{{ shop.description || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <!-- 编辑信息 -->
    <el-dialog v-model="editDialog" title="编辑店铺信息" width="640px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="店铺名称" prop="name">
          <el-input v-model="form.name" maxlength="30" />
        </el-form-item>
        <el-form-item label="店铺Logo">
          <ImageUpload v-model="form.logo" :width="72" :height="72"/>
        </el-form-item>
        <el-form-item label="店铺分类">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="c in categoryOptions" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="配送商圈">
          <el-select v-model="form.zone" placeholder="选择配送商圈（学生端按此定位）" style="width: 100%">
            <el-option v-for="z in zoneOptions" :key="z.value" :label="z.label" :value="z.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="营业地址">
          <el-input v-model="form.address" maxlength="100" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.contactPhone" maxlength="11" />
        </el-form-item>
        <el-form-item label="起送价（元）" prop="minPrice">
          <el-input v-model="form.minPrice" placeholder="如：15.00" />
        </el-form-item>
        <el-form-item label="配送费（元）" prop="deliveryFee">
          <el-input v-model="form.deliveryFee" placeholder="如：2.00" />
        </el-form-item>
        <el-form-item label="配送范围">
          <el-input v-model="form.deliveryRange" maxlength="100" />
        </el-form-item>
        <el-form-item label="预计送达（分钟）">
          <el-input-number v-model="form.estimatedDeliveryMin" :min="5" :max="180" />
        </el-form-item>
        <el-form-item label="开店时间">
          <el-time-select v-model="form.openTime" start="00:00" step="00:30" end="23:30" placeholder="选择开店时间" />
        </el-form-item>
        <el-form-item label="关店时间">
          <el-time-select v-model="form.closeTime" start="00:00" step="00:30" end="23:30" placeholder="选择关店时间" />
        </el-form-item>
        <el-form-item label="店铺公告">
          <el-input v-model="form.notices" type="textarea" :rows="2" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="店铺简介">
          <el-input v-model="form.description" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveShop">保存</el-button>
      </template>
    </el-dialog>

    <!-- 资质变更 -->
    <el-dialog v-model="certDialog" title="提交资质变更" width="560px" append-to-body>
      <el-alert type="info" :closable="false" show-icon style="margin-bottom: 16px">
        提交后店铺进入"资质复核中"，审核通过前对外仍展示原资质。
      </el-alert>
      <el-form label-width="90px">
        <el-form-item label="变更说明">
          <el-input v-model="certRemark" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="请填写变更原因及说明（选填）" />
        </el-form-item>
        <el-form-item label="新资质图片">
          <el-upload :show-file-list="false" :auto-upload="false" accept="image/*" :on-change="addCertFile">
            <el-button size="small"><el-icon><Plus /></el-icon> 添加资质图片</el-button>
          </el-upload>
          <div class="cert-list" style="width: 100%; margin-top: 8px">
            <div v-for="(cert, idx) in certList" :key="idx" class="cert-item">
              <el-select v-model="cert.certType" class="cert-type">
                <el-option v-for="t in certTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
              <span class="cert-name">{{ cert.file.name }}</span>
              <el-button size="small" text type="danger" @click="certList.splice(idx, 1)">移除</el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="证明材料">
          <el-upload :show-file-list="false" :auto-upload="false" :on-change="addAttachFile">
            <el-button size="small"><el-icon><Paperclip /></el-icon> 添加附件文件</el-button>
            <template #tip>
              <div class="el-upload__tip" style="font-size: 12px">支持 PDF/Word/Excel/PPT/TXT/图片，单文件 ≤10MB，最多 5 个</div>
            </template>
          </el-upload>
          <div v-if="attachList.length" class="cert-list" style="width: 100%; margin-top: 8px">
            <div v-for="(file, idx) in attachList" :key="idx" class="cert-item">
              <span class="cert-name">{{ file.name }}</span>
              <el-button size="small" text type="danger" @click="attachList.splice(idx, 1)">移除</el-button>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="certDialog = false">取消</el-button>
        <el-button type="primary" :loading="submittingCert" @click="submitCert">提交审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.shop-page { min-height: 300px; }
.shop-card { padding: 8px 0; }
.shop-head { display: flex; align-items: center; gap: 16px; margin-bottom: 20px; flex-wrap: wrap; }
.shop-logo { width: 72px; height: 72px; border-radius: 10px; overflow: hidden; flex-shrink: 0; }
.shop-logo .el-image { width: 100%; height: 100%; }
.logo-fallback { width: 100%; height: 100%; display:flex; align-items:center; justify-content:center; background:#ff7315; color:#fff; font-size:28px; font-weight:700; }
.shop-main { flex: 1; min-width: 200px; }
.shop-name { font-size: 20px; font-weight: 700; }
.shop-tags { display: flex; gap: 8px; margin: 6px 0; }
.shop-meta { color: #999; font-size: 13px; }
.shop-actions { display: flex; gap: 8px; flex-wrap: wrap; }
.desc { margin-top: 8px; }
.cert-list { display: flex; flex-direction: column; gap: 8px; }
.cert-item { display: flex; align-items: center; gap: 10px; }
.cert-type { width: 160px; }
.cert-name { flex: 1; font-size: 13px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>