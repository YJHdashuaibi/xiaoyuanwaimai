<script setup>
import { onMounted, reactive, ref } from 'vue'
import { merchantApi, AUDIT_TARGET_MAP, AUDIT_ACTION_MAP, mapLabel } from '@xywm/shared'

/**
 * 审核记录（接口清单 21 GET /api/admin/audit/records，M09）
 */
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ targetType: '', page: 1, size: 10 })

const targetOptions = [
  { label: '全部类型', value: '' },
  { label: '入驻申请', value: 'SHOP_APPLY' },
  { label: '店铺资质变更', value: 'SHOP_INFO' }
]

const fetchList = async () => {
  loading.value = true
  try {
    const res = await merchantApi.listAuditRecords({
      targetType: query.targetType || undefined,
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

const search = () => {
  query.page = 1
  fetchList()
}
</script>

<template>
  <div class="records-page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="query.targetType" style="width: 180px" @change="search">
          <el-option v-for="t in targetOptions" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
      </div>

      <div v-loading="loading">
        <el-table :data="records" stripe>
          <el-table-column label="目标类型" width="150">
            <template #default="{ row }">{{ mapLabel(AUDIT_TARGET_MAP, row.targetType) }}</template>
          </el-table-column>
          <el-table-column prop="targetId" label="目标ID" width="90" />
          <el-table-column label="审核动作" width="100">
            <template #default="{ row }">
              <el-tag :type="row.action === 'APPROVE' ? 'success' : 'danger'" size="small">
                {{ mapLabel(AUDIT_ACTION_MAP, row.action) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="operatorName" label="审核人" width="120" />
          <el-table-column prop="remark" label="备注" min-width="200">
            <template #default="{ row }">{{ row.remark || '-' }}</template>
          </el-table-column>
          <el-table-column prop="auditTime" label="审核时间" width="170" />
        </el-table>
        <el-empty v-if="!loading && records.length === 0" description="暂无审核记录" />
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
  </div>
</template>

<style scoped>
.toolbar { margin-bottom: 16px; }
.pager { justify-content: flex-end; margin-top: 12px; }
</style>