<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { shopApi, fenToYuanNum, yuanToFen } from '@xywm/shared'
import { ImageUpload, DishImage } from '@xywm/fe/components'

/**
 * 菜单管理（FR-04-01~04，接口清单 26~33）
 * 菜品分类 CRUD + 菜品 CRUD + 上下架
 */
const categories = ref([])
const dishes = ref([])
const total = ref(0)
const loading = ref(false)
const dishLoading = ref(false)

const query = reactive({ categoryId: undefined, page: 1, size: 10 })

const catDialog = ref(false)
const dishDialog = ref(false)
const savingCat = ref(false)
const savingDish = ref(false)
const editingDishId = ref(null)

const catFormRef = ref()
const catForm = ref({ name: '', sortOrder: 0 })
const dishFormRef = ref()
const dishForm = ref({
  categoryId: undefined,
  name: '',
  image: '',
  price: '0.00',
  description: '',
  tag: '',
  stock: null
})

const catRules = { name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }] }
const dishRules = {
  name: [{ required: true, message: '请输入菜品名', trigger: 'blur' }],
  price: [
    { required: true, message: '请输入单价', trigger: 'blur' },
    { pattern: /^\d+(\.\d{1,2})?$/, message: '金额格式不正确', trigger: 'blur' }
  ]
}

const fetchCategories = async () => {
  try {
    categories.value = await shopApi.getMenuCategories() || []
  } catch (e) {
    categories.value = []
  }
}

const fetchDishes = async () => {
  dishLoading.value = true
  try {
    const res = await shopApi.getShopDishList({
      categoryId: query.categoryId || undefined,
      page: query.page,
      size: query.size
    })
    dishes.value = (res && res.records) || []
    total.value = (res && res.total) || 0
  } catch (e) {
    dishes.value = []
  } finally {
    dishLoading.value = false
  }
}

onMounted(() => {
  fetchCategories()
  fetchDishes()
})

