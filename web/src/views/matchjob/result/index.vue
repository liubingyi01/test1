<template>
  <!-- 作业匹配结果页（设计 03 §6.1 场景 1「详情页（Tab 两段：定额匹配 / 工作量匹配）」） -->
  <div class="matchjob-result">
    <!-- 匹配汇总区块（场景 1 概览，设计 §5.2.6） -->
    <div class="summary-box">
      <span class="summary-item">定额条目：{{ summary.quotaTotal || 0 }}</span>
      <span class="summary-item">已匹配：{{ summary.quotaMatched || 0 }}</span>
      <span class="summary-item">未匹配：{{ summary.quotaUnmatched || 0 }}</span>
      <span class="summary-item">工作量条目：{{ summary.proposalTotal || 0 }}</span>
      <span class="summary-item">多候选：{{ summary.multiCandidateCount || 0 }}</span>
      <el-button type="primary" size="small" :loading="running" @click="doRun">重新匹配</el-button>
      <el-button size="small" @click="goUnmatched">未匹配清单</el-button>
    </div>

    <!-- 多候选提示（设计 §6.2：候选数 >1 时高亮并标注「存在多条候选」） -->
    <el-alert
      v-if="(summary.multiCandidateCount || 0) > 0"
      :title="multiCandidateTip"
      type="warning"
      show-icon
      :closable="false"
      class="mt-2"
    />

    <el-tabs v-model="activeTab" type="border-card" class="mt-2">
      <!-- 段一：定额匹配（UC-001） -->
      <el-tab-pane label="定额匹配" name="quota">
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
          url="/matchjob/match/load.do"
          :where="quotaWhere"
          :pageSize="20"
        >
          <!-- 未匹配显示「—」（设计 §6.2 备注） -->
          <template #jobName="val">
            <span>{{ val.data.jobName || '—' }}</span>
          </template>
          <template #sourceQty="val">
            <span>{{ dash(val.data.sourceQty) }}</span>
          </template>
          <template #sourceCode="val">
            <span>{{ val.data.sourceCode || '—' }}</span>
          </template>
          <!-- 匹配状态展示中文（字典 SW_MATCH_STATUS），值仍为编码 -->
          <template #matchStatus="val">
            <span>{{ statusText(val.data.matchStatus) }}</span>
          </template>
          <!-- 候选数 >1 高亮并提示存在多条候选（设计 §6.2 备注） -->
          <template #candidateCount="val">
            <span :class="{ 'multi-candidate': isMulti(val.data.candidateCount) }">
              {{ val.data.candidateCount || 0 }}
              <el-button
                v-if="isMulti(val.data.candidateCount)"
                type="text"
                size="mini"
                @click="openCandidates(val.data)"
              >查看候选</el-button>
            </span>
          </template>
        </bw-table>
      </el-tab-pane>

      <!-- 段二：工作量匹配（UC-002） -->
      <el-tab-pane label="工作量匹配" name="proposal">
        <bw-search
          :cols="proposalSearchCols"
          :model="proposalModel"
          :selectUpdate="selectUpdate"
          @search="searchProposal"
        >
          <template #btns>
            <el-button size="small" @click="resetProposal">重置</el-button>
          </template>
        </bw-search>

        <bw-table
          ref="proposalTable"
          :cols="proposalTableCols"
          url="/matchjob/match/load.do"
          :where="proposalWhere"
          :pageSize="20"
        >
          <template #jobName="val">
            <span>{{ val.data.jobName || '—' }}</span>
          </template>
          <template #matchedKeyword="val">
            <span>{{ val.data.matchedKeyword || '—' }}</span>
          </template>
          <template #sourceQty="val">
            <span>{{ dash(val.data.sourceQty) }}</span>
          </template>
          <template #sourceUnit="val">
            <span>{{ dash(val.data.sourceUnit) }}</span>
          </template>
          <template #matchStatus="val">
            <span>{{ statusText(val.data.matchStatus) }}</span>
          </template>
        </bw-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 场景 3：候选条目弹窗（弹窗，不占路由，设计 §6.1 场景 3） -->
    <bw-popup
      :show.sync="candidateShow"
      :title="'候选条目'"
      :width="70"
      :model.sync="candidateModel"
    >
      <bw-table :cols="candidateCols" :data="candidateList" :paging="false">
        <template #jobName="val">
          <span :class="{ 'selected-row': val.data.selected }">
            {{ val.data.jobName || '—' }}
            <el-tag v-if="val.data.selected" size="mini" type="success">已选中</el-tag>
          </span>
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
      <template #btns>
        <el-button type="primary" size="small" @click="candidateShow = false">关闭</el-button>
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
  candidateCols,
  MATCH_STATUS_TEXT
} from './custom';
import {
  runMatch,
  loadMatchSummary,
  initSwJobMatchIndex,
  loadCandidates
} from '@/api/matchjob';

