<template>
  <!-- 装置性材料明细页（设计 04 §6.1 场景 1「详情页（工程维度）」，工程 ID 由路由带入） -->
  <div class="material-list">
    <!-- 匹配汇总区块（设计 §5.2.5；页面内区块，非独立页面） -->
    <div class="summary-box">
      <span class="summary-item">材料明细：{{ summary.totalRows || 0 }}</span>
      <span class="summary-item">已匹配：{{ summary.matchedRows || 0 }}</span>
      <span class="summary-item">未匹配：{{ summary.unmatchedRows || 0 }}</span>
      <span class="summary-item">二级降级匹配：{{ summary.level2Rows || 0 }}</span>
      <span class="summary-item">工程侧合计：{{ dash(summary.engineerTotal) }}</span>
      <span class="summary-item">标准侧合计：{{ dash(summary.stdTotal) }}</span>
      <span class="summary-item">价差合计：{{ dash(summary.priceDiffTotal) }}</span>
    </div>

    <!-- 统计口径说明（需求 UC-001 异常处理：四列均无值被排除的行不落明细） -->
    <el-alert
      title="四列均无值，已排除"
      type="info"
      show-icon
      :closable="false"
      class="mt-2"
    />

    <!-- 操作按钮区（设计 §6.1 装置性材料明细页按钮 1~3，均无按钮权限） -->
    <div class="btn-box">
      <el-button type="primary" size="small" :loading="running" @click="doRun">重新识别与匹配</el-button>
      <el-button size="small" @click="openUnmatched">查看未匹配清单</el-button>
    </div>

    <!-- 查询区（设计 §6.3：matchStatus / sourceTable 走 selectUpdate 注入） -->
    <bw-search
      :cols="materialSearchCols"
      :model="materialModel"
      :selectUpdate="selectUpdate"
      @search="searchMaterial"
    >
      <template #btns>
        <el-button size="small" @click="resetMaterial">重置</el-button>
      </template>
    </bw-search>

    <!-- 明细列表（设计 §5.2.2；空值统一显示「—」） -->
    <bw-table
      ref="materialTable"
      :cols="materialTableCols"
      url="/material/item/load.do"
      :where="materialWhere"
      :pageSize="20"
    >
      <template #sourceTable="val">
        <span>{{ sourceTableText(val.data.sourceTable) }}</span>
      </template>
      <template #quantity="val">
        <span>{{ dash(val.data.quantity) }}</span>
      </template>
      <template #unitPrice="val">
        <span>{{ dash(val.data.unitPrice) }}</span>
      </template>
      <template #totalPrice="val">
        <span>{{ dash(val.data.totalPrice) }}</span>
      </template>
      <!-- 候选数 >1 时在匹配到的库名称旁显示徽标（设计 §6.2 candidate_count 说明） -->
      <template #matchedName="val">
        <span>{{ dash(val.data.matchedName) }}</span>
        <el-badge
          v-if="val.data.candidateCount && val.data.candidateCount > 1"
          :value="val.data.candidateCount"
          class="candidate-badge"
        />
        <el-button
          v-if="val.data.candidateCount && val.data.candidateCount > 1"
          type="text"
          size="mini"
          @click="openCandidates(val.data)"
        >查看候选</el-button>
      </template>
      <template #stdPrice="val">
        <span>{{ dash(val.data.stdPrice) }}</span>
      </template>
      <template #stdTotalPrice="val">
        <span>{{ dash(val.data.stdTotalPrice) }}</span>
      </template>
      <template #priceDiff="val">
        <span>{{ dash(val.data.priceDiff) }}</span>
      </template>
      <template #matchStatus="val">
        <span>{{ matchStatusText(val.data.matchStatus) }}</span>
      </template>
      <template #dataIssue="val">
        <span>{{ dash(val.data.dataIssue) }}</span>
      </template>
    </bw-table>

    <!-- 场景 2：材料候选弹窗（设计 §6.1 场景 2、§5.2.6） -->
    <bw-popup :show.sync="candidateShow" :title="'材料候选'" :width="60" :model.sync="candidateModel">
      <bw-table :cols="materialCandidateCols" :data="candidateList" :paging="false">
        <template #stdPrice="val">
          <span>{{ dash(val.data.stdPrice) }}</span>
        </template>
      </bw-table>
      <template #btns>
        <el-button type="primary" size="small" @click="candidateShow = false">关闭</el-button>
      </template>
    </bw-popup>

    <!-- 未匹配材料清单弹窗（设计 §5.2.4 / BR-008 未匹配留痕） -->
    <bw-popup :show.sync="unmatchedShow" :title="'未匹配材料清单'" :width="60" :model.sync="unmatchedModel">
      <bw-table :cols="materialUnmatchedCols" :data="unmatchedList" :paging="false">
        <template #quantity="val">
          <span>{{ dash(val.data.quantity) }}</span>
        </template>
        <template #dataIssue="val">
          <span>{{ dash(val.data.dataIssue) }}</span>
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
  materialSearchCols,
  materialTableCols,
  materialCandidateCols,
  materialUnmatchedCols,
  SOURCE_TABLE_TEXT,
  MATCH_STATUS_TEXT
} from './custom';
import {
  runMaterial,
  initSwMaterialItemIndex,
  loadMaterialUnmatched,
  loadMaterialSummary,
  loadMaterialCandidates
} from '@/api/material';

