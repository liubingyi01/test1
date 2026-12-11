<template>
  <!-- 工程列表页（设计 01 §6.1 场景 3「列表页」） -->
  <div class="submission-project">
    <!-- 搜索区：工程名称 / 电压等级 / 造价文件类型 / 处理状态 / 导入批次 -->
    <bw-search :cols="searchCols" :model="model" :selectUpdate="selectUpdate" :options="options" @search="search">
      <template #btns>
        <el-button size="small" @click="reset">重置</el-button>
      </template>
    </bw-search>

    <!-- 列表区 -->
    <bw-table
      ref="table"
      :cols="tableCols"
      url="/submission/project/load.do"
      :where="where"
      :pageSize="20"
    >
      <template #btns="val">
        <el-button type="text" size="small" @click="view(val.data)">查看</el-button>
        <el-button type="text" size="small" @click="remove(val.data)">删除</el-button>
        <el-button
          type="text"
          size="small"
          :disabled="val.data.processStatus !== 'FAILED'"
          @click="reprocess(val.data)"
        >重新处理</el-button>
      </template>
      <!-- 处理状态：RUNNING 时叠加进度百分比（设计 §6.2 process_progress 合并进 processStatus） -->
      <template #processStatus="val">
        <span>{{ statusText(val.data.processStatus) }}</span>
        <span v-if="val.data.processStatus === 'RUNNING' && val.data.processProgress">
          （{{ val.data.processProgress }}%）
        </span>
        <el-tooltip
          v-if="val.data.processStatus === 'FAILED' && val.data.failReason"
          :content="val.data.failReason"
          placement="top"
        >
          <i class="el-icon-warning-outline text-danger"></i>
        </el-tooltip>
      </template>
      <!-- 电压等级 / 造价文件类型：空值显示「—」（设计 §6.2 备注） -->
      <template #voltageLevel="val">
        <span>{{ val.data.voltageLevel || '—' }}</span>
      </template>
      <template #costFileType="val">
        <span>{{ costTypeText(val.data.costFileType) }}</span>
      </template>
    </bw-table>
  </div>
</template>

<script>
import { searchCols, tableCols } from './custom';
import {
  initSwProjectIndex,
  queryVoltageOptions,
  deleteSwProject,
  reprocessSwProject
} from '@/api/submission';

export default {
  name: 'SubmissionProject',
  data() {
    return {
      // 搜索栏绑定字段
      searchCols,
      model: {},
      where: {},

      // 表格绑定字段
      tableCols: tableCols,

      // 下拉选项：字典项走 selectUpdate，电压等级走 options
      selectUpdate: {},
      options: {}
    };
  },
  mounted() {
    this.initOptions();
  },
  methods: {
    /**
     * 初始化页面下拉数据源（设计 §6.3 数据源绑定契约）。
     *
     * 三处一致性：dicItems[].name 必须等于字段 prop，写入 selectUpdate[prop] 后
     * 由 BwSearch 的 :selectUpdate 绑定生效。
     * @returns {Promise<void>}
     */
    async initOptions() {
      // 字典项：造价文件类型 / 处理状态
      try {
        const res = await initSwProjectIndex({});
        const dicItems = (res && res.data && res.data.dicItems) || [];
        const update = {};
        dicItems.forEach((item) => {
          update[item.name] = item.values;
        });
        this.selectUpdate = update;
      } catch (e) {
        // 字典选项失效不阻断列表查询，仅下拉为空
      }

      // 电压等级：动态业务数据，独立接口返回字符串数组
      try {
        const res = await queryVoltageOptions({});
        const list = (res && res.data) || [];
        this.options = {
          voltageLevel: list.map((v) => ({ label: v, value: v }))
        };
      } catch (e) {
        this.options = { voltageLevel: [] };
      }
    },

    /**
     * 查询事件：把搜索条件写入 where 并刷新列表。
     * @param {Object} val 搜索表单值
     */
    search(val) {
      this.where = val || {};
      this.$refs.table.init && this.$refs.table.init();
    },

    /**
     * 重置事件：清空搜索条件并刷新列表（设计 §6.1 按钮 5）。
     */
    reset() {
      this.model = {};
      this.where = {};
      this.$refs.table.init && this.$refs.table.init();
    },

    /**
     * 查看事件：跳转 06 对比成果页（设计 §6.1 按钮 6）。
     * @param {Object} row 当前行
     */
    view(row) {
      this.$router.push({ path: '/result/view/' + row.id });
    },

    /**
     * 删除事件：二次确认后调用删除接口并刷新列表（设计 §5.2.7）。
     * @param {Object} row 当前行
     * @returns {Promise<void>}
     */
    async remove(row) {
      try {
        await this.$confirm('删除后该工程及其送审文件将被移除，是否继续?', '提示信息');
      } catch (e) {
        return;
      }
      try {
        await deleteSwProject({ id: row.id });
        this.$message.success('删除成功');
        this.$refs.table.init && this.$refs.table.init(true);
      } catch (e) {
        this.$message.error('删除失败');
      }
    },

    /**
     * 重新处理事件：仅失败状态可操作，成功后将状态重置为待处理（设计 §5.2.8）。
     * @param {Object} row 当前行
     * @returns {Promise<void>}
     */
    async reprocess(row) {
      try {
        await reprocessSwProject({ projectId: row.id });
        this.$message.success('已重置为待处理');
        this.$refs.table.init && this.$refs.table.init(true);
      } catch (e) {
        this.$message.error('重新处理失败');
      }
    },

    /**
     * 处理状态中文文案（字典 SW_PROJECT_STATUS）。
     * @param {String} status 状态编码
     * @returns {String}
     */
    statusText(status) {
      const map = {
        PENDING: '待处理',
        RUNNING: '处理中',
        DONE: '已完成',
        FAILED: '失败'
      };
      return map[status] || status || '—';
    },

    /**
     * 造价文件类型中文文案（字典 SW_COST_FILE_TYPE），空值显示「—」。
     * @param {String} type 类型编码
     * @returns {String}
     */
    costTypeText(type) {
      const map = {
        BUDGET: '概算',
        SETTLEMENT: '结算',
        ESTIMATE: '估算'
      };
      return map[type] || '—';
    }
  }
};
</script>

<style scoped>
.text-danger {
  color: #f56c6c;
  margin-left: 4px;
}
</style>
