<template>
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

      <div class="uploadWarnText" v-if="hasUploadWarning">
        <div class="title">
          <svg t="1747279020622" class="icon mr-2" viewBox="0 0 1024 1024" version="1.1" xmlns="http://www.w3.org/2000/svg" p-id="1661" width="28" height="28"><path d="M1001.661867 796.544c48.896 84.906667 7.68 157.013333-87.552 157.013333H110.781867c-97.834667 0-139.050667-69.504-90.112-157.013333l401.664-666.88c48.896-87.552 128.725333-87.552 177.664 0l401.664 666.88zM479.165867 296.533333v341.333334a32 32 0 1 0 64 0v-341.333334a32 32 0 1 0-64 0z m0 469.333334v42.666666a32 32 0 1 0 64 0v-42.666666a32 32 0 1 0-64 0z" fill="#d81e06" p-id="1662"></path></svg>
          保密风险提示
        </div>
        <div class="context" v-html="uploadWarningHTML"></div>
      </div>
    </template>
  </upload>
</template>

<script>
import request from '@/utils/request'; 
import { fastDfs } from '@/config';
import templateUpload from "./templateUpload.vue";  
import { resetMessage, asyncExport } from '@/utils/auth';

export default {
  name: 'bwUpload',
  extends: templateUpload,
  data() {
    return {};
  },
  methods: {
    // 开始上传
    async startUpload(option) {
      this.$emit('startUpload', option);
      // 当单个文件上传是执行覆盖 删除当前文件
      if (this.cover) {
        const temp = JSON.parse(JSON.stringify(this.allFiles));
        for (let index = 0; index < temp.length; index++) {
          const element = temp[index];
          this.removeFileById(element.uid);
          this.removeFile(element.attId);
        }
      }
      const uploadDo = `${this.uploadUrl}upload.do`;
      const loadedSize = {}; // 已上传大小
      const { file } = option;
      const md5 = this.getMd5(file);
      const chunks = Math.ceil(file.size / this.chunkSize); // 计算分片数量
      const chunkPromise = [];
      // 循环分片数量
      let fileDfsPath = "";
      if (chunks > 1 && fastDfs) {
        const chunkFastForm = new FormData();
        chunkFastForm.append('action', 4);
        chunkFastForm.append('fileName', file.name);
        chunkFastForm.append('md5', md5);
        chunkFastForm.append('chunks', chunks);
        fileDfsPath = await request.post(uploadDo, chunkFastForm);
      }
      for (let i = 0; i < chunks; i++) {
        const chunkStart = i * this.chunkSize; // 分片开始值
        const chunkEnd = (i + 1) * this.chunkSize >= file.size ? file.size : (i + 1) * this.chunkSize; // 分片结束值
        // 分片检测
        const chunkForm = new FormData();
        chunkForm.append('action', 1);
        chunkForm.append('md5', md5);
        chunkForm.append('chunks', chunks);
        chunkForm.append('chunkSize', chunkEnd - chunkStart);
        chunkForm.append('chunk', i);
        chunkForm.append('filePath', fileDfsPath)
        // eslint-disable-next-line no-await-in-loop
        await request.post(uploadDo, chunkForm);
        // 分片上传
        const uploadForm = new FormData();
        uploadForm.append('action', 2);
        uploadForm.append('md5', md5);
        uploadForm.append('chunks', chunks);
        uploadForm.append('chunkSize', chunkEnd - chunkStart);
        uploadForm.append('chunk', i);
        uploadForm.append('name', file.name);
        uploadForm.append('type', file.type);
        uploadForm.append('size', file.size);
        uploadForm.append('lastModifiedDate', file.lastModifiedDate);
        uploadForm.append('file', file.slice(chunkStart, chunkEnd), file.name); // 当前分片文件
        uploadForm.append('filePath', fileDfsPath)
        // 上传配置 增加上传进度处理
        let that = this;
        const config = {
          timeout: Number(this.timeOut),
          onUploadProgress(progressEvent) {
            // 对原生进度事件的处理
            const percentage = parseInt((progressEvent.loaded / file.size) * 100);
            loadedSize[i] = percentage; // 当前分片进度
            let allProgress = 0; // 当前文件总进度
            for (const key in loadedSize) {
              allProgress += loadedSize[key];
            }
            // 设置文件进度
            option.onProgress({ percent: allProgress > 100 ? 100 : allProgress });
            that.$emit('progress', { uid: file.uid, name: file.name, size: file.size, attId: file.attId, md5: md5, progress: allProgress > 100 ? 100 : allProgress })
          },
        };
        // eslint-disable-next-line no-await-in-loop
        chunkPromise.push(await request.post(uploadDo, uploadForm, config));
      }
      // 开始合并分片
      const mergeForm = new FormData();
      mergeForm.append('action', 3);
      mergeForm.append('md5', md5);
      mergeForm.append('chunks', chunks);
      mergeForm.append('fileName', file.name);
      mergeForm.append('mainId', this.harsh ? null : this.businessMainId);
      mergeForm.append('mainType', this.thisMainType);
      mergeForm.append('fileSize', file.size);
      mergeForm.append('filePath', fileDfsPath)

      Promise.all(chunkPromise).then((result) => {
        // 开始合并分片
        request.post(uploadDo, mergeForm).then((res) => {
          if (res.code == 0) {
            option.onProgress({ percent: 100 });
            option.onSuccess();
            this.$emit('progress', { uid: file.uid, name: file.name, size: file.size, attId: file.attId, md5: md5, progress: 100 })
            const resFile = {
              name: file.name,
              attId: res.data.attId,
              uid: file.uid,
              fileSize: file.size,
            };
            if (this.cover) {
              this.fileList = [{
                name: file.name,
                attId: res.data.attId,
                uid: file.uid,
                fileSize: file.size,
              }];
            }
            if (this.showFileUrl) {
              resFile.path = window.URL && window.URL.createObjectURL(file);
            }
            this.files = this.files.concat([resFile]);
            // 单个文件上传成功
            this.$nextTick(()=> {
              this.$emit('onSuccess', resFile);
            })
          } else {
            this.fail(file, option);
          }
        }).catch((error) => {
          this.fail(file, option);
        });
      }).catch((error) => {
        this.fail(file, option);
      });
    },
    // 删除文件
    async removeFile(file, fileList) {
      let attId = '';
      let delFile = null;
      if (typeof file == 'string') {
        attId = file;
        delFile = { uid: attId }
      } else {
        delFile = this.getFileById(file.uid);
        attId = delFile ? delFile.attId : '';
      }

      // 当开启严苛模式时，删除只是本地移除文件，不会走接口进行移除
      if(this.harsh){
        fileList && (this.fileList = fileList);
        this.removeFileById(delFile.uid);
        this.$emit('onRemove', file);
        return 
      }

      if (attId) {
        await request.post(`${this.uploadUrl}delete.do`, {
          id: attId,
        });
        if (fileList) {
          this.fileList = fileList;
          this.removeFileById(delFile.uid);
        }
        this.$emit('onRemove', file);
      }
    },
    // 文件下载
    async downFile(attId) {
      const config = { responseType: 'blob', timeout: Number(this.timeOut) };
      const res =  await request.post(`${this.uploadUrl}download.do`, { id: attId }, config)
      asyncExport(res)
    },
    // 获取已上传的文件并显示
    async getUploadList() {
      if (this.businessMainId) {
        request.post(`${this.uploadUrl}list.do`, { mainId: this.businessMainId, mainType: this.thisMainType }).then(async (res) => {
          if (res.code == 0) {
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
              if (this.showFileUrl) {
                const config = { responseType: 'blob', timeout: Number(this.timeOut) };
                // eslint-disable-next-line no-await-in-loop
                const fileRes = await request.post(`${this.uploadUrl}download.do`, { id: res.data[i].id }, config);
                file.path = window.URL && window.URL.createObjectURL(new Blob([fileRes.blob]));
              }
              this.fileList.push(file);
            }
            this.$emit('onUploadList', this.fileList);
          } else {
            resetMessage({
              type: 'error',
              message: res.msg,
            });
          }
        });
      }
    },
  },
};
</script>

<style lang="scss" scoped>
@import "./public.scss";
</style>