export default {
  name: 'MaterialList',
  data() {
    return {
      // 路由参数携带的工程 ID（设计 §6.4 routePath `/material/list/:projectId`）
      projectId: '',

      // 查询区
      materialSearchCols,
      materialTableCols,
      materialModel: {},
      materialWhere: {},

      // 下拉选项容器（字典走 selectUpdate，键名与字段 prop 一致）
      selectUpdate: {},

      // 汇总
      summary: {},
      running: false,

      // 候选弹窗
      candidateShow: false,
      candidateModel: {},
      materialCandidateCols,
      candidateList: [],

      // 未匹配清单弹窗
      unmatchedShow: false,
      unmatchedModel: {},
      materialUnmatchedCols,
      unmatchedList: [],

      // 字典文案
      sourceTableTextMap: SOURCE_TABLE_TEXT,
      matchStatusTextMap: MATCH_STATUS_TEXT
    };
  },
  mounted() {
    this.projectId = this.$route.params.projectId || '';
    this.initOptions();
    this.loadSummary();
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
        const res = await initSwMaterialItemIndex({});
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
     * 加载匹配汇总（设计 §5.2.5）。
     * @returns {Promise<void>}
     */
    async loadSummary() {
      if (!this.projectId) {
        return;
      }
      try {
        const res = await loadMaterialSummary({ projectId: this.projectId });
        this.summary = (res && res.data) || {};
      } catch (e) {
        this.summary = {};
      }
    },

    /**
     * 重新识别与匹配：调 /material/run.do 重跑本工程，完成后刷新汇总与列表
     * （设计 §6.1 按钮 1「重新识别与匹配」）。
     * @returns {Promise<void>}
     */
    async doRun() {
      if (!this.projectId) {
        this.$message.error('缺少工程ID');
        return;
      }
      this.running = true;
      try {
        const res = await runMaterial({ projectId: this.projectId, mode: 'ALL' });
        const data = (res && res.data) || {};
        if (data.status === 'FAILED') {
          // 失败原因是需求规定的文案，直接展示（设计 §5.2.1 失败文案）
          this.$message.error(data.failReason || '材料匹配失败');
        } else {
          this.$message.success('识别与匹配完成');
        }
        await this.loadSummary();
        this.refreshTable();
      } catch (e) {
        this.$message.error('材料匹配失败');
      } finally {
        this.running = false;
      }
    },

    /**
     * 打开未匹配材料清单弹窗（设计 §6.1 按钮 2 的相邻入口 / §5.2.4）。
     * @returns {Promise<void>}
     */
    async openUnmatched() {
      if (!this.projectId) {
        this.$message.error('缺少工程ID');
        return;
      }
      try {
        const res = await loadMaterialUnmatched({ projectId: this.projectId });
        this.unmatchedList = (res && res.data) || [];
        this.unmatchedModel = {};
        this.unmatchedShow = true;
      } catch (e) {
        this.$message.error('清单加载失败');
      }
    },

    /**
     * 打开材料候选弹窗（设计 §6.1 按钮 2「查看候选」/ §5.2.6）。
     * @param {Object} row 当前材料明细行
     * @returns {Promise<void>}
     */
    async openCandidates(row) {
      if (!row || !row.id) {
        return;
      }
      try {
        const res = await loadMaterialCandidates({ itemId: row.id });
        this.candidateList = (res && res.data) || [];
        this.candidateModel = {};
        this.candidateShow = true;
      } catch (e) {
        this.$message.error('候选加载失败');
      }
    },

    /**
     * 查询事件：写入 projectId 与筛选条件并刷新列表（设计 §6.1 按钮 3）。
     * @param {Object} val 搜索表单值
     */
    searchMaterial(val) {
      this.materialWhere = this.withProject(val);
      this.$refs.materialTable && this.$refs.materialTable.init();
    },

    /**
     * 重置事件：清空筛选并刷新列表（设计 §6.1 按钮 3）。
     */
    resetMaterial() {
      this.materialModel = {};
      this.materialWhere = this.withProject({});
      this.$refs.materialTable && this.$refs.materialTable.init();
    },

    /**
     * 把 route 参数 projectId 合并进查询条件。
     * @param {Object} where 用户筛选条件
     * @returns {Object} 含 projectId 的查询条件
     */
    withProject(where) {
      const merged = Object.assign({}, where || {});
      merged.projectId = this.projectId;
      return merged;
    },

    /**
     * 刷新表格（识别与匹配完成后调用）。
     */
    refreshTable() {
      this.materialWhere = this.withProject(this.materialModel);
      this.$nextTick(() => {
        this.$refs.materialTable && this.$refs.materialTable.init(true);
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
     * 匹配状态编码转中文（字典 SW_MATERIAL_MATCH_STATUS）；未知编码原样返回。
     * @param {String} code 字典值
     * @returns {String}
     */
    matchStatusText(code) {
      if (!code) {
        return '—';
      }
      return this.matchStatusTextMap[code] || code;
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
.btn-box {
  padding: 8px 0;
}
.candidate-badge {
  margin-left: 6px;
}
.mt-2 {
  margin-top: 8px;
}
</style>
