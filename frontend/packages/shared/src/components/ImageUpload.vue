<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { uploadFile } from '../api/file'
import { DEFAULT_AVATAR } from '../utils'

/**
 * 图片上传组件（接口清单 66 POST /api/file/upload）
 * 属性 modelValue 为图片 URL 字符串；上传成功后回填 URL（先传图后回填，§4.7）
 */
const props = defineProps({
  modelValue: { type: String, default: '' },
  width: { type: Number, default: 120 },
  height: { type: Number, default: 120 },
  limit: { type: Number, default: 1 },
  /** 圆形头像模式：预览与占位以圆形展示，供头像上传场景使用 */
  round: { type: Boolean, default: false }
})

const emit = defineEmits(['update:modelValue'])

const uploading = ref(false)
const imageUrl = ref(props.modelValue || '')

watch(
  () => props.modelValue,
  (v) => {
    imageUrl.value = v || ''
  }
)

const beforeUpload = (file) => {
  const okExt = /\.(png|jpe?g|gif|webp|bmp)$/i.test(file.name)
  if (!okExt) {
    ElMessage.error('仅支持图片格式：jpg/png/gif/webp/bmp')
    return false
  }
  if (file.size / 1024 / 1024 > 10) {
    ElMessage.error('文件大小不能超过10MB')
    return false
  }
  return true
}

const handleChange = async (fileItem) => {
  if (!beforeUpload(fileItem)) return
  uploading.value = true
  try {
    const result = await uploadFile(fileItem.raw)
    const url = result.url
    imageUrl.value = url
    emit('update:modelValue', url)
    ElMessage.success('上传成功')
  } catch (e) {
    /* 错误提示已由拦截器处理 */
  } finally {
    uploading.value = false
  }
}

const removeImage = () => {
  imageUrl.value = ''
  emit('update:modelValue', '')
}
</script>

<template>
  <div class="upload-image-wrap">
    <el-image
      v-if="imageUrl"
      :src="imageUrl"
      :style="{ width: width + 'px', height: height + 'px' }"
      fit="cover"
      class="upload-image-preview"
      :class="{ 'is-round': round }"
    >
      <template #error>
        <div class="img-error">图片加载失败</div>
      </template>
    </el-image>
    <div
      v-else
      class="upload-image-placeholder"
      :class="{ 'is-round': round }"
      :style="{ width: width + 'px', height: height + 'px', '--default-avatar': 'url(' + DEFAULT_AVATAR + ')' }"
    >
      <el-icon v-if="!round" class="upload-icon"><Plus /></el-icon>
    </div>
    <el-upload
      :show-file-list="false"
      :auto-upload="false"
      :on-change="handleChange"
      accept="image/*"
      class="upload-image-btn"
    >
      <el-button size="small" :loading="uploading">{{ imageUrl ? '更换' : '上传图片' }}</el-button>
    </el-upload>
    <el-button v-if="imageUrl" size="small" type="danger" text @click="removeImage">移除</el-button>
  </div>
</template>

<style scoped>
.upload-image-wrap {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  vertical-align: middle;
}
.upload-image-preview {
  border-radius: 6px;
  border: 1px solid #ebeef5;
  overflow: hidden;
}
.upload-image-placeholder {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  border: 1px dashed #dcdfe6;
  background: #fafafa;
  color: #c0c4cc;
}
.upload-image-preview.is-round,
.upload-image-placeholder.is-round {
  border-radius: 50%;
  border-color: #f0e0cf;
}
.upload-image-placeholder.is-round {
  background: var(--default-avatar) center/cover no-repeat;
  border: 1px solid #f0e0cf;
}
.upload-image-placeholder.is-round .upload-icon { display: none; }
.upload-icon {
  font-size: 22px;
}
.img-error {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  font-size: 12px;
  color: #909399;
}
</style>