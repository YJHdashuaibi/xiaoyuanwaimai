<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { merchantApi, SHOP_CATEGORY_MAP, mapLabel } from '@xywm/shared'

/**
 * 资质变更复核（FR-02-05，接口清单 18~20，M09）
 * 店铺新资质待复核：对比新旧证照，通过则新证照生效，驳回则保留原证照
 */
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10 })

const processing = ref(false)
const rejectVisible = ref(false)
const rejectForm = ref({ id: null, reason: '' })

/** 解析后端返回的附件元信息 JSON 数组字符串：[{name,url}] */
const parseAttach = (json) => {
  if (!json) return []
  try {
    const list = JSON.parse(json)
    return Array.isArray(list) ? list : []
  } catch (e) {
    return []
  }
}

const fetchList = async () => {
  loading.value = true
  try {
    const res = await merchantApi.listShopCertReview({ page: query.page, size: query.size })
    records.value = (res && res.records) || []
    total.value = (res && res.total) || 0
  } catch (e) {
    records.value = []
  } finally {
    loading.value = false
  }
}
onMounted(fetchList)

const approve = async (row) => {
  try {
    await ElMessageBox.confirm(`确认通过「${row.name}」的资质变更吗？新证照将替换当前公示资质。`, '资质复核', { type: 'warning' })
  } catch (e) { return }
  processing.value = true
  try {
    await merchantApi.auditShopCertApprove(row.id)
    ElMessage.success('已通过，新资质已生效')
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
    await merchantApi.auditShopCertReject(rejectForm.value.id, { reason: rejectForm.value.reason.trim() })
    ElMessage.success('已驳回，店铺继续使用原资质')
    rejectVisible.value = false
    fetchList()
  } catch (e) { /* 拦截器已提示 */ } finally {
    processing.value = false
  }
}
</script>

<template>
  <div class="audit-page">
    <el-card shadow="never">
      <template #header><span>待复核店铺（{{ total }}）</span></template>

      <div v-loading="loading">
        <el-empty v-if="!loading && records.length === 0" description="暂无待复核店铺" />
        <el-table v-else :data="records" stripe>
          <el-table-column prop="name" label="店铺名称" min-width="160" />
          <el-table-column label="分类" width="100">
            <template #default="{ row }">{{ mapLabel(SHOP_CATEGORY_MAP, row.category) }}</template>
          </el-table-column>
          <el-table-column label="当前证照（生效）">
            <template #default="{ row }">
              <div class="cert-thumbs">
                <el-image v-if="row.licenseUrl" :src="row.licenseUrl" fit="contain" class="thumb" :preview-src-list="[row.licenseUrl, row.foodCertUrl].filter(Boolean)" preview-teleported />
                <el-image v-if="row.foodCertUrl" :src="row.foodCertUrl" fit="contain" class="thumb" :preview-src-list="[row.licenseUrl, row.foodCertUrl].filter(Boolean)" preview-teleported />
                <span v-if="!row.licenseUrl && !row.foodCertUrl" class="none">-</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="新证照（待复核）">
            <template #default="{ row }">
              <div class="cert-thumbs">
                <el-image v-if="row.pendingLicenseUrl" :src="row.pendingLicenseUrl" fit="contain" class="thumb highlight" :preview-src-list="[row.pendingLicenseUrl, row.pendingFoodCertUrl].filter(Boolean)" preview-teleported />
                <el-image v-if="row.pendingFoodCertUrl" :src="row.pendingFoodCertUrl" fit="contain" class="thumb highlight" :preview-src-list="[row.pendingLicenseUrl, row.pendingFoodCertUrl].filter(Boolean)" preview-teleported />
                <span v-if="!row.pendingLicenseUrl && !row.pendingFoodCertUrl" class="none">-</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="submitTime" label="提交时间" width="170" />
          <el-table-column label="变更说明" min-width="160">
            <template #default="{ row }">
              <div v-if="row.pendingRemark" class="remark-cell">{{ row.pendingRemark }}</div>
              <span v-else class="none">-</span>
            </template>
          </el-table-column>
          <el-table-column label="证明材料" min-width="180">
            <template #default="{ row }">
              <div v-if="parseAttach(row.pendingAttach).length" class="attach-list">
                <a v-for="(f, i) in parseAttach(row.pendingAttach)" :key="i" :href="f.url" target="_blank" rel="noopener" class="attach-link">
                  <el-icon size="14"><Paperclip /></el-icon>{{ f.name }}
                </a>
              </div>
              <span v-else class="none">-</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="success" @click="approve(row)">通过</el-button>
              <el-button size="small" type="danger" @click="openReject(row)">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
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
.pager { justify-content: flex-end; margin-top: 12px; }
.cert-thumbs { display: flex; gap: 8px; }
.thumb { width: 72px; height: 56px; border: 1px solid #ebeef5; border-radius: 6px; background: #fafafa; cursor: zoom-in; }
.thumb.highlight { border-color: #ff9a3c; box-shadow: 0 0 0 1px #ff9a3c; }
.none { color: #ccc; }
.remark-cell { font-size: 13px; color: #333; line-height: 1.5; white-space: pre-wrap; word-break: break-all; }
.attach-list { display: flex; flex-direction: column; gap: 4px; }
.attach-link {
  display: inline-flex; align-items: center; gap: 4px;
  font-size: 13px; color: #409eff; text-decoration: none;
  max-width: 220px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.attach-link:hover { text-decoration: underline; }
</style>