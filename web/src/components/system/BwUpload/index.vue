<template>
  <!-- 上传组件 -->
  <component :is="type" v-bind="$attrs" v-on="$listeners" :ref="type">
    <template #custom>
      <slot name="default"></slot>
    </template>
  </component>
</template>

<script>
import aliUpload from "@/components/system/BwUpload/aliUpload/index.vue";
import localUpload from "@/components/system/BwUpload/localUpload/bwUpload.vue";
import obsUpload from "@/components/system/BwUpload/obsUpload/index.vue";
import minioUpload from '@/components/system/BwUpload/minioUpload/index.vue';
import uploadFolder from "@/components/system/BwUpload/uploadFolder/index.vue"
import { uploadType } from "@/config"
export default {
  components:{
    aliUpload,
    localUpload,
    obsUpload,
    minioUpload,
    uploadFolder
  },
  props:{
    type:{
      type: String,
      default: uploadType
    }
  },
  data(){
    return {}
  },
  methods: {
    // 删除文件
    delFileById(id) {
      this.$refs[this.type] && this.$refs[this.type].delFileById(id);
    },
    // 清空方法
    clearFiles(){
      this.$refs[this.type] && this.$refs[this.type].clearFiles()
    },
    // 手动调用上传
    handleClick(){
      this.$refs[this.type] && this.$refs[this.type].handleClick()
    },
  }
}
</script>