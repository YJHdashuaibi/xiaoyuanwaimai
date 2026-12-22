<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, SHOP_CATEGORY_MAP, AUDIT_STATUS_MAP, fenToYuanNum, mapLabel } from '@xywm/shared'
import { StatusTag } from '@xywm/fe/components'

/**
 * 商家管理（FR-09-03，接口清单 62/63，M09）
 * 管理员可查看全量店铺（含未审核/停用），启停用管控
 */
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ keyword: '', auditStatus: '', businessStatus: '', status: '', page: 1, size: 10 })

const auditOptions = [
  { label: '全部审核状态', value: '' },
  { label: '审核通过', value: 'APPROVED' },
  { label: '待审核', value: 'PENDING' },
  { label: '已驳回', value: 'REJECTED' },
  { label: '资质待复核', value: 'PENDING_REVIEW' }
]
const statusOptions = [
  { label: '全部店铺状态', value: '' },
  { label: '启用', value: 1 },
  { label: '停用', value: 0 }
]

const fetchList = async () => {
  loading.value = true
  try {
    const res = await adminApi.listAdminShops({
      keyword: query.keyword || undefined,
      auditStatus: query.auditStatus || undefined,
      status: query.status === '' ? undefined : Number(query.status),
      businessStatus: query.businessStatus === '' ? undefined : Number(query.businessStatus),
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

const toggleStatus = async (row) => {
  const target = row.status === 1 ? 0 : 1
  const label = target === 0 ? '停用' : '启用'
  try {
    await ElMessageBox.confirm(`确认${label}店铺「${row.name}」吗？${target === 0 ? '停用后该店铺从学生端列表消失且不可下单，管理端列表仍保留展示，可随时重新启用。' : ''}`, label + '店铺', { type: 'warning' })
  } catch (e) { return }
  try {
    await adminApi.setShopStatus(row.id, target)
    // 若当前筛选为「启用」，停用后该店会被 status=1 过滤而消失；
    // 自动切回「全部」筛选，确保店铺保留在管理端列表中并可随时重新启用（接口设计文档 §4.10 接口 63）
    if (target === 0 && query.status === 1) {
      query.status = ''
      ElMessage.success('店铺已停用，管理端列表仍保留展示，可随时重新启用')
    } else {
      ElMessage.success(`店铺已${label}`)
    }
    fetchList()
  } catch (e) { /* 拦截器已提示 */ }
}
</script>

<template>
  <div class="shops-page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="店铺名" clearable style="width: 200px" @keyup.enter="search" @clear="search" />
        <el-select v-model="query.auditStatus" style="width: 150px" @change="search">
          <el-option v-for="a in auditOptions" :key="a.value" :label="a.label" :value="a.value" />
        </el-select>
        <el-select v-model="query.status" style="width: 150px" @change="search">
          <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
      </div>

      <div v-loading="loading">
        <el-table :data="records" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column label="店铺" min-width="170">
            <template #default="{ row }">
              <div class="shop-cell">
                <div class="logo-fallback">{{ (row.name || '?').slice(0, 1) }}</div>
                <div>
                  <div class="shop-name">{{ row.name }}</div>
                  <div class="shop-cat">{{ mapLabel(SHOP_CATEGORY_MAP, row.category) }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="ownerPhone" label="店主手机号" width="130" />
          <el-table-column label="起送/配送费" width="120">
            <template #default="{ row }">¥{{ fenToYuanNum(row.minPrice).toFixed(2) }} / ¥{{ fenToYuanNum(row.deliveryFee).toFixed(2) }}</template>
          </el-table-column>
          <el-table-column label="审核状态" width="110">
            <template #default="{ row }"><StatusTag :map="AUDIT_STATUS_MAP" :value="row.auditStatus" /></template>
          </el-table-column>
          <el-table-column label="营业状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.businessStatus === 1 ? 'success' : 'info'" size="small">{{ row.businessStatus === 1 ? '营业中' : '休息中' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="店铺状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="月销/评分" width="110">
            <template #default="{ row }">{{ row.monthSales }} / {{ row.overallRating ?? '-' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="110" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 1" type="danger" size="small" plain @click="toggleStatus(row)">
                禁用
              </el-button>
              <el-button v-else type="success" size="small" @click="toggleStatus(row)">
                启用
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && records.length === 0" description="暂无商家" />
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
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; flex-wrap: wrap; }
.shop-cell { display: flex; align-items: center; gap: 10px; }
.shop-logo { width: 40px; height: 40px; border-radius: 6px; flex-shrink: 0; }
.logo-fallback { width: 40px; height: 40px; display: flex; align-items: center; justify-content: center; background: #ff7315; color: #fff; font-weight: 600; border-radius: 6px; }
.shop-name { font-size: 14px; font-weight: 500; }
.shop-cat { color: #999; font-size: 12px; margin-top: 2px; }
.pager { justify-content: flex-end; margin-top: 12px; }
</style>