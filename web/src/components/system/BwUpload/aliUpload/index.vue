<template>
  <!-- 此组件为系统阿里云上传组件 -->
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
        <el-button slot="trigger" size="small" type="primary">{{
          autoUpload ? "上传文件" : "选择文件"
        }}</el-button>
        <el-button v-if="!autoUpload" style="margin-left: 10px" size="small" type="primary"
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
import request from "@/utils/request";
import FileSaver from "file-saver";
import { uploader } from "@/config";
import templateUpload from "../localUpload/templateUpload.vue";
// eslint-disable-next-line @typescript-eslint/no-var-requires
const OSS = require("ali-oss");

export default {
  extends: templateUpload,
  data() {
    return {
      filePath: "",
      // 阿里云生成实例
      client: "",
    };
  },
  methods: {
    getFilePath(fileNames) {
      const d = new Date();
      const year = d.getFullYear();
      const month = d.getMonth() + 1;
      const date = d.getDate();
      const path = `${this.filePath}/${year}${month > 9 ? month : `0${month}`
        }${date}/${fileNames}`;
      return path;
    },
    // 获取ali-oss配置
    async initOssOption() {
      if (!uploader.oss.optionUrl) {
        return this.$message.error("请设置阿里云参数获取接口!");
      }
      const res = await request.post(uploader.oss.optionUrl, {});
      try {
        this.client = new OSS({
          accessKeyId: res.data.accessKeyId, // 临时KEY
          accessKeySecret: res.data.accessKeySecret, // 临时KEYSECRET
          bucket: res.data.bucket, // OSS bucket 名称
          region: res.data.region, // bucket 所在地址
          stsToken: res.data.securityToken, // 上传文件临时token
          secure: true, // 默认使用https请求
          // 刷新临时访问凭证。
          refreshSTSToken: async () => {
            const refreshRes = await request.post(uploader.oss.optionUrl, {});
            return {
              accessKeyId: refreshRes.data.accessKeyId, // 临时KEY
              accessKeySecret: refreshRes.data.accessKeySecret, // 临时KEYSECRET
              bucket: refreshRes.data.bucket, // OSS bucket 名称
              region: refreshRes.data.region, // bucket 所在地址
              stsToken: refreshRes.data.securityToken, // 上传文件临时token
              secure: true, // 默认使用https请求
            };
          },
        });
        // 设置alioss上传地址
        this.filePath = res.data.filePath ? res.data.filePath : "temp";
      } catch (error) {
        this.$message.error("阿里云参数获取失败")
      }
    },
    // 获取OSS 下载路径 传filename表示下载地址  无表示预览地址
    getOSSUrl(path, filename) {
      let response = {};
      if (filename) {
        response = {
          "content-disposition": `attachment; filename=${encodeURIComponent(
            filename,
          )}`,
        };
      }
      return this.client.signatureUrl(path, { response });
    },
    // 开始上传
    async startUpload(option) {
      this.$emit("startUpload", option);
      await this.initOssOption();
      // 当单个文件上传是执行覆盖 删除当前文件
      if (this.cover && this.allFiles.length == 1) {
        const temp = JSON.parse(JSON.stringify(this.allFiles[0]));
        this.removeFileById(temp.uid);
        this.removeFile(temp.attId);
      }
      try {
        const { file } = option; // 拿到 file
        const date = new Date().getTime();
        const fileNames = `${date}_${file.name}`;
        // 拼接文件名，保证唯一，这里使用时间戳+原文件名, 上传文件,这里是上传到OSS的 uploads文件夹下
        const filePath = this.getFilePath(fileNames);
        const that = this;
        this.client
          .multipartUpload(filePath, file, {
            parallel: 3,
            partSize: 5 * 1024 * 1024,
            progress: (p) => {
              option.onProgress({ percent: parseInt(p * 100) });
              that.$emit("progress", {
                uid: file.uid,
                name: file.name,
                size: file.size,
                attId: file.attId,
                md5: md5,
                progress: parseInt(p * 100),
              });
            },
          })
          .then((res) => {
            // this.client.put(filePath, file).then(res => {
            if (res.res.statusCode === 200) {
              // 单个文件上传成功
              const model = {
                fileName: file.name,
                filePath: res.name,
                fileSize: file.size,
                mainId: this.harsh ? null : this.businessMainId,
                mainType: this.mainType,
              };
              request.post(uploader.oss.saveFile, model).then((rjs) => {
                const resFile = {
                  name: file.name,
                  attId: rjs.data.fileId,
                  uid: file.uid,
                  fileSize: file.size,
                  filePath: res.name,
                };
                if (this.showFileUrl) {
                  resFile.fileUrl =
                    window.URL && window.URL.createObjectURL(file);
                }
                if (this.cover) {
                  this.fileList = [resFile];
                }
                this.files = this.files.concat([resFile]);
                this.$emit("onSuccess", resFile);
                option.onProgress({ percent: 100 });
                option.onSuccess();
                this.$emit("progress", {
                  uid: file.uid,
                  name: file.name,
                  size: file.size,
                  attId: file.attId,
                  md5: md5,
                  progress: 100,
                });
              });
            } else {
              this.fail(file, option);
            }
          });
      } catch (e) {
        this.fail(option.file, option);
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
      if (this.harsh) {
        fileList && (this.fileList = fileList);
        this.removeFileById(delFile.uid);
        this.$emit("onRemove", file);
        return;
      }

      if (attId) {
        const res = await request.post(uploader.oss.getFileById, { fileId: attId })
        await this.client.delete(res.data.filePath); // oss删除
        await request.post(uploader.oss.removeFile, { fileIds: [attId] }); // 附件表删除
        if (fileList) {
          this.fileList = fileList;
          this.removeFileById(delFile.uid);
        }
        this.$emit("onRemove", file);
      }
    },
    // 文件下载
    async downFile(attId) {
      const res = await request.post(uploader.oss.getFileById, { fileId: attId })
      const downUrl = this.getOSSUrl(res.filePath, res.fileName);
      FileSaver.saveAs(downUrl, res.fileName);
    },
    // 获取已上传的文件并显示
    async getUploadList() {
      if (!uploader.oss.getList) {
        return this.$message.error("请于config/index.js设置ali回显请求地址");
      }
      if (this.businessMainId) {
        const res = await request.post(uploader.oss.getList, {
          mainId: this.businessMainId,
          mainType: this.thisMainType,
        })
        this.appendFile(res);
      }
    }
  }
};
</script>

<style lang="scss" scoped>
@import "../localUpload/public.scss";
</style>