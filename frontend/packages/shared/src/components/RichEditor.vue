<script setup>
import '@wangeditor/editor/dist/css/style.css'
import { onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { uploadFile } from '../api/file'
import { ElMessage } from 'element-plus'

/**
 * 富文本编辑器（wangEditor）封装
 * 图片上传对接接口清单 66 POST /api/file/upload（上传成功回填 URL，§4.14）
 * modelValue 为 HTML 字符串
 */
defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '请输入内容...' },
  height: { type: Number, default: 200 }
})
const emit = defineEmits(['update:modelValue'])

const editorRef = shallowRef()
const toolbarConfig = {}
const editorConfig = {
  placeholder: '请输入内容...',
  MENU_CONF: {
    uploadImage: {
      async customUpload(file, insertFn) {
        try {
          const result = await uploadFile(file)
          insertFn(result.url, '', result.url)
        } catch (e) {
          ElMessage.error('图片上传失败')
        }
      }
    }
  }
}

const handleCreated = (editor) => {
  editorRef.value = editor
}

const handleChange = (editor) => {
  emit('update:modelValue', editor.getHtml())
}

onBeforeUnmount(() => {
  if (editorRef.value) editorRef.value.destroy()
})
</script>

<template>
  <div>
    <Toolbar :editor="editorRef" :defaultConfig="toolbarConfig" mode="default" class="wangeditor-toolbar" />
    <Editor
      :modelValue="modelValue"
      :defaultConfig="editorConfig"
      mode="default"
      :style="{ height: height + 'px', overflowY: 'hidden' }"
      @onCreated="handleCreated"
      @onChange="handleChange"
    />
  </div>
</template>

<style scoped>
.wangeditor-toolbar {
  border-bottom: 1px solid #dcdfe6;
  z-index: 1;
}
</style>