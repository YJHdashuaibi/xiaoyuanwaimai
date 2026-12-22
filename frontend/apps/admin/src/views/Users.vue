<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi, ROLE_MAP, mapLabel } from '@xywm/shared'

/**
 * 用户管理（FR-09-02，接口清单 60/61，M09）
 */
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({ keyword: '', role: '', status: '', page: 1, size: 10 })

const roleOptions = [
  { label: '全部角色', value: '' },
  { label: '学生', value: 'STUDENT' },
  { label: '商家', value: 'MERCHANT' }
]
const statusOptions = [
  { label: '全部状态', value: '' },
  { label: '正常', value: 1 },
  { label: '封禁', value: 0 }
]

const fetchList = async () => {
  loading.value = true
  try {
    const res = await adminApi.listAdminUsers({
      keyword: query.keyword || undefined,
      role: query.role || undefined,
      status: query.status === '' ? undefined : Number(query.status),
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
  const label = target === 0 ? '封禁' : '解封'
  try {
    await ElMessageBox.confirm(`确认${label}用户「${row.nickname}」吗？`, label + '用户', { type: 'warning' })
  } catch (e) { return }
  try {
    await adminApi.setUserStatus(row.id, target)
    ElMessage.success(`用户已${label}`)
    fetchList()
  } catch (e) { /* 拦截器已提示 */ }
}
</script>

<template>
  <div class="users-page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="query.keyword" placeholder="手机号 / 昵称" clearable style="width: 220px" @keyup.enter="search" @clear="search" />
        <el-select v-model="query.role" style="width: 140px" @change="search">
          <el-option v-for="r in roleOptions" :key="r.value" :label="r.label" :value="r.value" />
        </el-select>
        <el-select v-model="query.status" style="width: 140px" @change="search">
          <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
      </div>

      <div v-loading="loading">
        <el-table :data="records" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="phone" label="手机号" width="130" />
          <el-table-column prop="nickname" label="昵称" min-width="150" />
          <el-table-column label="角色" width="100">
            <template #default="{ row }">
              <el-tag :type="ROLE_MAP[row.role]?.tag || 'info'" size="small">{{ mapLabel(ROLE_MAP, row.role) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '正常' : '封禁' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="注册时间" width="170" />
          <el-table-column label="操作" width="110" fixed="right">
            <template #default="{ row }">
              <el-button v-if="row.status === 1" type="danger" size="small" plain @click="toggleStatus(row)">
                封禁
              </el-button>
              <el-button v-else type="success" size="small" @click="toggleStatus(row)">
                解封
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && records.length === 0" description="暂无用户" />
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
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pager { justify-content: flex-end; margin-top: 12px; }
</style>