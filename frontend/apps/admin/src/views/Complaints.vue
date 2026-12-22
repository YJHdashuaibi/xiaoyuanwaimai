<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { reviewApi, COMPLAINT_STATUS_MAP, COMPLAINT_REASON_MAP, mapLabel } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 投诉处理（FR-08-03，接口清单 58/59，M09）
 * 待处理队列 + 处理（仅记录/责令整改/下架店铺）
 */
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ status: 'PENDING', page: 1, size: 10 })

const tabs = [
  { label: '待处理', value: 'PENDING' },
  { label: '处理中', value: 'PROCESSING' },
  { label: '已解决', value: 'RESOLVED' },
  { label: '已驳回', value: 'REJECTED' }
]

const dialogVisible = ref(false)
const detail = ref(null)
const form = ref({ result: '', action: 'NONE' })
const submitting = ref(false)

const actionOptions = [
  { label: '仅记录结论', value: 'NONE' },
  { label: '责令整改', value: 'WARN' },
  { label: '下架店铺', value: 'OFF_SHELF' }
]

const fetchList = async () => {
  loading.value = true
  try {
    const res = await reviewApi.listComplaints({ status: query.status, page: query.page, size: query.size })
    records.value = (res && res.records) || []
    total.value = (res && res.total) || 0
  } catch (e) {
    records.value = []
  } finally {
    loading.value = false
  }
}
onMounted(fetchList)

const switchTab = (v) => {
  query.status = v
  query.page = 1
  fetchList()
}

const openDialog = (row) => {
  detail.value = row
  form.value = { result: '', action: 'NONE' }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!form.value.result.trim()) {
    ElMessage.warning('请填写处理结果')
    return
  }
  if (form.value.action === 'OFF_SHELF') {
    try {
      await ElMessageBox.confirm('确认下架该店铺吗？下架后店铺即时从前端消失且不可下单。', '高危操作', { type: 'warning' })
    } catch (e) { return }
  }
  submitting.value = true
  try {
    await reviewApi.handleComplaint(detail.value.id, {
      result: form.value.result.trim(),
      action: form.value.action
    })
    ElMessage.success('投诉已处理')
    dialogVisible.value = false
    fetchList()
  } catch (e) { /* 拦截器已提示 */ } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="complaint-page">
    <el-card shadow="never">
      <el-tabs :model-value="query.status" @tab-change="switchTab">
        <el-tab-pane v-for="t in tabs" :key="t.value" :label="t.label" :name="t.value" />
      </el-tabs>

      <div v-loading="loading">
        <el-table :data="records" stripe>
          <el-table-column label="投诉编号" width="190">
            <template #default="{ row }"><span class="mono">{{ row.complaintNo }}</span></template>
          </el-table-column>
          <el-table-column prop="shopName" label="被投诉店铺" min-width="150" />
          <el-table-column label="类型" width="110">
            <template #default="{ row }"><el-tag size="small" effect="plain">{{ mapLabel(COMPLAINT_REASON_MAP, row.reasonType) }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="userPhone" label="投诉人" width="130" />
          <el-table-column label="内容" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">{{ row.content }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><StatusTag :map="COMPLAINT_STATUS_MAP" :value="row.status" /></template>
          </el-table-column>
          <el-table-column prop="createTime" label="投诉时间" width="170" />
          <el-table-column label="操作" width="110" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 'PENDING' || row.status === 'PROCESSING'" size="small" text type="primary" @click="openDialog(row)">处理</el-button>
              <el-button v-else size="small" text type="primary" @click="openDialog(row)">查看</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && records.length === 0" description="暂无投诉记录" />
        <el-pagination
          v-if="total > query.size"
          v-model:current-page="query.page"
          :page-size="query.size"
          :total="total"
          layout="prev, pager, next"
          class="pager"
          @current-change="fetchList"
        />
      </div>
    </el-card>

    <!-- 处理弹窗 -->
    <el-dialog v-model="dialogVisible" title="投诉详情及处理" width="560px" append-to-body>
      <template v-if="detail">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="投诉编号" :span="2">{{ detail.complaintNo }}</el-descriptions-item>
          <el-descriptions-item label="店铺">{{ detail.shopName }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ mapLabel(COMPLAINT_REASON_MAP, detail.reasonType) }}</el-descriptions-item>
          <el-descriptions-item label="投诉人">{{ detail.userPhone }}</el-descriptions-item>
          <el-descriptions-item label="投诉时间">{{ detail.createTime }}</el-descriptions-item>
          <el-descriptions-item label="状态" :span="2">
            <StatusTag :map="COMPLAINT_STATUS_MAP" :value="detail.status" />
          </el-descriptions-item>
        </el-descriptions>

        <div class="content-block">
          <div class="label">投诉内容</div>
          <div class="content">{{ detail.content }}</div>
        </div>

        <div v-if="detail.images && detail.images.length" class="content-block">
          <div class="label">投诉截图</div>
          <div class="imgs">
            <el-image
              v-for="(img, idx) in detail.images"
              :key="idx"
              :src="img"
              fit="cover"
              class="complain-img"
              :preview-src-list="detail.images"
              :initial-index="idx"
              preview-teleported
            />
          </div>
        </div>

        <template v-if="detail.status === 'PENDING' || detail.status === 'PROCESSING'">
          <el-divider />
          <el-form label-position="top">
            <el-form-item label="处理结果">
              <el-input v-model="form.result" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="描述核实情况与处理结论" />
            </el-form-item>
            <el-form-item label="处理动作">
              <el-radio-group v-model="form.action">
                <el-radio-button v-for="o in actionOptions" :key="o.value" :value="o.value">{{ o.label }}</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-form>
        </template>
        <div v-else-if="detail.handleResult" class="content-block">
          <div class="label">处理结果</div>
          <div class="content resolved">{{ detail.handleResult }}（{{ detail.handleTime }}）</div>
        </div>
      </template>

      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
        <el-button v-if="detail?.status === 'PENDING' || detail?.status === 'PROCESSING'" type="primary" :loading="submitting" @click="handleSubmit">提交处理</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.mono { font-family: Consolas, monospace; font-size: 13px; }
.pager { justify-content: flex-end; margin-top: 12px; }
.content-block { margin-top: 14px; }
.label { font-size: 13px; color: #999; margin-bottom: 6px; }
.content { background: #f7f8fa; border-radius: 6px; padding: 10px 12px; font-size: 14px; line-height: 1.6; }
.content.resolved { background: #f0f9eb; color: #529b2e; }
.imgs { display: flex; gap: 10px; }
.complain-img { width: 90px; height: 90px; border-radius: 6px; border: 1px solid #ebeef5; cursor: zoom-in; }
</style>