// ---- 分类 ----
const openAddCat = () => {
  catForm.value = { name: '', sortOrder: 0 }
  catDialog.value = true
}
const openEditCat = (row) => {
  catForm.value = { id: row.id, name: row.name, sortOrder: row.sortOrder }
  catDialog.value = true
}
const saveCat = async () => {
  await catFormRef.value.validate()
  savingCat.value = true
  try {
    if (catForm.value.id) {
      await shopApi.updateMenuCategory(catForm.value.id, { name: catForm.value.name, sortOrder: catForm.value.sortOrder })
      ElMessage.success('分类已更新')
    } else {
      await shopApi.addMenuCategory({ name: catForm.value.name, sortOrder: catForm.value.sortOrder })
      ElMessage.success('分类已新增')
    }
    catDialog.value = false
    fetchCategories()
  } catch (e) { /* 拦截器已提示 */ } finally {
    savingCat.value = false
  }
}
const removeCat = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除分类「${row.name}」吗？该分类下若有菜品将无法删除。`, '提示', { type: 'warning' })
  } catch (e) { return }
  try {
    await shopApi.deleteMenuCategory(row.id)
    ElMessage.success('分类已删除')
    if (query.categoryId === row.id) query.categoryId = undefined
    fetchCategories()
    fetchDishes()
  } catch (e) { /* 拦截器已提示 */ }
}

// ---- 菜品 ----
const openAddDish = () => {
  editingDishId.value = null
  dishForm.value = {
    categoryId: query.categoryId || categories.value[0]?.id,
    name: '',
    image: '',
    price: '0.00',
    description: '',
    tag: '',
    stock: null
  }
  dishDialog.value = true
}
const openEditDish = (row) => {
  editingDishId.value = row.id
  dishForm.value = {
    categoryId: row.categoryId,
    name: row.name,
    image: row.image || '',
    price: fenToYuanNum(row.price).toFixed(2),
    description: row.description || '',
    tag: row.tag || '',
    stock: row.stock ?? null
  }
  dishDialog.value = true
}
const saveDish = async () => {
  await dishFormRef.value.validate()
  savingDish.value = true
  try {
    const payload = {
      categoryId: dishForm.value.categoryId || undefined,
      name: dishForm.value.name.trim(),
      image: dishForm.value.image || undefined,
      price: yuanToFen(Number(dishForm.value.price)),
      description: dishForm.value.description || undefined,
      tag: dishForm.value.tag || undefined,
      stock: dishForm.value.stock === null || dishForm.value.stock === undefined ? undefined : Number(dishForm.value.stock)
    }
    if (editingDishId.value) {
      await shopApi.updateDish(editingDishId.value, payload)
      ElMessage.success('菜品已更新')
    } else {
      await shopApi.addDish(payload)
      ElMessage.success('菜品已新增')
    }
    dishDialog.value = false
    fetchDishes()
  } catch (e) { /* 拦截器已提示 */ } finally {
    savingDish.value = false
  }
}
const switchDish = async (row) => {
  const target = row.status === 1 ? 0 : 1
  try {
    await shopApi.switchDishStatus(row.id, target)
    ElMessage.success(target === 1 ? '菜品已上架' : '菜品已下架')
    fetchDishes()
  } catch (e) { /* 拦截器已提示 */ }
}

const searchByCategory = () => {
  query.page = 1
  fetchDishes()
}
</script>

<template>
  <div class="menu-page">
    <el-row :gutter="16">
      <el-col :span="7">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span>菜品分类</span>
              <el-button size="small" type="primary" @click="openAddCat">新增</el-button>
            </div>
          </template>
          <div class="cat-list">
            <el-empty v-if="categories.length === 0" description="暂无分类" :image-size="60" />
            <div v-for="c in categories" :key="c.id" class="cat-item" :class="{ active: query.categoryId === c.id }" @click="query.categoryId = c.id; searchByCategory()">
              <span class="cat-name">{{ c.name }}</span>
              <span class="cat-ops">
                <el-icon class="op" @click.stop="openEditCat(c)"><Edit /></el-icon>
                <el-icon class="op danger" @click.stop="removeCat(c)"><Delete /></el-icon>
              </span>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="17">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span>菜品列表{{ query.categoryId ? '（分类筛选）' : '' }}</span>
              <el-button size="small" type="primary" @click="openAddDish">新增菜品</el-button>
            </div>
          </template>

          <div v-loading="dishLoading">
            <el-table :data="dishes" stripe>
              <el-table-column label="菜品">
                <template #default="{ row }">
                  <div class="dish-cell">
                    <DishImage :src="row.image" :name="row.name" :size="56" :radius="8" />
                    <div class="dish-info">
                      <div class="dish-name">
                        {{ row.name }}
                        <el-tag v-if="row.status === 1" size="small" type="success">在售</el-tag>
                        <el-tag v-else size="small" type="info">下架</el-tag>
                      </div>
                      <div class="dish-extra">
                        {{ row.tag || '' }} {{ (row.stock !== null && row.stock !== undefined) ? `· 库存 ${row.stock}` : '' }} · 月销 {{ row.monthSales }}
                      </div>
                      <div v-if="row.description" class="dish-desc">{{ row.description }}</div>
                    </div>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="价格" width="110">
                <template #default="{ row }">¥{{ fenToYuanNum(row.price).toFixed(2) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="170">
                <template #default="{ row }">
                  <el-button size="small" text type="primary" @click="openEditDish(row)">编辑</el-button>
                  <el-button size="small" text :type="row.status === 1 ? 'warning' : 'success'" @click="switchDish(row)">
                    {{ row.status === 1 ? '下架' : '上架' }}
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
            <el-empty v-if="!dishLoading && dishes.length === 0" description="暂无菜品" />
            <el-pagination
              v-if="total > query.size"
              v-model:current-page="query.page"
              :page-size="query.size"
              :total="total"
              layout="prev, pager, next"
              class="pager"
              @current-change="fetchDishes"
            />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 分类对话框 -->
    <el-dialog v-model="catDialog" :title="catForm.id ? '编辑分类' : '新增分类'" width="420px" append-to-body>
      <el-form ref="catFormRef" :model="catForm" :rules="catRules" label-width="90px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="catForm.name" maxlength="20" />
        </el-form-item>
        <el-form-item label="排序值">
          <el-input-number v-model="catForm.sortOrder" :min="0" :max="999" />
          <span class="tip">值小在前</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="catDialog = false">取消</el-button>
        <el-button type="primary" :loading="savingCat" @click="saveCat">保存</el-button>
      </template>
    </el-dialog>

    <!-- 菜品对话框 -->
    <el-dialog v-model="dishDialog" :title="editingDishId ? '编辑菜品' : '新增菜品'" width="520px" append-to-body>
      <el-form ref="dishFormRef" :model="dishForm" :rules="dishRules" label-width="90px">
        <el-form-item label="所属分类">
          <el-select v-model="dishForm.categoryId" style="width: 100%" clearable placeholder="未分类">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜品名称" prop="name">
          <el-input v-model="dishForm.name" maxlength="50" />
        </el-form-item>
        <el-form-item label="图片">
          <ImageUpload v-model="dishForm.image" :width="80" :height="80" />
        </el-form-item>
        <el-form-item label="单价（元）" prop="price">
          <el-input v-model="dishForm.price" />
        </el-form-item>
        <el-form-item label="口味标签">
          <el-input v-model="dishForm.tag" maxlength="30" placeholder="如：微辣 / 加冰" />
        </el-form-item>
        <el-form-item label="库存（可选）">
          <el-input-number v-model="dishForm.stock" :min="0" placeholder="不限" />
        </el-form-item>
        <el-form-item label="菜品描述">
          <el-input v-model="dishForm.description" type="textarea" :rows="2" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dishDialog = false">取消</el-button>
        <el-button type="primary" :loading="savingDish" @click="saveDish">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.card-head { display: flex; justify-content: space-between; align-items: center; }
.cat-list { display: flex; flex-direction: column; gap: 6px; min-height: 200px; }
.cat-item { display: flex; justify-content: space-between; align-items: center; padding: 9px 12px; border-radius: 6px; cursor: pointer; border: 1px solid transparent; }
.cat-item:hover { background: #f5f7fa; }
.cat-item.active { background: #fff5ec; border-color: #ff9a3c; }
.cat-name { font-size: 14px; }
.cat-ops { display: flex; gap: 8px; }
.op { color: #409eff; }
.op.danger { color: #f56c6c; }
.dish-cell { display: flex; align-items: center; gap: 12px; }
.dish-name { font-size: 14px; font-weight: 500; display: flex; align-items: center; gap: 8px; }
.dish-extra { color: #999; font-size: 12px; margin-top: 2px; }
.dish-desc { color: #666; font-size: 12px; margin-top: 2px; }
.pager { justify-content: flex-end; margin-top: 12px; }
.tip { color: #999; font-size: 12px; margin-left: 8px; }
</style>