export default {
  name: 'MatchJobResult',
  data() {
    return {
      // 路由参数携带的工程 ID（设计 §6.4 routePath `/matchjob/result/:projectId`）
      projectId: '',

      // 页签
      activeTab: 'quota',

      // 定额匹配段
      quotaSearchCols,
      quotaTableCols,
      quotaModel: {},
      quotaWhere: {},

      // 工作量匹配段
      proposalSearchCols,
      proposalTableCols,
      proposalModel: {},
      proposalWhere: {},

      // 下拉选项容器（字典走 selectUpdate，键名与字段 prop 一致）
      selectUpdate: {},

      // 匹配汇总
      summary: {},
      running: false,

      // 候选弹窗
      candidateShow: false,
      candidateModel: {},
      candidateCols,
      candidateList: [],

      // 匹配状态字典文案
      statusTextMap: MATCH_STATUS_TEXT
    };
  },
  computed: {
    /**
     * 多候选提示文案（设计 §6.2「候选数 >1 时高亮并标注」）。
     * @returns {String} 提示文本
     */
    multiCandidateTip() {
      const count = this.summary.multiCandidateCount || 0;
      return '本次有 ' + count + ' 条存在多条候选，请核对候选清单';
    }
  },
  mounted() {
    this.projectId = this.$route.params.projectId || '';
    this.initOptions();
    this.loadSummary();
    // 首次进入按路由工程初始化两段查询条件
    this.quotaWhere = this.withProject({ sourceType: 'QUOTA' }, {});
    this.proposalWhere = this.withProject({ sourceType: 'PROPOSAL' }, {});
  },
  methods: {
    /**
     * 初始化页面下拉数据源（设计 §6.3 数据源绑定契约）。
     *
     * 四处一致性：dicItems[].name 必须等于字段 prop，写入 selectUpdate[prop] 后
     * 由 BwSearch 的 :selectUpdate 绑定生效。两个页签共用同一份 selectUpdate
     * （matchStatus / sourceType）。
     * @returns {Promise<void>}
     */
    async initOptions() {
      try {
        const res = await initSwJobMatchIndex({});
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
     * 加载匹配汇总（设计 §5.2.6）。
     * @returns {Promise<void>}
     */
    async loadSummary() {
      if (!this.projectId) {
        return;
      }
      try {
        const res = await loadMatchSummary({ projectId: this.projectId });
        this.summary = (res && res.data) || {};
      } catch (e) {
        this.summary = {};
      }
    },

    /**
     * 重新匹配：调 /matchjob/run.do 重算本工程两类匹配，完成后刷新汇总与两张表
     * （设计 §6.1 按钮 1「重新匹配」）。
     * @returns {Promise<void>}
     */
    async doRun() {
      if (!this.projectId) {
        this.$message.error('缺少工程ID');
        return;
      }
      this.running = true;
      try {
        const res = await runMatch({ projectId: this.projectId, mode: 'ALL' });
        const data = (res && res.data) || {};
        if (data.status === 'FAILED') {
          // 失败原因是需求规定的文案（设计 §5.2.1 失败文案表），直接展示
          this.$message.error(data.failReason || '匹配失败');
        } else {
          this.$message.success(
            '匹配完成：已匹配 ' + (data.matchedCount || 0) +
            ' 条，未匹配 ' + (data.unmatchedCount || 0) + ' 条'
          );
        }
        await this.loadSummary();
        this.refreshTables();
      } catch (e) {
        this.$message.error('匹配失败');
      } finally {
        this.running = false;
      }
    },

    /**
     * 跳转未匹配清单页（设计 §6.1 场景 2 入口）。
     */
    goUnmatched() {
      this.$router.push({ path: '/matchjob/unmatched', query: { projectId: this.projectId } });
    },

    /**
     * 打开候选条目弹窗（设计 §6.1 按钮 2「查看候选」）。
     * @param {Object} row 列表行（需 id 用于查询候选）
     * @returns {Promise<void>}
     */
    async openCandidates(row) {
      if (!row || !row.id) {
        this.$message.error('缺少匹配结果ID');
        return;
      }
      try {
        const res = await loadCandidates({ matchId: row.id });
        this.candidateList = (res && res.data) || [];
        this.candidateModel = {};
        this.candidateShow = true;
      } catch (e) {
        this.$message.error('候选加载失败');
      }
    },

    /**
     * 定额匹配页签查询事件：写入 projectId、来源类型与筛选条件并刷新列表。
     * @param {Object} val 搜索表单值
     */
    searchQuota(val) {
      this.quotaWhere = this.withProject({ sourceType: 'QUOTA' }, val);
      this.$refs.quotaTable && this.$refs.quotaTable.init();
    },

    /**
     * 定额匹配页签重置事件：清空筛选并刷新列表（设计 §6.1 按钮 3「查询/重置」）。
     */
    resetQuota() {
      this.quotaModel = {};
      this.quotaWhere = this.withProject({ sourceType: 'QUOTA' }, {});
      this.$refs.quotaTable && this.$refs.quotaTable.init();
    },

    /**
     * 工作量匹配页签查询事件：写入 projectId、来源类型与筛选条件并刷新列表。
     * @param {Object} val 搜索表单值
     */
    searchProposal(val) {
      this.proposalWhere = this.withProject({ sourceType: 'PROPOSAL' }, val);
      this.$refs.proposalTable && this.$refs.proposalTable.init();
    },

    /**
     * 工作量匹配页签重置事件：清空筛选并刷新列表。
     */
    resetProposal() {
      this.proposalModel = {};
      this.proposalWhere = this.withProject({ sourceType: 'PROPOSAL' }, {});
      this.$refs.proposalTable && this.$refs.proposalTable.init();
    },

    /**
     * 把路由参数 projectId 与固定筛选条件合并进用户查询条件。
     *
     * 后者覆盖前者：来源类型由页签固定，不允许用户从搜索区改掉，
     * 否则「定额页签出现工作量行」会让两段数据的语义混淆。
     * @param {Object} fixed 页签固定条件
     * @param {Object} where 用户筛选条件
     * @returns {Object} 合并后的查询条件
     */
    withProject(fixed, where) {
      const merged = Object.assign({}, where || {});
      merged.projectId = this.projectId;
      Object.assign(merged, fixed || {});
      return merged;
    },

    /**
     * 刷新两个页签的表格（匹配完成后调用）。
     */
    refreshTables() {
      this.quotaWhere = this.withProject({ sourceType: 'QUOTA' }, this.quotaModel);
      this.proposalWhere = this.withProject({ sourceType: 'PROPOSAL' }, this.proposalModel);
      this.$nextTick(() => {
        this.$refs.quotaTable && this.$refs.quotaTable.init(true);
        this.$refs.proposalTable && this.$refs.proposalTable.init(true);
      });
    },

    /**
     * 判定是否为多候选（设计 §6.2：候选数 >1）。
     * @param {Number} count 候选数
     * @returns {Boolean}
     */
    isMulti(count) {
      return count !== null && count !== undefined && Number(count) > 1;
    },

    /**
     * 匹配状态编码转中文（字典 SW_MATCH_STATUS）；未知编码原样返回。
     * @param {String} code 字典值
     * @returns {String}
     */
    statusText(code) {
      if (!code) {
        return '—';
      }
      return this.statusTextMap[code] || code;
    },

    /**
     * 空值统一显示「—」（设计 §6.2 各列备注：未匹配 / 未取到时显示「—」）。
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
.summary-box {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
  padding: 12px 0;
}
.summary-item {
  font-size: 14px;
  color: #303133;
}
.multi-candidate {
  color: #e6a23c;
  font-weight: bold;
}
.selected-row {
  color: #67c23a;
  font-weight: bold;
}
.mt-2 {
  margin-top: 8px;
}
</style>
