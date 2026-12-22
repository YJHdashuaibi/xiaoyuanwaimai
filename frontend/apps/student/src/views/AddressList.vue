<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { authApi } from '@xywm/shared'

/**
 * 收货地址管理（FR-01-03，接口清单 6~10）
 */
const addressDialog = ref(false)
const rows = ref([])
const loading = ref(false)

const formRef = ref()
const form = ref({ id: null, receiverName: '', receiverPhone: '', detail: '', defaultFlag: 0 })
const rules = {
  receiverName: [{ required: true, message: '请输入收货人姓名', trigger: 'blur' }],
  receiverPhone: [{ required: true, message: '请输入收货电话', trigger: 'blur' }, { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }],
  detail: [{ required: true, message: '请输入收货地址详情', trigger: 'blur' }]
}

const fetchList = async () => {
  loading.value = true
  try {
    rows.value = await authApi.getAddressList() || []
  } catch (e) {
    rows.value = []
  } finally {
    loading.value = false
  }
}
onMounted(fetchList)

const openAdd = () => {
  form.value = { id: null, receiverName: '', receiverPhone: '', detail: '', defaultFlag: 0 }
  addressDialog.value = true
}
const openEdit = (row) => {
  form.value = { ...row }
  addressDialog.value = true
}

const save = async () => {
  await formRef.value.validate()
  try {
    if (form.value.id) {
      await authApi.updateAddress(form.value.id, form.value)
      ElMessage.success('修改成功')
    } else {
      await authApi.addAddress(form.value)
      ElMessage.success('新增成功')
    }
    addressDialog.value = false
    fetchList()
  } catch (e) { /* 拦截器已提示 */ }
}

const remove = async (row) => {
  try {
    await ElMessageBox.confirm('确定删除该地址吗？', '提示', { type: 'warning' })
  } catch (e) { return }
  try {
    await authApi.deleteAddress(row.id)
    ElMessage.success('删除成功')
    fetchList()
  } catch (e) { /* 拦截器已提示 */ }
}

const setDefault = async (row) => {
  try {
    await authApi.setDefaultAddress(row.id)
    ElMessage.success('已设为默认')
    fetchList()
  } catch (e) { /* 拦截器已提示 */ }
}
</script>

<template>
  <div class="address-page">
    <el-page-header @back="$router.back()">
      <template #content><span class="page-title">收货地址</span></template>
    </el-page-header>

    <div class="actions">
      <el-button type="primary" @click="openAdd">新增地址</el-button>
    </div>

    <div v-loading="loading" class="list">
      <el-empty v-if="!loading && rows.length === 0" description="暂无收货地址" />
      <el-card v-for="a in rows" :key="a.id" class="address-card" shadow="never">
        <div class="addr-main">
          <div class="addr-name">
            {{ a.receiverName }} {{ a.receiverPhone }}
            <el-tag v-if="a.defaultFlag === 1" size="small" type="warning">默认</el-tag>
          </div>
          <div class="addr-detail">{{ a.detail }}</div>
        </div>
        <div class="addr-ops">
          <el-button v-if="a.defaultFlag !== 1" size="small" text @click="setDefault(a)">设为默认</el-button>
          <el-button size="small" text @click="openEdit(a)">编辑</el-button>
          <el-button size="small" text type="danger" @click="remove(a)">删除</el-button>
        </div>
      </el-card>
    </div>

    <el-dialog v-model="addressDialog" :title="form.id ? '编辑地址' : '新增地址'" width="90%" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="收货人" prop="receiverName">
          <el-input v-model="form.receiverName" maxlength="20" />
        </el-form-item>
        <el-form-item label="联系电话" prop="receiverPhone">
          <el-input v-model="form.receiverPhone" maxlength="11" />
        </el-form-item>
        <el-form-item label="详细地址" prop="detail">
          <el-input v-model="form.detail" maxlength="100" placeholder="如：3号宿舍楼 501" />
        </el-form-item>
        <el-form-item label="设为默认">
          <el-switch v-model="form.defaultFlag" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addressDialog = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.address-page { max-width: 720px; margin: 0 auto; padding: 12px 12px 90px; }
.page-title { font-weight: 600; }
.actions { margin-top: 12px; }
.list { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; margin-top: 12px; }
.address-card { display: flex; flex-direction: column; justify-content: space-between; gap: 12px; }
.addr-name { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 500; word-break: break-all; }
.addr-detail { color: #666; font-size: 13px; margin-top: 4px; word-break: break-all; }
.addr-ops { display: flex; gap: 4px; justify-content: flex-end; border-top: 1px solid #f5f5f5; padding-top: 8px; }
@media (max-width: 560px) {
  .list { grid-template-columns: 1fr; }
}
</style>