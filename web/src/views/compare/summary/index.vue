<template>
  <!-- 成本对比汇总页（设计 05 §6.1 场景 3「列表页（四类切换 + 独立筛选区）」，同页 Tab 内切换） -->
  <div class="compare-summary">
    <!-- 空态提示（需求 UC-003 异常处理「汇总对象无数据」） -->
    <el-alert
      v-if="emptyTip"
      :title="emptyTip"
      type="info"
      show-icon
      :closable="false"
      class="mt-2"
    />

    <!-- 查询区（设计 §6.3：summaryType 走 selectUpdate 注入；汇总维度为必填） -->
    <bw-search
      :cols="summarySearchCols"
      :model="summaryModel"
      :selectUpdate="selectUpdate"
      @search="searchSummary"
    >
      <template #btns>
        <el-button size="small" @click="resetSummary">重置</el-button>
      </template>
    </bw-search>

    <!-- 汇总列表（设计 §5.2.4；金额空值统一显示「—」） -->
    <bw-table
      ref="summaryTable"
      :cols="summaryTableCols"
      url="/compare/summary/load.do"
      :where="summaryWhere"
      :pageSize="20"
    >
      <template #summaryType="val">
        <span>{{ summaryTypeText(val.data.summaryType) }}</span>
      </template>
      <template #engineerTotal="val">
        <span>{{ dash(val.data.engineerTotal) }}</span>
      </template>
      <template #standardTotal="val">
        <span>{{ dash(val.data.standardTotal) }}</span>
      </template>
      <template #costDiff="val">
        <span>{{ dash(val.data.costDiff) }}</span>
      </template>
      <template #diffPct="val">
        <span>{{ percent(val.data.diffPct) }}</span>
      </template>
      <template #dataIssue="val">
        <span>{{ dash(val.data.dataIssue) }}</span>
      </template>
    </bw-table>

    <!-- 汇总页脚注：参与条目数（设计 §6.2 item_count「在汇总页脚注展示」） -->
    <div class="summary-footer">
      <span>参与条目数合计：{{ totalItemCount }}</span>
    </div>
  </div>
</template>

<script>
import { summarySearchCols, summaryTableCols, SUMMARY_TYPE_TEXT } from './custom';
import { initSwCompareSummaryIndex } from '@/api/compare';

export default {
  name: 'CompareSummary',
  data() {
    return {
      // 查询区
      summarySearchCols,
      summaryTableCols,
      summaryModel: {},
      summaryWhere: {},

      // 下拉选项容器（字典走 selectUpdate，键名与字段 prop 一致）
      selectUpdate: {},

      // 空态提示（需求 UC-003「该维度暂无汇总数据」）
      emptyTip: '',

      // 字典文案
      summaryTypeTextMap: SUMMARY_TYPE_TEXT
    };
  },
  computed: {
    /**
     * 汇总页脚注的参与条目数合计。
     *
     * 设计 §6.2 明确 item_count「不展示（在汇总页脚注展示）」，故不单独成列。
     * BwTable 把当页行数据存在其内部 `data` 上（见 BwTable/index.vue 的
     * `computedData` 计算属性），故此处从该引用读取；组件尚未渲染时返回 0。
     * @returns {Number} 参与条目数合计
     */
    totalItemCount() {
      const table = this.$refs.summaryTable;
      const rows = (table && table.data) || [];
      return rows.reduce((sum, row) => sum + (Number(row.itemCount) || 0), 0);
    }
  },
  mounted() {
    this.initOptions();
  },
  methods: {
    /**
     * 初始化页面下拉数据源（设计 §6.3 数据源绑定契约）。
     *
     * 四处一致性：dicItems[].name 必须等于字段 prop，写入 selectUpdate[prop] 后
     * 由 BwSearch 的 :selectUpdate 绑定生效。
     * @returns {Promise<void>}
     */
    async initOptions() {
      try {
        const res = await initSwCompareSummaryIndex({});
        const dicItems = (res && res.data && res.data.dicItems) || [];
        const update = {};
        dicItems.forEach((item) => {
          update[item.name] = item.values;
        });
        this.selectUpdate = update;
      } catch (e) {
        // 字典失效不阻断列表查询，仅下拉为空
      }
    },

    /**
     * 查询事件：写入筛选条件并刷新列表（设计 §6.1 按钮「查询」）。
     *
     * 汇总维度为必填（需求 UC-003 表单字段），未选时直接提示，不发请求。
     * @param {Object} val 搜索表单值
     */
    searchSummary(val) {
      const where = Object.assign({}, val || {});
      if (!where.summaryType) {
        this.$message.warning('请先选择汇总维度');
        return;
      }
      this.emptyTip = '';
      this.summaryWhere = where;
      this.$refs.summaryTable && this.$refs.summaryTable.init();
    },

    /**
     * 重置事件：清空筛选并刷新列表（设计 §6.1 按钮「重置」）。
     */
    resetSummary() {
      this.summaryModel = {};
      this.summaryWhere = {};
      this.emptyTip = '';
      this.$refs.summaryTable && this.$refs.summaryTable.init();
    },

    /**
     * 汇总维度编码转中文（字典 SW_COST_SUMMARY_TYPE）；未知编码原样返回。
     * @param {String} code 字典值
     * @returns {String}
     */
    summaryTypeText(code) {
      if (!code) {
        return '—';
      }
      return this.summaryTypeTextMap[code] || code;
    },

    /**
     * 差额占比格式化：保留两位小数并加百分号。
     *
     * 空值保持「—」——工程侧为 0 时后端留空（需求 UC-003），
     * 前端不得显示 0%，否则会被误读为「无差异」。
     * @param {*} value 差额占比
     * @returns {String}
     */
    percent(value) {
      if (value === null || value === undefined || value === '') {
        return '—';
      }
      return `${Number(value).toFixed(2)}%`;
    },

    /**
     * 空值统一显示「—」（设计 §6.2 各列备注：缺失时显示「—」）。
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
.summary-footer {
  padding: 8px 0;
  font-size: 13px;
  color: #606266;
}
.mt-2 {
  margin-top: 8px;
}
</style>
