<template>
  <!-- 造价信息提取结果页（设计 02 §6.1 场景 1「详情页（Tab 两段）」） -->
  <div class="extract-result">
    <!-- 场景 3：提取概览与警示（页面内区块，非独立页面） -->
    <div class="overview-box">
      <span class="overview-item">定额条目：{{ overview.quotaRowCount || 0 }}</span>
      <span class="overview-item">未取到编码：{{ overview.unmatchedCodeCount || 0 }}</span>
      <span class="overview-item">未取到占比：{{ ratioText }}</span>
      <span class="overview-item">工作量条目：{{ overview.proposalRowCount || 0 }}</span>
      <el-button type="primary" size="small" :loading="running" @click="doRun">重新提取</el-button>
      <el-button size="small" @click="openUnmatched">查看未取到清单</el-button>
    </div>

    <!-- 50% 阈值黄条警示（需求异常处理「定额编码为空的行过多」） -->
    <el-alert
      v-if="overview.showYellowWarning"
      :title="overview.warningText"
      type="warning"
      show-icon
      :closable="false"
      class="mt-2"
    />

    <!-- 未找到技术实施方案段落提示（UC-002 不阻断） -->
    <el-alert
      v-if="overview.proposalRowCount === 0"
      title="未找到技术实施方案描述"
      type="info"
      show-icon
      :closable="false"
      class="mt-2"
    />

    <el-tabs v-model="activeTab" type="border-card" class="mt-2">
      <!-- 段一：定额条目（UC-001） -->
      <el-tab-pane label="定额条目" name="quota">
        <bw-search
          :cols="quotaSearchCols"
          :model="quotaModel"
          :selectUpdate="selectUpdate"
          @search="searchQuota"
        >
          <template #btns>
            <el-button size="small" @click="resetQuota">重置</el-button>
          </template>
        </bw-search>

        <bw-table
          ref="quotaTable"
          :cols="quotaTableCols"
          url="/extract/quota/load.do"
          :where="quotaWhere"
          :pageSize="20"
        >
          <!-- 空值统一显示「—」（设计 §6.2 备注：异常时显示「—」） -->
          <template #quantity="val">
            <span>{{ dash(val.data.quantity) }}</span>
          </template>
          <template #repairFee="val">
            <span>{{ dash(val.data.repairFee) }}</span>
          </template>
          <template #laborFee="val">
            <span>{{ dash(val.data.laborFee) }}</span>
          </template>
          <template #machineFee="val">
            <span>{{ dash(val.data.machineFee) }}</span>
          </template>
          <template #quotaCode="val">
            <span>{{ val.data.quotaCode || '—' }}</span>
          </template>
          <!-- 来源表展示中文（字典 SW_QUOTA_SOURCE），值仍为编码 -->
          <template #sourceTable="val">
            <span>{{ sourceTableText(val.data.sourceTable) }}</span>
          </template>
        </bw-table>
      </el-tab-pane>

      <!-- 段二：工作量条目（UC-002） -->
      <el-tab-pane label="工作量条目" name="proposal">
        <bw-search :cols="proposalSearchCols" :model="proposalModel" @search="searchProposal">
          <template #btns>
            <el-button size="small" @click="resetProposal">重置</el-button>
          </template>
        </bw-search>

        <bw-table
          ref="proposalTable"
          :cols="proposalTableCols"
          url="/extract/proposal/load.do"
          :where="proposalWhere"
          :pageSize="20"
        >
          <template #workQty="val">
            <span>{{ dash(val.data.workQty) }}</span>
          </template>
          <template #workUnit="val">
            <span>{{ dash(val.data.workUnit) }}</span>
          </template>
        </bw-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 场景 2：未取到定额编码清单弹窗 -->
    <bw-popup :show.sync="unmatchedShow" :title="'未取到定额编码清单'" :width="60" :model.sync="unmatchedModel">
      <bw-table :cols="unmatchedCodeCols" :data="unmatchedList" :paging="false">
        <template #sourceTable="val">
          <span>{{ sourceTableText(val.data.sourceTable) }}</span>
        </template>
      </bw-table>
      <template #btns>
        <el-button type="primary" size="small" @click="unmatchedShow = false">关闭</el-button>
      </template>
    </bw-popup>
  </div>
</template>

<script>
import {
  quotaSearchCols,
  quotaTableCols,
  proposalSearchCols,
  proposalTableCols,
  unmatchedCodeCols,
  SOURCE_TABLE_TEXT
} from './custom';
import {
  runExtract,
  extractOverview,
  initSwQuotaIndex,
  loadUnmatchedCode,
  initSwProposalIndex
} from '@/api/extract';

