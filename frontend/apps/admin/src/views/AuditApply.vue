<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { merchantApi, AUDIT_STATUS_MAP, SHOP_CATEGORY_MAP, CERT_TYPE_MAP, mapLabel, fenToYuanNum } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 入驻审核（FR-02-03/04，接口清单 14~17，M09）
 * 筛选待审核/已处理记录；详情弹窗；通过 / 驳回
 */
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ auditStatus: 'PENDING', page: 1, size: 10 })

const tabs = [
  { label: '待审核', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' }
]

// 详情
const detailVisible = ref(false)
const detail = ref(null)
const processing = ref(false)

// 驳回弹窗
const rejectVisible = ref(false)
const rejectForm = ref({ reason: '' })

const fetchList = async () => {
  loading.value = true
  try {
    const res = await merchantApi.listMerchantApply({
      auditStatus: query.auditStatus,
      page: query.page,
      size: query.size
    })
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
  query.auditStatus = v
  query.page = 1
  fetchList()
}

const openDetail = async (row) => {
  detailVisible.value = true
  detail.value = null
  try {
    detail.value = await merchantApi.getMerchantApplyDetail(row.id)
  } catch (e) { /* 拦截器已提示 */ }
}

const approve = async (row) => {
  try {
    await ElMessageBox.confirm(`确认通过商家「${row.shopName}」的入驻申请吗？通过后将自动创建店铺。`, '审核通过', { type: 'warning' })
  } catch (e) { return }
  processing.value = true
  try {
    await merchantApi.auditApplyApprove(row.id)
    ElMessage.success('已通过，店铺已创建')
    detailVisible.value = false
    fetchList()
  } catch (e) { /* 拦截器已提示 */ } finally {
    processing.value = false
  }
}

const openReject = (row) => {
  rejectForm.value = { id: row.id, reason: '' }
  rejectVisible.value = true
}

const reject = async () => {
  if (!rejectForm.value.reason.trim()) {
    ElMessage.warning('请填写驳回原因')
    return
  }
  processing.value = true
  try {
    await merchantApi.auditApplyReject(rejectForm.value.id, { reason: rejectForm.value.reason.trim() })
    ElMessage.success('已驳回该申请')
    rejectVisible.value = false
    detailVisible.value = false
    fetchList()
  } catch (e) { /* 拦截器已提示 */ } finally {
    processing.value = false
  }
}
</script>

<template>
  <div class="audit-page">
    <el-card shadow="never">
      <el-tabs :model-value="query.auditStatus" @tab-change="switchTab">
        <el-tab-pane v-for="t in tabs" :key="t.value" :label="t.label" :name="t.value" />
      </el-tabs>

      <div v-loading="loading">
        <el-table :data="records" stripe>
          <el-table-column label="申请编号" width="180">
            <template #default="{ row }"><span class="mono">{{ row.applyNo }}</span></template>
          </el-table-column>
          <el-table-column prop="shopName" label="店铺名称" min-width="150" />
          <el-table-column label="分类" width="100">
            <template #default="{ row }">{{ mapLabel(SHOP_CATEGORY_MAP, row.shopCategory) }}</template>
          </el-table-column>
          <el-table-column prop="contactName" label="联系人" width="100" />
          <el-table-column prop="contactPhone" label="联系电话" width="140" />
          <el-table-column prop="submitTime" label="提交时间" width="170" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><StatusTag :map="AUDIT_STATUS_MAP" :value="row.auditStatus" /></template>
          </el-table-column>
          <el-table-column label="操作" width="210" align="center" fixed="right">
            <template #default="{ row }">
              <div class="op-btns">
                <el-button size="small" plain type="primary" @click="openDetail(row)">查看</el-button>
                <template v-if="row.auditStatus === 'PENDING'">
                  <el-button size="small" type="success" @click="approve(row)">通过</el-button>
                  <el-button size="small" plain type="danger" @click="openReject(row)">驳回</el-button>
                </template>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && records.length === 0" description="暂无申请记录" />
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

    <!-- 详情 -->
    <el-dialog v-model="detailVisible" title="入驻申请详情" width="560px" append-to-body>
      <div v-if="detail" v-loading="detail === null" class="detail-wrap">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="申请编号" :span="2">{{ detail.applyNo }}</el-descriptions-item>
          <el-descriptions-item label="店铺名称">{{ detail.shopName }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ mapLabel(SHOP_CATEGORY_MAP, detail.shopCategory) }}</el-descriptions-item>
          <el-descriptions-item label="营业地址" :span="2">{{ detail.shopAddress }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ detail.contactName }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ detail.contactPhone }}</el-descriptions-item>
          <el-descriptions-item label="店铺简介" :span="2">{{ detail.description || '-' }}</el-descriptions-item>
          <el-descriptions-item label="拒绝原因" v-if="detail.rejectReason" :span="2" >
            <span style="color: #f56c6c">{{ detail.rejectReason }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <div class="cert-title">资质证明</div>
        <div class="cert-list">
          <div v-for="(cert, idx) in detail.certList" :key="idx" class="cert-item">
            <el-image :src="cert.url" fit="contain" class="cert-img" :preview-src-list="detail.certList.map(c => c.url)" :initial-index="idx" preview-teleported>
              <template #error>
                <div class="cert-img-error">
                  <el-icon><PictureFilled /></el-icon>
                  <span>图片加载失败</span>
                </div>
              </template>
            </el-image>
            <span>{{ mapLabel(CERT_TYPE_MAP, cert.certType) }}</span>
          </div>
        </div>
      </div>
      <template #footer>
        <template v-if="detail?.auditStatus === 'PENDING'">
          <el-button type="danger" plain :loading="processing" @click="openReject(detail)">驳回</el-button>
          <el-button type="success" :loading="processing" @click="approve(detail)">通过并创建店铺</el-button>
        </template>
        <el-button v-else @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 驳回原因 -->
    <el-dialog v-model="rejectVisible" title="填写驳回原因" width="420px" append-to-body>
      <el-input v-model="rejectForm.reason" type="textarea" :rows="4" maxlength="200" show-word-limit placeholder="请填写驳回原因（商家将看到）" />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="processing" @click="reject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.mono { font-family: Consolas, monospace; font-size: 13px; }
.pager { justify-content: flex-end; margin-top: 12px; }
.op-btns { display: flex; align-items: center; justify-content: center; gap: 6px; }
.op-btns .el-button { margin: 0; flex: 1; max-width: 64px; padding-left: 4px; padding-right: 4px; }
.detail-wrap { max-height: 60vh; overflow-y: auto; }
.cert-title { font-weight: 600; margin: 16px 0 10px; }
.cert-list { display: flex; gap: 14px; flex-wrap: wrap; }
.cert-item { display: flex; flex-direction: column; gap: 6px; font-size: 13px; color: #666; align-items: center; }
.cert-img { width: 160px; height: 120px; border: 1px solid #ebeef5; border-radius: 8px; background: #fafafa; }
.cert-img-error { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; height: 100%; color: #909399; font-size: 13px; }
.cert-img-error .el-icon { font-size: 28px; }
</style>