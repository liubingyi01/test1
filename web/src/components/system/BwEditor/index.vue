<template>
  <!-- 此组件为系统富文本编辑器组件（wangEditor）如果业务复杂的可以考虑 tinymce -->
  <div>
    <Toolbar
      style="border: 1px solid #ccc"
      :editor="editor"
      :defaultConfig="toolbarConfig"
      :mode="mode"
    />
    <Editor
      class="editor"
      v-model="html"
      :defaultConfig="editorConfig"
      :mode="mode"
      @onCreated="onCreated"
    />
  </div>
</template>

<script>
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import "@wangeditor/editor/dist/css/style.css"
export default{
  components: { Editor, Toolbar },
  props:{
    value:{
      type: String,
      default: ''
    },
    // 是否禁用
    disabled:{
      type: Boolean,
      default: false
    }
  },
  watch: {
    value(newValue) {
      this.html = newValue;
    },
    html(newValue) {
      this.$emit('input', newValue);
    },
  },
  data() {
    return {
      editor: null,
      html: this.value,
      toolbarConfig: { },
      editorConfig: { 
        placeholder: '请输入内容...',
        MENU_CONF: {
          uploadImage: {
            customUpload: this.customUpload
          },
          uploadVideo:{
            customUpload: this.customUpload
          }
        }
      },
      mode: 'default', // or 'simple'
    }
  },
  methods: {
    onCreated(editor) {
      this.editor = Object.seal(editor) // 一定要用 Object.seal() ，否则会报错
      // 设置编辑器不可编辑
      if(this.disabled){ this.editor.disable() }
    },
    // 上传（图片和视频）的回调事件 result返回(图片和视频)上传后的网络地址即可
    async customUpload(file, result){
      // await 
      console.log(file);
      result('')
    }
  },
  // 组件销毁时，及时销毁编辑器
  beforeDestroy() {
    const editor = this.editor
    if (editor == null) return
    editor.destroy() 
  }
}
</script>

<style lang="scss" scoped>
.editor{
  height: 450px;
  overflow-y: hidden;
  border: 1px solid #ccc;
  border-top: 1px solid transparent;
}
</style>