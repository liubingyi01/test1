<template>
  <!-- 送审资料导入页（设计 01 §6.1 场景 1「步骤页（Tab 内两段：批量 / 单工程）」） -->
  <div class="submission-import">
    <el-tabs v-model="activeTab" type="border-card">
      <!-- 段一：批量导入（UC-001） -->
      <el-tab-pane label="批量导入" name="batch">
        <bw-form ref="batchForm" :cols="batchFormCols" :model.sync="batchModel" :labelWidth="100">
          <template #files>
            <bw-upload
              v-model="batchModel.files"
              type="uploadFolder"
              :limit="0"
              :size="200"
              accept=".zip,.rar,.7z,.pdf,.xls,.xlsx,.doc,.docx,.bt1"
              :multiple="true"
              :autoUpload="false"
            />
          </template>
        </bw-form>
        <div class="mt-2">
          <el-button type="primary" size="small" :loading="uploading" @click="doBatchImport">批量导入</el-button>
          <el-button size="small" @click="resetBatch">重置</el-button>
        </div>
      </el-tab-pane>

      <!-- 段二：单工程导入（UC-002） -->
      <el-tab-pane label="单工程导入" name="single">
        <bw-form ref="singleForm" :cols="singleFormCols" :model.sync="singleModel" :labelWidth="100">
          <template #files>
            <bw-upload
              v-model="singleModel.files"
              type="uploadFolder"
              :limit="0"
              :size="200"
              accept=".zip,.rar,.7z,.pdf,.xls,.xlsx,.doc,.docx,.bt1"
              :multiple="true"
              :autoUpload="false"
            />
          </template>
        </bw-form>
        <div class="mt-2">
          <el-button type="primary" size="small" :loading="uploading" @click="doSingleImport">导入工程</el-button>
          <el-button size="small" @click="resetSingle">重置</el-button>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 场景 2：导入结果弹窗（主从：批次汇总 + 三个清单 Tab） -->
    <bw-popup :show.sync="resultShow" :title="'导入结果'" :width="70" :model.sync="resultModel">
      <div v-if="progress" class="progress-box">
        <p>
          批次号：{{ progress.batchNo }}
          <span class="ml-2">状态：{{ batchStatusText(progress.status) }}</span>
        </p>
        <el-progress :percentage="progress.percent || 0"></el-progress>
        <p class="mt-2">
          工程总数：{{ progress.total }} ｜ 成功：{{ progress.successProjects }}
          ｜ 择一排除：{{ progress.excludedFiles }} ｜ 未识别：{{ progress.unrecognizedFiles }}
        </p>
        <p v-if="progress.errorMsg" class="text-danger">{{ progress.errorMsg }}</p>
      </div>

      <el-tabs v-model="resultTab">
        <el-tab-pane label="工程清单" name="projects">
          <bw-table :cols="resultProjectCols" :data="resultData.projects || []" :paging="false"></bw-table>
        </el-tab-pane>
        <el-tab-pane label="择一排除清单" name="excluded">
          <bw-table :cols="resultExcludedCols" :data="resultData.excludedFiles || []" :paging="false"></bw-table>
        </el-tab-pane>
        <el-tab-pane label="未识别清单" name="unrecognized">
          <bw-table :cols="resultUnrecognizedCols" :data="resultData.unrecognizedFiles || []" :paging="false"></bw-table>
        </el-tab-pane>
      </el-tabs>

      <template #btns>
        <el-button type="primary" size="small" @click="closeResult">关闭结果弹窗</el-button>
      </template>
    </bw-popup>
  </div>
</template>

<script>
import {
  batchFormCols,
  singleFormCols,
  resultProjectCols,
  resultExcludedCols,
  resultUnrecognizedCols
} from './custom';
import {
  batchImport,
  singleImport,
  batchProgress,
  batchDetail
} from '@/api/submission';

/** 进度轮询间隔（毫秒），设计 §3.3 性能 ② 规定 2s */
const POLL_INTERVAL = 2000;

/** 轮询次数上限，避免异常情况下无限轮询（2s × 150 = 5 分钟） */
const MAX_POLL_TIMES = 150;

