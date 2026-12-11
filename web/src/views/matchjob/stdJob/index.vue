<template>
  <!-- 标准作业条目查看页（设计 03 §6.1 场景 4「列表页（只读）」） -->
  <div class="matchjob-stdjob">
    <bw-search
      :cols="stdJobSearchCols"
      :model="searchModel"
      @search="doSearch"
    >
      <template #btns>
        <el-button size="small" @click="doReset">重置</el-button>
      </template>
    </bw-search>

    <bw-table
      ref="table"
      :cols="stdJobTableCols"
      url="/matchjob/stdJob/load.do"
      :where="where"
      :pageSize="20"
    >
      <!-- 缺失值统一显示「—」（设计 §6.2 备注：只读列，无值时为「—」） -->
      <template #quotaCode="val">
        <span>{{ val.data.quotaCode || '—' }}</span>
      </template>
      <template #voltageLevel="val">
        <span>{{ val.data.voltageLevel || '—' }}</span>
      </template>
      <template #deviceType="val">
        <span>{{ val.data.deviceType || '—' }}</span>
      </template>
      <template #jobUnit="val">
        <span>{{ val.data.jobUnit || '—' }}</span>
      </template>
      <template #laborQuota="val">
        <span>{{ dash(val.data.laborQuota) }}</span>
      </template>
      <template #materialQuota="val">
        <span>{{ dash(val.data.materialQuota) }}</span>
      </template>
      <template #totalQuota="val">
        <span>{{ dash(val.data.totalQuota) }}</span>
      </template>
    </bw-table>
  </div>
</template>

<script>
import { stdJobSearchCols, stdJobTableCols } from './custom';

export default {
  name: 'MatchJobStdJob',
  data() {
    return {
      stdJobSearchCols,
      stdJobTableCols,
      searchModel: {},
      where: {}
    };
  },
  methods: {
    /**
     * 查询事件：写入筛选条件并刷新列表（设计 §6.1 按钮 6「查询/重置」）。
     * @param {Object} val 搜索表单值
     */
    doSearch(val) {
      this.where = Object.assign({}, val || {});
      this.$refs.table && this.$refs.table.init();
    },

    /**
     * 重置事件：清空筛选并刷新列表（设计 §6.1 按钮 6）。
     */
    doReset() {
      this.searchModel = {};
      this.where = {};
      this.$refs.table && this.$refs.table.init();
    },

    /**
     * 空值统一显示「—」（设计 §6.2 场景 4：四维基准无值时显示「—」）。
     * @param {*} value 字段值
     * @returns {String|Number} 有值时原样返回，否为「—」
     */
    dash(value) {
      if (value === null || value === undefined || value === '') {
        return '—';
      }
      return value;
    }
  }
};
</script>

<style scoped>
.matchjob-stdjob {
  padding: 12px;
}
</style>
