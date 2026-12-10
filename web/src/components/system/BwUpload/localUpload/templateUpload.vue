<template>
  <!-- 此为模板页面，后续接入的上传组件只需要继承当前页面即可 -->
  <div></div>
</template>

<script>
const { hex_md5 } = require('@/assets/secret/md5.js')
import { guid } from "@/utils/auth";
import { uploadUrl, apis } from "@/config";
import { uploadProps } from './public';
import upload from "./index.vue";
import { viewFile } from '@/utils/auth';
import { resetMessage } from '@/utils/auth';

export default {
  props: uploadProps,
  components: {
    upload
  },
  data() {
    return {
      suffixName: this.allowFileType,
      limitFileNum: Number(this.fileNum),
      uploadUrl: `${uploadUrl.replace(apis, "")}`,
      businessMainId: this.mainId,
      thisMainType: this.mainType,
      fileList: [],
      files: [],
      allFiles: [],
    };
  },
  watch: {
    // 监听重新获取上传列表
    mainId() {
      this.businessMainId = this.mainId;
      this.getUploadList();
    },
    mainType() {
      this.thisMainType = this.mainType;
      this.getUploadList();
    },
    // 文件监听
    fileList: {
      handler() {
        const temp = this.keyIsInArray(this.files, this.fileList, "uid");
        this.allFiles = JSON.parse(JSON.stringify(temp));
        this.$emit("input", temp);
        this.$baseEventBus.$emit('updateFile', temp)
      },
      immediate: true,
      deep: false
    },
    files: {
      handler() {
        const temp = this.keyIsInArray(this.files, this.fileList, "uid");
        this.allFiles = JSON.parse(JSON.stringify(temp));
        this.$emit("input", temp);
        this.$baseEventBus.$emit('updateFile', temp)
      },
      immediate: true,
      deep: false
    },
  },
  methods: {
    // 手动调用上传
    handleClick(){
      this.$refs.upload.$children[0]?.handleClick()
    },
    // 默认文件预览功能
    defaultViewFile(file){
      if(this.previewFileFun){
        this.previewFileFun(file)
      }else{
        viewFile(file.attId, this.previewEnauble)
      }
    },
    // 报错事件
    fail(file, option) {
      option.onError(file);
      // resetMessage.error(`${file.name}上传文件失败!`);
      this.$emit('onError', file)
    },
    // 限制
    handleExceed(files, fileList) {
      const msg = `当前限制选择${this.limitFileNum}个文件，本次选择了${
        files.length
      }个文件，共选择了${files.length + fileList.length}个文件`;
      resetMessage.error(msg);
    },
    onSuccess(res, file) {},
    // 上传前验证
    async beforeUpload(file) {
      const fileName = file.name;
      const suffix = fileName.substring(fileName.lastIndexOf('.') + 1).toUpperCase();
      let isSuffix = false;
      isSuffix = this.suffixName.toUpperCase().indexOf(suffix) !== -1;
      if (this.suffixName == '') {
        isSuffix = true;
      } else {
        const suffixNameAry = this.suffixName.toUpperCase().split(',');
        for (let i = 0; i < suffixNameAry.length; i++) {
          if (suffixNameAry[i] == suffix && suffixNameAry[i] != '') {
            isSuffix = true;
          }
        }
      }
      let isNoAllowFileType = true;
      if (this.noAllowFileType == '') {
        isNoAllowFileType = true;
      } else {
        const noAllowFileTypeAry = this.noAllowFileType.toUpperCase().split(',');
        for (let i = 0; i < noAllowFileTypeAry.length; i++) {
          if (noAllowFileTypeAry[i] == suffix && noAllowFileTypeAry[i] != '') {
            isNoAllowFileType = false;
          }
        }
      }
      const isLtM = file.size / 1024 / 1024 < Number(this.limitFileSize);
      const reName = this.cover || !this.getFileById(fileName, 'name'); // 文件名重名检测

      if (!isSuffix && !isLtM) {
        resetMessage.error(
          `上传文件类型必须是${this.suffixName}格式且上传文件大小不能超过${this.limitFileSize}MB!`,
        );
        return false
      } else if (!isSuffix) {
        resetMessage.error(`上传文件类型必须是${this.suffixName}格式!`);
        return false
      } else if (!isLtM) {
        resetMessage.error(`上传文件大小不能超过${this.limitFileSize}MB!`);
        return false
      } else if (!reName) {
        resetMessage.error('已上传文件列表中存在重名文件!');
        return false
      } else if (!isNoAllowFileType) {
        resetMessage.error(`${this.noAllowFileType}格式文件不允许上传!`);
        return false
      }else if(file.size == 0){
        resetMessage.error(`文件内容为空，不允许上传!`);
        return false
      }
      const msg = await this.beforeUploadFun(file);
      let flag = true;
      if (isSuffix && isLtM && reName && isNoAllowFileType && msg && typeof msg === 'string') {
        resetMessage.error(msg);
        flag = false;
      }
      return isSuffix && isLtM && reName && isNoAllowFileType && flag;
    },
    // 提交上传
    submitUpload() {
      this.$refs.upload.submit();
    },
    // 移除文件提示
    beforeRemove(file, fileList) {
      if (this.beforeRemoveFun) {
        const result = this.beforeRemoveFun(file, fileList);
        return result;
      }
      return this.$confirm(`确定删除 ${file.name} 文件？`, '提示信息');
    },
    // 获取文件
    getFileById(uid, key) {
      key = key || 'uid';
      for (let i = 0; i < this.files.length; i++) {
        if (uid == this.files[i][key]) {
          return this.files[i];
        }
      }
      for (let i = 0; i < this.fileList.length; i++) {
        if (uid == this.fileList[i][key]) {
          return this.fileList[i];
        }
      }
    },
    // 假删除
    removeFileById(uid, fileListDel) {
      const temp = JSON.parse(JSON.stringify(this.files));
      for (let i = 0; i < temp.length; i++) {
        if (uid == temp[i].uid) {
          temp.splice(i, 1);
        }
      }
      if (fileListDel) {
        const temp2 = JSON.parse(JSON.stringify(this.fileList));
        for (let i = 0; i < temp2.length; i++) {
          if (uid == temp2[i].uid) {
            temp2.splice(i, 1);
          }
        }
        this.fileList = temp2;
      }
      this.files = temp;
    },
    // 真删除
    delFileById(id) {
      this.$refs.upload.removeById(id);
    },
    // 点击文件下载文件
    handlePreview(file) {
      const AttFile = this.getFileById(file.uid);
      AttFile && this.downFile(AttFile.attId);
    },
    // 添加文件
    appendFile(res) {
      this.clearFiles();
      this.fileList = [];
      this.files = [];
      res.data = res.data ? res.data : [];
      for (let i = 0; i < res.data.length; i++) {
        const file = {
          name: res.data[i].fileName,
          attId: res.data[i].id,
          uid: res.data[i].id,
        };
        this.fileList.push(file);
      }
      this.$emit('onUploadList', this.fileList);
    },
    // 清空文件
    clearFiles() {
      this.fileList = [];
      this.files = [];
      this.$refs.upload && this.$refs.upload.clearFiles();
    },
    // 获取文件MD5
    getMd5(file) {
      // eslint-disable-next-line no-underscore-dangle
      return hex_md5(
        file.name + file.size + file.type + file.lastModified,
      );
    },
    // 获取上传组件mainId
    getMainId() {
      return this.businessMainId;
    },
    // files、file-list文件去重
    keyIsInArray(array1, array2, key) {
      const returnTemp = [];
      for (let i = 0; i < array2.length; i++) {
        let noHas = true;
        for (let j = 0; j < array1.length; j++) {
          if (array2[i][key] == array1[j][key]) {
            noHas = false;
          }
        }
        if (noHas) {
          returnTemp.push(array2[i]);
        }
      }
      return array1.concat(returnTemp);
    }
  },
  created() {},
  mounted() {
    if (this.businessMainId) {
      this.getUploadList();
    } else {
      this.businessMainId = guid();
    }
  },
  beforeDestroy() {
    this.$baseEventBus.$off('updateFile')
  }
};
</script>