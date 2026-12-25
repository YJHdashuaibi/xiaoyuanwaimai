<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { couponApi } from '@xywm/shared'

/**
 * 优惠券管理（B-05 满减/优惠券，商家）
 * 发布任意额度满减券、上下架、删除；金额前端按元输入，提交时换算为分
 */
const loading = ref(false)
const list = ref([])
const dialog = ref(false)
const saving = ref(false)
const formRef = ref()

const form = ref({
  name: '',
  threshold: '',
  discount: '',
  timeRange: null
})

const rules = {
  name: [{ required: true, message: '请输入优惠券名称', trigger: 'blur' }],
  threshold: [{ pattern: /^\d+(\.\d{1,2})?$/, message: '请输入正确的金额', trigger: 'blur' }],
  discount: [{ pattern: /^\d+(\.\d{1,2})?$/, message: '请输入正确的金额', trigger: 'blur' }]
}

const fetchList = async () => {
  loading.value = true
  try {
    list.value = await couponApi.listMyCoupons()
  } catch (e) { /* 拦截器已提示 */ } finally {
    loading.value = false
  }
}
onMounted(fetchList)

const openCreate = () => {
  form.value = { name: '', threshold: '', discount: '', memberOnly: 0, timeRange: null }
  dialog.value = true
}

const submit = async () => {
  await formRef.value.validate()
  saving.value = true
  try {
    const threshold = form.value.threshold === '' ? 0 : Math.round(Number(form.value.threshold) * 100)
    const discount = Math.round(Number(form.value.discount) * 100)
    await couponApi.createCoupon({
      name: form.value.name,
      threshold,
      discount,
      // B-10：勾选后发布为会员专享券，非会员不可使用
      memberOnly: form.value.memberOnly ? 1 : 0,
      startTime: form.value.timeRange?.[0] || null,
      endTime: form.value.timeRange?.[1] || null
    })
    ElMessage.success('优惠券已发布')
    dialog.value = false
    fetchList()
  } catch (e) { /* 拦截器已提示 */ } finally {
    saving.value = false
  }
}

const toggleStatus = async (item) => {
  const next = item.status === 1 ? 0 : 1
  try {
    await couponApi.switchCouponStatus(item.id, next)
    ElMessage.success(next === 1 ? '已启用' : '已停用')
    fetchList()
  } catch (e) { /* 拦截器已提示 */ }
}

const remove = async (item) => {
  try {
    await ElMessageBox.confirm(`确定删除优惠券「${item.name}」吗？`, '提示', { type: 'warning' })
    await couponApi.deleteCoupon(item.id)
    ElMessage.success('已删除')
    fetchList()
  } catch (e) { /* 取消或拦截器已提示 */ }
}

const yuan = (fen) => (fen / 100).toFixed(2)
const rangeText = (item) => {
  if (!item.startTime && !item.endTime) return '长期有效'
  const s = item.startTime ? item.startTime.replace('T', ' ').slice(0, 16) : '立即'
  const e = item.endTime ? item.endTime.replace('T', ' ').slice(0, 16) : '长期'
  return `${s} ~ ${e}`
}
</script>

<template>
  <div v-loading="loading" class="coupon-page">
    <el-card shadow="never">
      <template #header>
        <div class="card-head">
          <span>满减优惠券</span>
          <el-button type="primary" :icon="Plus" @click="openCreate">发布优惠券</el-button>
        </div>
      </template>

      <el-empty v-if="!list.length" description="暂无优惠券，点击右上角发布" />

      <el-table v-else :data="list" stripe>
        <el-table-column prop="name" label="名称" min-width="140" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.memberOnly === 1" type="warning" effect="dark" size="small">会员专享</el-tag>
            <el-tag v-else type="info" effect="plain" size="small">普通券</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="优惠规则" min-width="120">
          <template #default="{ row }">
            <span class="rule">
              {{ row.threshold > 0 ? `满 ¥${yuan(row.threshold)} ` : '无门槛' }}减 ¥{{ yuan(row.discount) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="活动时间" min-width="200">
          <template #default="{ row }">{{ rangeText(row) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '生效中' : '已停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="toggleStatus(row)">
              {{ row.status === 1 ? '停用' : '启用' }}
            </el-button>
            <el-button size="small" type="danger" text @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialog" title="发布满减优惠券" width="520px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="优惠券名称" prop="name">
          <el-input v-model="form.name" maxlength="50" placeholder="如：新人满减券" />
        </el-form-item>
        <el-form-item label="使用门槛（元）" prop="threshold">
          <el-input v-model="form.threshold" placeholder="满多少可用，0 或留空表示无门槛" />
        </el-form-item>
        <el-form-item label="优惠金额（元）" prop="discount">
          <el-input v-model="form.discount" placeholder="减多少，如 5.00" />
        </el-form-item>
        <el-form-item label="会员专享">
          <el-switch v-model="form.memberOnly" :active-value="1" :inactive-value="0" />
          <span class="member-tip">开启后仅开通会员的学生可使用</span>
        </el-form-item>
        <el-form-item label="活动时间">
          <el-date-picker
            v-model="form.timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间（可空=立即生效）"
            end-placeholder="结束时间（可空=长期有效）"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.coupon-page { min-height: 300px; }
.card-head { display: flex; align-items: center; justify-content: space-between; }
.rule { color: #ff7315; font-weight: 600; }
.member-tip { color: #999; font-size: 12px; margin-left: 8px; }
</style>