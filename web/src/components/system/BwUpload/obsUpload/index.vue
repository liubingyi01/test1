<template>
  <!-- 此组件为系统华为云上传组件 -->
  <div>
    <upload v-bind="$attrs" :disabled="disabled" class="bw-upload" ref="upload" :multiple="multiple"
      with-credential="true" :show-file-list="showFileList" :accept="suffixName" :limit="limitFileNum"
      :on-exceed="handleExceed" :on-preview-file="previewFileFun" :on-preview="handlePreview"
      :before-remove="beforeRemove" :on-remove="removeFile" :on-success="onSuccess" :file-list="fileList"
      :http-request="startUpload" :before-upload="beforeUpload" :auto-upload="autoUpload" :showPreview="showPreview">
      <template v-if="$slots.custom">
        <slot name="custom"></slot>
      </template>
      <template v-if="!$slots.custom && showUploadBtn">
        <el-button slot="trigger" size="small" type="primary">{{ autoUpload ? '上传文件' : '选择文件' }}</el-button>
        <el-button v-if="!autoUpload" style="margin-left: 10px;" size="small" type="primary"
          @click="submitUpload">开始上传</el-button>
        <div slot="tip" class="el-upload__tip">
          <template>
            <span>仅支持上传{{ this.limitFileNum }}个</span>
            <span v-if="suffixName">{{ this.suffixName }}类型的</span>
            <span v-if="!suffixName">{{ this.limitFileSize }}M以内的</span>
            <span>文件。</span>
            <span v-if="noAllowFileType">不允许上传{{ this.noAllowFileType }}类型的文件。</span>
          </template>
        </div>
      </template>
    </upload>
  </div>
</template>

<script>
const obs = require('./esdk-obs-browserjs-without-polyfill-3.19.5.min.js');
import request from "@/utils/request";
import FileSaver from "file-saver";
import templateUpload from "../localUpload/templateUpload.vue";
import { uploader } from "@/config";
export default {
  extends: templateUpload,
  data() {
    return {
      // 华为云生成实例
      client: '',
      // 华为云上传bucket地址
      bucket: '',
    };
  },
  methods: {
    // 获取obs-oss配置
    async initObsOption() {
      if (!uploader.obs.optionUrl) { return this.$message.error('请设置阿里云参数获取接口!') }
      const res = await request.post(uploader.obs.optionUrl, {});
      this.client = new obs({
        access_key_id: res.data.ak,
        secret_access_key: res.data.sk,
        server: res.data.endpoint,
      });
      this.bucket = res.data.bucketName;
    },
    // 开始上传
    async startUpload(option) {
      // 当单个文件上传是执行覆盖 删除当前文件
      if (this.cover && this.allFiles.length == 1) {
        const temp = JSON.parse(JSON.stringify(this.allFiles[0]));
        this.removeFileById(temp.uid);
        this.removeFile(temp.attId);
      }

      await this.initObsOption()

      try {
        const { file } = option // 拿到 file
        const fileName = file.name.substr(0, file.name.lastIndexOf('.'));
        const date = new Date().getTime();
        const fileNames = `${date}_${fileName}`; // 拼接文件名，保证唯一，这里使用时间戳+原文件名
        this.client.putObject({
          Bucket: this.bucket,
          Key: fileNames,
          SourceFile: file,
        }, (err, result) => {
          if (err) {
            this.fail(option.file, option);
          } else {
            option.onSuccess({ ...result, file })
          }
        });
      } catch (e) {
        this.fail(option.file, option);
      }

    },
    // 单个文件上传成功
    onSuccess(res, file) {
      if (res) {
        const model = {
          attrId: res.CommonMsg.RequestId, // 必填
          attachType: '', // 非必填
          mianId: this.harsh ? null : this.businessMainId, // 非必填
          fileSize: res.file.size, // 必填
          fileName: res.file.name, // 必填
          description: '', // 非必填
          filePath: '', // 非必填
          md5: this.getMd5(file), // 非必填
        };
        request.post(uploader.obs.requestSuccessUrl, model).then(rjs => {
          const resFile = {
            name: file.name,
            attId: rjs.data.attId,
            uid: file.uid,
            fileSize: file.size,
            url: rjs.url,
          };
          this.files = this.files.concat([resFile]);
          this.$emit("onSuccess", resFile);
        })
      }
    },
    // 删除文件
    async removeFile(file, fileList) {
      let attId = "";
      let delFile = null;
      if (typeof file == "string") {
        attId = file;
      } else {
        delFile = this.getFileById(file.uid);
        attId = delFile ? delFile.attId : "";
      }

      // 当开启严苛模式时，删除只是本地移除文件，不会走接口进行移除
      if(this.harsh){
        fileList && (this.fileList = fileList);
        this.removeFileById(delFile.uid);
        this.$emit('onRemove', file);
        return 
      }

      if (attId) {
        await request.post(uploader.obs.removeUrl, { id: attId });
        if (fileList) {
          this.fileList = fileList;
          this.removeFileById(delFile.uid);
        }
        this.$emit("onRemove", file);
      }
    },
    // 文件下载
    async downFile(attId) {
      const config = { responseType: "blob", timeout: this.timeOut };
      const res = request.post(uploader.obs.uploadUrl, { id: attId }, config);
      const blob = new Blob([res.blob]);
      FileSaver.saveAs(blob, res.fileName);
    },
    // 获取已上传的文件并显示
    async getUploadList() {
      if (!uploader.obs.showListUrl) { return this.$message.error('请于config/index.js设置obs回显请求地址') }
      if (this.businessMainId) {
        const res = await request.post(uploader.obs.showListUrl, { mainId: this.businessMainId, mainType: this.thisMainType });
        this.appendFile(res)
      }
    },
  }
};
</script>

<style lang="scss" scoped>
@import "../localUpload/public.scss";
</style>