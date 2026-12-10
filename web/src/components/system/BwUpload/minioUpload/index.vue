<template>
  <!-- 此组件为系统minio上传组件 -->
  <upload v-bind="$attrs" :disabled="disabled" class="bw-upload" ref="upload" :multiple="multiple" with-credential="true" :show-file-list="showFileList"
  :accept="suffixName" :limit="cover ? limitFileNum + 1 : limitFileNum" :on-exceed="handleExceed" :on-preview-file="defaultViewFile"
  :on-preview="handlePreview" :showPreview="showPreview" :before-remove="beforeRemove" :on-remove="removeFile" :on-success="onSuccess"
  :file-list="fileList" :http-request="startUpload" :before-upload="beforeUpload" :auto-upload="autoUpload" :list-type="listType">
    <template v-if="$slots.custom">
      <slot name="custom"></slot>
    </template>
    <template v-if="!$slots.custom && showUploadBtn">
      <el-button slot="trigger" size="small" type="primary">{{autoUpload ? '上传文件' : '选择文件'}}</el-button>
      <el-button v-if="!autoUpload" style="margin-left: 10px;" size="small" type="primary" @click="submitUpload">开始上传</el-button>
      <div slot="tip" class="el-upload__tip" v-if="showTips">
        <template>
          <span>仅支持上传{{ this.limitFileNum }}个</span>
          <span v-if="suffixName">{{ this.suffixName }}类型的</span>
          <span v-if="!suffixName">{{this.limitFileSize}}M以内的</span>
          <span>文件。</span>
          <span v-if="noAllowFileType">不允许上传{{ this.noAllowFileType }}类型的文件。</span>
        </template>
      </div>
    </template>
  </upload>
</template>

<script>
import request from "@/utils/request";
import templateUpload from "../localUpload/templateUpload.vue";
import { uploader } from "@/config";
import { guid } from "@/utils/auth";
const Minio = require('./minio')
const stream = require('stream')

export default {
  extends: templateUpload,
  data() {
    return {
      // minio生成实例
      client: '',
      // minio bucket地址
      bucket: '',
    }
  },
  methods: {
    // 获取obs-oss配置
    async initMinioOption() {
      if (!uploader.minio.optionUrl) {
        return this.$message.error('请设置minIo参数获取接口!')
      }
      const res = await request.post(uploader.minio.optionUrl, {});
      this.client = new Minio.Minio.Client({
        endPoint: res.data.ip,
        port: Number(res.data.port),
        accessKey: res.data.accessKey, //username
        secretKey: res.data.secretKey, //password,
        sessionToken: res.data.sessionToken,
        useSSL: false,
      });

      this.bucket = res.data.bucketName;
    },
    // 开始上传
    async startUpload(option) {
      this.$emit('startUpload', option);
      // 获取minio上传参数
      try {
        await this.initMinioOption();
        // 当单个文件上传是执行覆盖 删除当前文件
        if (this.cover) {
          const temp = JSON.parse(JSON.stringify(this.allFiles));
          for (let index = 0; index < temp.length; index++) {
            const element = temp[index];
            this.removeFileById(element.uid);
            this.removeFile(element.attId);
          }
        }
      } catch (error) {
        console.log(error)
      }

      try {
        const { file } = option // 拿到 file
        const date = guid();
        const year = new Date().getFullYear();
        const month = new Date().getMonth() + 1;
        const day = new Date().getDate()
        const fileNames = `/${year}/${month}/${day}/${date}/${file.name}`; // 拼接文件名，保证唯一，这里使用时间戳+原文件名

        let reader = new FileReader();
        reader.readAsArrayBuffer(file);

        const metadata = {
          'content-type': file.type,
          'content-length': file.size
        }

        reader.onload = (e) => {
          let res = e.target.result; //ArrayBuffer
          const bufferStream = new stream.PassThrough()
          bufferStream.end(Buffer.from(res))
          try {
            this.client.putObject(this.bucket, fileNames, bufferStream, metadata, (err, etag) => {
              if (err) {
                this.fail(option.file, option);
              } else {
                option.onSuccess({
                  newFileName: fileNames,
                  ...etag,
                  file
                })
              }
            });
          } catch (error) {
            this.fail(option.file, option);
          }
        };
      } catch (e) {
        this.fail(option.file, option);
      }

    },
    // 单个文件上传成功
    onSuccess(res, file) {
      if (res) {
        const model = {
          attId: res.etag, // 必填
          attachType: this.thisMainType, // 非必填
          mainId: this.harsh ? null : this.businessMainId, // 非必填
          fileSize: res.file.size, // 必填
          fileName: res.file.name, // 必填
          description: '', // 非必填
          filePath: res.newFileName, // 非必填
          md5: this.getMd5(file), // 非必填
          webkitRelativePath: file.webkitRelativePath
        };
        request.post(uploader.minio.requestSuccessUrl, model).then(rjs => {
          const resFile = {
            name: file.name,
            attId: rjs.data.attId,
            uid: file.uid,
            fileSize: file.size,
            url: rjs.url,
            webkitRelativePath: file.webkitRelativePath
          };
          if (this.cover) {
            this.fileList = [{ ...resFile }];
          }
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
        delFile = { uid: attId }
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
        await request.post(uploader.minio.removeUrl, { id: attId });
        if (fileList) {
          this.fileList = fileList;
          this.removeFileById(delFile.uid);
        }
        this.$emit("onRemove", file);
      }
    },
    // 文件下载
    async downFile(attId) {
      const res = await request.post(uploader.minio.uploadUrl, { id: attId })
      window.open(res.data);
    },
    // 获取已上传的文件并显示
    async getUploadList() {
      if (!uploader.minio.showListUrl) {
        return this.$message.error('请于config/index.js设置minio回显请求地址')
      }
      if (this.businessMainId) {
        const res = await request.post(uploader.minio.showListUrl, {
          mainId: this.businessMainId,
          mainType: this.thisMainType
        })
        this.appendFile(res)
      }
    },
  },
};
</script>

<style lang="scss" scoped>
@import '../localUpload/public.scss';
</style>