export default {
  name: 'SubmissionImport',
  data() {
    return {
      // 页签：批量 / 单工程
      activeTab: 'batch',
      uploading: false,

      // 批量导入表单
      batchFormCols,
      batchModel: { files: [], remark: '' },

      // 单工程导入表单
      singleFormCols,
      singleModel: { files: [], projectName: '' },

      // 结果弹窗
      resultShow: false,
      resultModel: {},
      resultTab: 'projects',
      resultProjectCols,
      resultExcludedCols,
      resultUnrecognizedCols,
      resultData: {},
      progress: null,

      // 轮询控制
      pollTimer: null,
      pollTimes: 0,
      currentBatchId: ''
    };
  },
  beforeDestroy() {
    this.clearPoll();
  },
  methods: {
    /**
     * 把 BwUpload 的回传值整理成 FormData。
     * @param {Array} files BwUpload 的 v-model 值
     * @returns {FormData|null} 无有效文件时返回 null
     */
    buildFormData(files) {
      const fd = new FormData();
      let count = 0;
      (files || []).forEach((item) => {
        // BwUpload 回传的可能是原始 File 或带 raw 的包装对象
        const raw = item && item.raw ? item.raw : item;
        if (raw instanceof File || raw instanceof Blob) {
          fd.append('files', raw, raw.name || ('file' + count));
          count += 1;
        }
      });
      return count > 0 ? fd : null;
    },

    /**
     * 批量导入：提交后立即返回 batchId，再轮询进度（设计 §5.2.1）。
     * @returns {Promise<void>}
     */
    async doBatchImport() {
      try {
        await this.$refs.batchForm.verify();
      } catch (e) {
        return;
      }
      const fd = this.buildFormData(this.batchModel.files);
      if (!fd) {
        this.$message.warning('请选择要导入的送审资料');
        return;
      }
      if (this.batchModel.remark) {
        fd.append('remark', this.batchModel.remark);
      }

      this.uploading = true;
      try {
        const res = await batchImport(fd);
        if (res.code !== '0' && res.code !== 0 && res.code !== 'success') {
          this.$message.error(res.msg || '导入失败');
          return;
        }
        this.$message.success(res.data.acceptedFiles + ' 个文件已受理，正在后台解析');
        this.currentBatchId = res.data.batchId;
        this.openResult(res.data.batchId);
      } catch (e) {
        this.$message.error('导入失败，请稍后重试');
      } finally {
        this.uploading = false;
      }
    },

    /**
     * 单工程导入：同步完成，直接展示结果（设计 §5.2.2）。
     * @returns {Promise<void>}
     */
    async doSingleImport() {
      try {
        await this.$refs.singleForm.verify();
      } catch (e) {
        return;
      }
      const fd = this.buildFormData(this.singleModel.files);
      if (!fd) {
        this.$message.warning('请选择要导入的工程文件');
        return;
      }
      if (this.singleModel.projectName) {
        fd.append('projectName', this.singleModel.projectName);
      }

      this.uploading = true;
      try {
        const res = await singleImport(fd);
        if (res.code !== '0' && res.code !== 0 && res.code !== 'success') {
          this.$message.error(res.msg || '导入失败');
          return;
        }
        const d = res.data || {};
        if (d.duplicated) {
          this.$message.warning('同名工程已存在，已新建');
        } else {
          this.$message.success('工程导入成功：' + (d.projectName || ''));
        }
        this.openResult(d.batchId);
      } catch (e) {
        this.$message.error('导入失败，请稍后重试');
      } finally {
        this.uploading = false;
      }
    },

    /**
     * 打开结果弹窗并开始轮询进度（设计 §6.1 场景 2「导入成功后自动弹出」）。
     * @param {String} batchId 批次 ID
     */
    openResult(batchId) {
      this.resultShow = true;
      this.resultTab = 'projects';
      this.currentBatchId = batchId;
      this.pollTimes = 0;
      this.refreshProgress();
      this.clearPoll();
      this.pollTimer = setInterval(this.refreshProgress, POLL_INTERVAL);
    },

    /**
     * 刷新一次批次进度；完成态则停止轮询并加载明细。
     * @returns {Promise<void>}
     */
    async refreshProgress() {
      if (!this.currentBatchId) {
        return;
      }
      this.pollTimes += 1;
      try {
        const res = await batchProgress({ batchId: this.currentBatchId });
        if (res && res.data) {
          this.progress = res.data;
          if (this.isFinished(res.data.status) || this.pollTimes >= MAX_POLL_TIMES) {
            this.clearPoll();
            this.loadDetail();
          }
        }
      } catch (e) {
        // 单次轮询失败不打断，等下一次
        if (this.pollTimes >= MAX_POLL_TIMES) {
          this.clearPoll();
        }
      }
    },

    /**
     * 判断批次是否已完成（SUCCESS / PARTIAL / FAILED 三态均视为结束）。
     * @param {String} status 批次状态
     * @returns {Boolean}
     */
    isFinished(status) {
      return status === 'SUCCESS' || status === 'PARTIAL' || status === 'FAILED';
    },

    /**
     * 加载批次结果明细的三个清单（设计 §5.2.9）。
     * @returns {Promise<void>}
     */
    async loadDetail() {
      try {
        const res = await batchDetail({ batchId: this.currentBatchId });
        if (res && res.data) {
          this.resultData = res.data;
          if (res.data.batch) {
            this.progress = res.data.batch;
          }
        }
      } catch (e) {
        this.$message.error('加载结果明细失败');
      }
    },

    /**
     * 关闭结果弹窗：只关 UI，数据保留，可再次打开（设计 §6.1 按钮 3）。
     */
    closeResult() {
      this.resultShow = false;
      this.clearPoll();
    },

    /**
     * 清除进度轮询定时器，防止内存泄漏。
     */
    clearPoll() {
      if (this.pollTimer) {
        clearInterval(this.pollTimer);
        this.pollTimer = null;
      }
    },

    /**
     * 批次状态中文文案。
     * @param {String} status 状态编码
     * @returns {String}
     */
    batchStatusText(status) {
      const map = {
        RUNNING: '处理中',
        SUCCESS: '成功',
        PARTIAL: '部分成功',
        FAILED: '失败'
      };
      return map[status] || status || '';
    },

    /**
     * 重置批量导入表单。
     */
    resetBatch() {
      this.batchModel = { files: [], remark: '' };
    },

    /**
     * 重置单工程导入表单。
     */
    resetSingle() {
      this.singleModel = { files: [], projectName: '' };
    }
  }
};
</script>

<style scoped>
.progress-box {
  margin-bottom: 16px;
}
.text-danger {
  color: #f56c6c;
}
</style>