export default {
  name: 'ExtractResult',
  data() {
    return {
      // 路由参数携带的工程 ID（设计 §6.4 routePath `/extract/result/:projectId`）
      projectId: '',

      // 页签
      activeTab: 'quota',

      // 定额条目段
      quotaSearchCols,
      quotaTableCols,
      quotaModel: {},
      quotaWhere: {},

      // 工作量条目段
      proposalSearchCols,
      proposalTableCols,
      proposalModel: {},
      proposalWhere: {},

      // 下拉选项容器（字典走 selectUpdate，键名与字段 prop 一致）
      selectUpdate: {},

      // 概览与警示
      overview: {},
      running: false,

      // 未取到清单弹窗
      unmatchedShow: false,
      unmatchedModel: {},
      unmatchedCodeCols,
      unmatchedList: [],

      // 来源表字典文案
      sourceTableTextMap: SOURCE_TABLE_TEXT
    };
  },
  computed: {
    /**
     * 未取到占比展示（后端已按两位小数给出百分数）。
     * @returns {String} 形如 「12.34%」，无数据时「0.00%」
     */
    ratioText() {
      const ratio = this.overview.unmatchedRatio;
      if (ratio === null || ratio === undefined) {
        return '0.00%';
      }
      return ratio + '%';
    }
  },
  mounted() {
    this.projectId = this.$route.params.projectId || '';
    this.initOptions();
    this.loadOverview();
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
      // 来源表：字典 SW_QUOTA_SOURCE（设计 §6.3 第 1 行）
      try {
        const res = await initSwQuotaIndex({});
        const dicItems = (res && res.data && res.data.dicItems) || [];
        const update = {};
        dicItems.forEach((item) => {
          update[item.name] = item.values;
        });
        this.selectUpdate = update;
      } catch (e) {
        // 字典失效不阻断列表查询，仅下拉为空
      }

      // 工作量条目场景无下拉字段（设计 §6.3 第 2 行写「—」），仍调用以保持链路一致
      try {
        await initSwProposalIndex({});
      } catch (e) {
        // 该场景本无选项，失败无需提示
      }
    },

    /**
     * 加载提取概览与警示（设计 §5.2.7）。
     * @returns {Promise<void>}
     */
    async loadOverview() {
      if (!this.projectId) {
        return;
      }
      try {
        const res = await extractOverview({ projectId: this.projectId });
        this.overview = (res && res.data) || {};
      } catch (e) {
        this.overview = {};
      }
    },

    /**
     * 重新提取：调 /extract/run.do 重跑本工程提取，完成后刷新概览与两张表
     * （设计 §6.1 按钮 1「重新提取」）。
     * @returns {Promise<void>}
     */
    async doRun() {
      if (!this.projectId) {
        this.$message.error('缺少工程ID');
        return;
      }
      this.running = true;
      try {
        const res = await runExtract({ projectId: this.projectId, mode: 'ALL' });
        const data = (res && res.data) || {};
        if (data.status === 'FAILED') {
          // 失败原因是需求规定的文案，直接展示（设计 §5.2.1 失败文案）
          this.$message.error(data.failReason || '提取失败');
        } else if (data.status === 'PARTIAL') {
          this.$message.warning(data.failReason || '部分信息未能提取');
        } else {
          this.$message.success('提取完成');
        }
        await this.loadOverview();
        this.refreshTables();
      } catch (e) {
        this.$message.error('提取失败');
      } finally {
        this.running = false;
      }
    },

    /**
     * 打开未取到定额编码清单弹窗（设计 §6.1 按钮 2）。
     * @returns {Promise<void>}
     */
    async openUnmatched() {
      if (!this.projectId) {
        this.$message.error('缺少工程ID');
        return;
      }
      try {
        const res = await loadUnmatchedCode({ projectId: this.projectId });
        this.unmatchedList = (res && res.data) || [];
        this.unmatchedModel = {};
        this.unmatchedShow = true;
      } catch (e) {
        this.$message.error('清单加载失败');
      }
    },

    /**
     * 定额条目查询事件：写入 projectId 与筛选条件并刷新列表。
     * @param {Object} val 搜索表单值
     */
    searchQuota(val) {
      this.quotaWhere = this.withProject(val);
      this.$refs.quotaTable && this.$refs.quotaTable.init();
    },

    /**
     * 定额条目重置事件：清空筛选并刷新列表（设计 §6.1 按钮 4）。
     */
    resetQuota() {
      this.quotaModel = {};
      this.quotaWhere = this.withProject({});
      this.$refs.quotaTable && this.$refs.quotaTable.init();
    },

    /**
     * 工作量条目查询事件：写入 projectId 与筛选条件并刷新列表。
     * @param {Object} val 搜索表单值
     */
    searchProposal(val) {
      this.proposalWhere = this.withProject(val);
      this.$refs.proposalTable && this.$refs.proposalTable.init();
    },

    /**
     * 工作量条目重置事件：清空筛选并刷新列表。
     */
    resetProposal() {
      this.proposalModel = {};
      this.proposalWhere = this.withProject({});
      this.$refs.proposalTable && this.$refs.proposalTable.init();
    },

    /**
     * 把 route 参数 projectId 合并进查询条件（两个页签共用）。
     * @param {Object} where 用户筛选条件
     * @returns {Object} 含 projectId 的查询条件
     */
    withProject(where) {
      const merged = Object.assign({}, where || {});
      merged.projectId = this.projectId;
      return merged;
    },

    /**
     * 刷新两个页签的表格（提取完成后调用）。
     */
    refreshTables() {
      this.quotaWhere = this.withProject(this.quotaModel);
      this.proposalWhere = this.withProject(this.proposalModel);
      this.$nextTick(() => {
        this.$refs.quotaTable && this.$refs.quotaTable.init(true);
        this.$refs.proposalTable && this.$refs.proposalTable.init(true);
      });
    },

    /**
     * 来源表编码转中文（字典 SW_QUOTA_SOURCE）；未知编码原样返回。
     * @param {String} code 字典值
     * @returns {String}
     */
    sourceTableText(code) {
      if (!code) {
        return '—';
      }
      return this.sourceTableTextMap[code] || code;
    },

    /**
     * 空值统一显示「—」（设计 §6.2 各列备注：异常 / 缺失时显示「—」）。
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
.overview-box {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  padding: 12px 0;
}
.overview-item {
  font-size: 14px;
  color: #303133;
}
.mt-2 {
  margin-top: 8px;
}
</style>
