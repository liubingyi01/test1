<template>
  <div class="uploadFolder">
    <div :class="['btn', drag ? 'el-upload-dragger' : '', disabled ? 'disabled': '']" @click="uploadFolderFile" ref="uploadFolderRef">
      <template v-if="$slots.custom">
        <slot name="custom"></slot>
      </template>
      <el-button v-if="!$slots.custom && !drag" size="small" :disabled="disabled" type="primary">上传文件夹</el-button>
      <template v-if="!$slots.custom && drag">
        <i class="el-icon-upload"></i>
        <div class="el-upload__text">将文件夹拖到此处，或
          <em>点击上传</em>
        </div> 
      </template>
    </div>
    <div class="filterUploadStr" v-if="hasUploadFilterDetail">{{ filterUploadStr }}</div>
    <component :is="uploadType" class="uploader" v-model="fileList" ref="directoryUpload" :fileNum="9999" :mainType="mainType" :mainId="mainId" :showUploadBtn="false" 
    :multiple="true" :showFileList="showFileList" :chunkSize="chunkSize"  :timeOut="timeOut" :beforeRemoveFun="beforeRemoveFun" :harsh="harsh" v-on="$listeners">
    </component>
  </div>
</template>

<script>
import { uploadType, chunkSize, timeOut } from "@/config"
import { initDragUploadFolder, uploaderFolderRemoveEventListener } from "./dragUploadFolder"
import aliUpload from "@/components/system/BwUpload/aliUpload/index.vue";
import localUpload from "@/components/system/BwUpload/localUpload/bwUpload.vue";
import obsUpload from "@/components/system/BwUpload/obsUpload/index.vue";
import minioUpload from '@/components/system/BwUpload/minioUpload/index.vue';
export default {
  components : {
    aliUpload,
    localUpload,
    obsUpload,
    minioUpload
  },
  props: {
    // v-model属性
    value: {
      type: Array,
      default: () => [],
    },
    // 可上传文件个数
    fileNum: {
      default: 9999,
      type: [String, Number],
    },
    // 允许上传的文件类型
    allowFileType: {
      default: '',
    },
    // 单个文件限制大小单位M
    limitFileSize: {
      default: 50,
      type: [String, Number],
    },
    // 上传文件前方法
    beforeUploadFun: {
      type: Function,
      default: () => true,
    },
     // 上传文件时mainType
    mainType: {
      default: 'mainFile',
    },
    // 上传文件时mainId
    mainId: {
      default: '',
    },
    // 上传文件时文件分片大小
    chunkSize: {
      default: chunkSize,
    },
    // 上传接口超时时间
    timeOut: {
      default: timeOut,
      type: [String, Number],
    },
    // 删除文件前方法
    beforeRemoveFun: {
      type: Function,
      default: null,
    },
    // 忽略mainId(严苛模式)
    harsh: {
      type: Boolean,
      default: false,
    },
    // 是否需要文件夹上传筛选详情信息
    hasUploadFilterDetail: {
      type: Boolean,
      default : true
    },
    // 是否显示上传文件列表
    showFileList: {
      type: Boolean,
      default: true,
    },
    // 格式化生成树后的操作回调
    buildEnhancedTreeFn: {
      type: Function,
      default: null
    },
    // 是否禁用
    disabled: {
      type: Boolean,
      default: false
    },
    // 开启拖拽上传
    drag: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      // 当前文件dom结构
      fileDom: null,
      // 当前上传的文件集合列表
      fileList: [],
      // 上传筛选信息
      filterUploadStr: "",
      // 上传组件类型
      uploadType,
    }
  },
  watch: {
    fileList: {
      handler(n){
        this.$emit("input", n)
      },
      deep: true,
      immediate: true
    }
  },
  methods: {
    // 格式化生成树结构
    buildEnhancedTree(files) {
      const nodeMap = new Map(); // 存储所有节点引用
      const rootNodes = [];

      // 1. 遍历所有文件路径创建节点
      files.forEach(file => {
        const pathSegments = file.webkitRelativePath.split('/');
        
        // 为每个路径前缀创建节点（包括文件夹）
        let currentPath = '';
        pathSegments.forEach((segment, index) => {
          currentPath = currentPath ? `${currentPath}/${segment}` : segment;
          
          if (!nodeMap.has(currentPath)) {
            const isDirectory = index < pathSegments.length - 1;
            nodeMap.set(currentPath, {
              name: segment,
              isDirectory,
              children: [],
              path: currentPath
            });
          }
        });
      });

      // 2. 构建层级关系
      nodeMap.forEach((node, path) => {
        if (path.includes('/')) {
          // 非根节点：找到父节点并加入其children
          const parentPath = path.split('/').slice(0, -1).join('/');
          if (nodeMap.has(parentPath)) {
            nodeMap.get(parentPath).children.push(node);
          }
        } else {
          // 根节点
          rootNodes.push(node);
        }
      });

      console.log(rootNodes,"---")

      this.buildEnhancedTreeFn(rootNodes)
    },
    // 上传文件夹
    uploadFolderFile(){
      if(this.disabled){ return }
      // 移除当前dom结构
      if(this.fileDom){
        this.fileDom.remove();
      }
      // 创建上传文件dom
      let inputFile = document.createElement("input");
      inputFile.type = "file";
      inputFile.setAttribute("webkitdirectory", "webkitdirectory");
      inputFile.setAttribute("directory", "directory");
      inputFile.setAttribute("multiple", "multiple");
      inputFile.style.display = "none";
      document.body.appendChild(inputFile);
      // 全局变量挂接
      this.fileDom = inputFile;
      // 清空上一次文件检测的信息内容
      this.filterUploadStr = ""

      inputFile.addEventListener("change", this.setFile)

      inputFile.click();
    },
    // 过滤掉不能上传的文件并且统计
    async filterFilesFn(files){
      let result = [];

      let errorModel = {
        all: files.length,
        empty: 0,
        allowFileType: 0,
        hasName: 0,
        maxSize: 0,
        other: 0
      }

      for(let i = 0; i < files.length; i++){
        let file = files[i];
        // 首先移除空文件的
        if(file.size == 0){
          errorModel.empty += 1
          continue 
        }
        // 文件名后缀全部转换成小写
        const suffix = file.name.substring(file.name.lastIndexOf('.') + 1).toLowerCase();
        // 是否隶属于可上传的文件类型
        if(this.allowFileType && !this.allowFileType.includes(suffix)){
          errorModel.allowFileType += 1
          continue 
        }
        // 已上传文件中是否存在同名文件
        if(this.fileList.find(v=> v.name == file.name)){ 
          errorModel.hasName += 1
          continue 
        }
        // 选择文件中是否存在同名文件
        if(result.find(v=> v.name == file.name)){
          errorModel.hasName += 1
          continue 
        }
        // 是否超过最大上传大小限制
        if(file.size / 1024 / 1024 > Number(this.limitFileSize)){ 
          errorModel.maxSize += 1
          continue 
        }
        // 自定义校验
        if(this.beforeUploadFun){
          const designValidate = await this.beforeUploadFun(file);
          if(!designValidate){
            errorModel.other += 1
            continue 
          }
        }
        result.push(file)
      }

      // 生成校验信息
      this.hasUploadFilterDetail && this.generateErrorMessage(errorModel);

      return result
    },
    // 文件处理 【仅提供给按钮上传使用，拖拽上传目录结构会丢失，需要手动创建】
    async setFile(e){
      // 校验函数
      const targetFiles = e.target.files;
      // 生成树结构
      this.buildEnhancedTreeFn && this.buildEnhancedTree(Array.from(targetFiles));
      // 拆分上传逻辑
      this.publicUploadFile(targetFiles)
    },
    // 上传文件【方便拖拽上传使用，拖拽上传会导致目录结构丢失，会优化性能就不往File里写入，而是单独处理】
    async publicUploadFile(targetFiles){
      // 过滤掉不能上传的文件
      const filterFiles = await this.filterFilesFn(targetFiles);
      // 校验文件个数
      if((this.fileList.length + filterFiles.length) > this.fileNum){
        return this.$message.error("当前上传超出最大可上传文件数量")
      }

      // 开始上传文件
      this.$refs.directoryUpload.$refs.upload.$refs["upload-inner"].uploadFiles(filterFiles)
    },
    // 生成错误信息
    generateErrorMessage(model){
      let str = "";
      Object.keys(model).forEach(v=> {
        if(model[v]){
          switch(v){
            case "all": str += `文件夹共识别文件${model[v]}个。` ; break
            case "empty": str += `空文件${model[v]}个` ; break
            case "allowFileType":  str += `，非允许类型文件${model[v]}个`; break
            case "hasName": str += `，同名文件${model[v]}个,`; break
            case "maxSize": str += `，超过上传文件大小${model[v]}个`; break
            case "other": str += `，不符合规则文件${model[v]}个` ; break
          }
        }
      })
      this.filterUploadStr = str
    },
    // 删除文件
    delFileById(id) {
      this.$refs.directoryUpload && this.$refs.directoryUpload.delFileById(id);
    },
    // 清空方法
    clearFiles(){
      this.$refs.directoryUpload && this.$refs.directoryUpload.clearFiles();
    },
    // 手动调用上传
    handleClick(){
      this.uploadFolderFile()
    },
  },
  beforeDestroy(){
    uploaderFolderRemoveEventListener(this)
  },
  mounted() {
    initDragUploadFolder(this)
  }
}
</script>

<style lang="css" scoped>
.disabled{
  cursor: not-allowed;
}
.filterUploadStr{
  margin: 6px 0px;
  font-size: 13px;
  color: gray;
}

.uploader {
  margin-top: -30px;
}
</style>