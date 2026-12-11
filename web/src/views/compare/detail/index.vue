<template>
  <!-- 作业对比明细页（设计 05 §6.1 场景 1「详情页（工程维度）」，工程 ID 由路由带入） -->
  <div class="compare-detail">
    <!-- 阈值回退提示（需求 UC-002 异常处理：阈值配置异常，已按默认 10% 标记） -->
    <el-alert
      v-if="thresholdTip"
      :title="thresholdTip"
      type="warning"
      show-icon
      :closable="false"
      class="mt-2"
    />

    <!-- 操作按钮区（设计 §6.1 按钮 1~3，均无按钮权限） -->
    <div class="btn-box">
      <el-button type="primary" size="small" :loading="running" @click="doRun">重新对比</el-button>
      <el-button size="small" @click="openOverThreshold">查看超阈值明细</el-button>
    </div>

    <!-- 查询区（设计 §6.3：thresholdFlag / hitDimension 走 selectUpdate 注入） -->
    <bw-search
      :cols="compareSearchCols"
      :model="compareModel"
      :selectUpdate="selectUpdate"
      @search="searchCompare"
    >
      <template #btns>
        <el-button size="small" @click="resetCompare">重置</el-button>
      </template>
    </bw-search>

    <!-- 对比明细列表（设计 §5.2.2；空值统一显示「—」） -->
    <bw-table
      ref="compareTable"
      :cols="compareTableCols"
      url="/compare/detail/load.do"
      :where="compareWhere"
      :pageSize="20"
    >
      <template #jobLabor="val"><span>{{ dash(val.data.jobLabor) }}</span></template>
      <template #jobMaterial="val"><span>{{ dash(val.data.jobMaterial) }}</span></template>
      <template #jobMachine="val"><span>{{ dash(val.data.jobMachine) }}</span></template>
      <template #jobTotal="val"><span>{{ dash(val.data.jobTotal) }}</span></template>
      <template #quotaLabor="val"><span>{{ dash(val.data.quotaLabor) }}</span></template>
      <template #quotaMaterial="val"><span>{{ dash(val.data.quotaMaterial) }}</span></template>
      <template #quotaMachine="val"><span>{{ dash(val.data.quotaMachine) }}</span></template>
      <template #quotaTotal="val"><span>{{ dash(val.data.quotaTotal) }}</span></template>
      <template #diffLabor="val"><span>{{ percent(val.data.diffLabor) }}</span></template>
      <template #diffMaterial="val"><span>{{ percent(val.data.diffMaterial) }}</span></template>
      <template #diffMachine="val"><span>{{ percent(val.data.diffMachine) }}</span></template>
      <template #diffTotal="val"><span>{{ percent(val.data.diffTotal) }}</span></template>
      <template #thresholdFlag="val">
        <span>{{ flagText(val.data.thresholdFlag) }}</span>
      </template>
      <template #hitDimensions="val">
        <span>{{ dimensionsText(val.data.hitDimensions) }}</span>
      </template>
      <!-- 场景 2：差异原因行内展开（设计 §6.1 明确「行内展开，非弹窗」） -->
      <template #diffReason="val">
        <!-- 行内编辑态：设计 §6.2 指定控件为 BwForm 的多行文本（非原生 el-input） -->
        <div v-if="editingId === val.data.id" class="reason-inline">
          <bw-form
            :cols="compareReasonFormCols"
            :model="reasonModel"
            :labelWidth="0"
          >
            <template #btns>
              <el-button type="primary" size="mini" :loading="saving" @click="saveReason(val.data)">保存</el-button>
              <el-button size="mini" @click="cancelReason">取消</el-button>
            </template>
          </bw-form>
        </div>
        <!-- 只读态 -->
        <div v-else class="reason-readonly">
          <span>{{ dash(val.data.diffReason) }}</span>
          <!-- 「原因仅留档」标注（BR-012：标记回落后原因保留且转只读） -->
          <el-tag v-if="val.data.reasonOnlyArchive" size="mini" type="info" class="ml-2">原因仅留档</el-tag>
          <!-- 最后修改人 / 时间以 tooltip 展示（设计 §6.2 明确不独立成列） -->
          <el-tooltip
            v-if="val.data.reasonEditor"
            :content="`最后修改人：${val.data.reasonEditor}　时间：${val.data.reasonEditTime || '—'}`"
            placement="top"
          >
            <i class="el-icon-user ml-2" />
          </el-tooltip>
          <!-- 仅超阈值行可编辑；非超阈值行入口置灰（需求 UC-004 异常处理） -->
          <el-tooltip
            v-if="!val.data.reasonEditable"
            content="仅超阈值行可填写差异原因"
            placement="top"
          >
            <el-button type="text" size="mini" disabled>编辑差异原因</el-button>
          </el-tooltip>
          <el-button
            v-else
            type="text"
            size="mini"
            @click="editReason(val.data)"
          >编辑差异原因</el-button>
        </div>
      </template>
      <template #dataIssue="val"><span>{{ dash(val.data.dataIssue) }}</span></template>
    </bw-table>

    <!-- 超阈值明细弹窗（设计 §5.2.8 / 需求 UC-002「筛选超阈值」） -->
    <bw-popup :show.sync="overShow" :title="'超阈值明细'" :width="70" :model.sync="overModel">
      <el-alert
        v-if="overList.length === 0"
        title="本工程无超阈值差异"
        type="info"
        show-icon
        :closable="false"
      />
      <bw-table v-else :cols="compareTableCols" :data="overList" :paging="false">
        <template #diffLabor="val"><span>{{ percent(val.data.diffLabor) }}</span></template>
        <template #diffMaterial="val"><span>{{ percent(val.data.diffMaterial) }}</span></template>
        <template #diffMachine="val"><span>{{ percent(val.data.diffMachine) }}</span></template>
        <template #diffTotal="val"><span>{{ percent(val.data.diffTotal) }}</span></template>
        <template #thresholdFlag="val"><span>{{ flagText(val.data.thresholdFlag) }}</span></template>
        <template #hitDimensions="val"><span>{{ dimensionsText(val.data.hitDimensions) }}</span></template>
      </bw-table>
      <template #btns>
        <el-button type="primary" size="small" @click="overShow = false">关闭</el-button>
      </template>
    </bw-popup>
  </div>
</template>

<script>
import {
  compareSearchCols,
  compareTableCols,
  compareReasonFormCols,
  DIFF_FLAG_TEXT,
  DIFF_DIMENSION_TEXT
} from './custom';
import {
  runCompare,
  initSwCompareDetailIndex,
  saveCompareReason,
  loadCompareThreshold,
  loadCompareOverThreshold
} from '@/api/compare';
import BwForm from '@/components/system/BwForm/index.vue';

export default {
  name: 'CompareDetail',
  components: { BwForm },
  data() {
    return {
      // 路由参数携带的工程 ID（设计 §6.4 routePath `/compare/detail/:projectId`）
      projectId: '',

      // 查询区
      compareSearchCols,
      compareTableCols,
      compareModel: {},
      compareWhere: {},

      // 下拉选项容器（字典走 selectUpdate，键名与字段 prop 一致）
      selectUpdate: {},

      // 阈值回退提示（需求 UC-002）
      thresholdTip: '',
      running: false,

      // 差异原因行内编辑态（设计 §6.1 场景 2）
      editingId: '',
      // 行内编辑的表单模型（BwForm 以 :model 绑定，字段名与 custom.js 的 prop 一致）
      reasonModel: {},
      saving: false,

      // 超阈值明细弹窗
      overShow: false,
      overModel: {},
      overList: [],

      // 字典文案
      flagTextMap: DIFF_FLAG_TEXT,
      dimensionTextMap: DIFF_DIMENSION_TEXT
    };
  },
  mounted() {
    this.projectId = this.$route.params.projectId || '';
    this.initOptions();
    this.loadThreshold();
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
        const res = await initSwCompareDetailIndex({});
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
     * 读取当前生效阈值；配置非法时展示回退提示（设计 §5.2.7 / 需求 UC-002）。
     * @returns {Promise<void>}
     */
    async loadThreshold() {
      try {
        const res = await loadCompareThreshold();
        const data = (res && res.data) || {};
        this.thresholdTip = data.fallback ? (data.message || '阈值配置异常，已按默认 10% 标记') : '';
      } catch (e) {
        this.thresholdTip = '';
      }
    },

    /**
     * 重新对比：调 /compare/run.do 重跑本工程，完成后刷新列表（设计 §6.1 按钮 1）。
     * @returns {Promise<void>}
     */
    async doRun() {
      if (!this.projectId) {
        this.$message.error('缺少工程ID');
        return;
      }
      this.running = true;
      try {
        const res = await runCompare({ projectId: this.projectId });
        const data = (res && res.data) || {};
        if (data.status === 'EMPTY') {
          // 需求 UC-001 异常处理：无已匹配作业时不生成明细，但不算失败
          this.$message.warning(data.message || '本工程无已匹配作业，无法生成对比');
        } else if (data.status === 'FAILED') {
          this.$message.error(data.message || '对比分析失败');
        } else {
          this.$message.success(`对比完成：明细 ${data.detailCount || 0} 行，超阈值 ${data.overThresholdCount || 0} 行`);
        }
        // 阈值可能在本次使用了回退值，刷新提示条
        if (data.thresholdFallback) {
          this.thresholdTip = '阈值配置异常，已按默认 10% 标记';
        }
        this.refreshTable();
      } catch (e) {
        this.$message.error('对比分析失败');
      } finally {
        this.running = false;
      }
    },

    /**
     * 进入差异原因行内编辑：回显已有内容（设计 §6.1 场景 2 基本流程第 2 步）。
     * @param {Object} row 当前明细行
     */
    editReason(row) {
      if (!row || !row.reasonEditable) {
        return;
      }
      this.editingId = row.id;
      this.reasonModel = { diffReason: row.diffReason || '' };
    },

    /**
     * 取消行内编辑：不保存任何改动，收起输入框并回显原内容（设计 §6.1 按钮「取消」）。
     */
    cancelReason() {
      this.editingId = '';
      this.reasonModel = {};
    },

    /**
     * 保存差异原因：调 /compare/detail/saveReason.do（设计 §6.1 按钮「保存」/ §5.2.6）。
     *
     * 前端先做两项与后端同口径的校验（长度 / 纯空白），减少无效请求；
     * 真正的并发冲突判定交给后端乐观锁，冲突时按错误码提示并刷新出最新内容。
     * @param {Object} row 当前明细行
     * @returns {Promise<void>}
     */
    async saveReason(row) {
      const reason = this.reasonModel.diffReason || '';
      if (reason && reason.length > 500) {
        this.$message.error('差异原因不能超过 500 字');
        return;
      }
      if (reason && !reason.trim()) {
        this.$message.error('差异原因不能只包含空白字符');
        return;
      }
      this.saving = true;
      try {
        await saveCompareReason({
          id: row.id,
          diffReason: reason,
          version: row.version
        });
        this.$message.success('保存成功');
        this.cancelReason();
        this.refreshTable();
      } catch (e) {
        // 错误码区分五种失败情形（设计 §5.2.6），文案由后端给出避免各处不一致
        const msg = (e && e.message) || '保存失败';
        this.$message.error(msg);
        // 版本冲突 / 行不存在时刷新，让用户看到最新内容
        this.refreshTable();
      } finally {
        this.saving = false;
      }
    },

    /**
     * 打开超阈值明细弹窗（设计 §5.2.8）。
     * @returns {Promise<void>}
     */
    async openOverThreshold() {
      if (!this.projectId) {
        this.$message.error('缺少工程ID');
        return;
      }
      try {
        const res = await loadCompareOverThreshold({ projectId: this.projectId });
        this.overList = (res && res.data) || [];
        this.overModel = {};
        this.overShow = true;
      } catch (e) {
        this.$message.error('超阈值明细加载失败');
      }
    },

    /**
     * 查询事件：写入 projectId 与筛选条件并刷新列表（设计 §6.1 按钮「查询」）。
     * @param {Object} val 搜索表单值
     */
    searchCompare(val) {
      this.compareWhere = this.withProject(val);
      this.$refs.compareTable && this.$refs.compareTable.init();
    },

    /**
     * 重置事件：清空筛选并刷新列表（设计 §6.1 按钮「重置」）。
     */
    resetCompare() {
      this.compareModel = {};
      this.compareWhere = this.withProject({});
      this.$refs.compareTable && this.$refs.compareTable.init();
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
     * 刷新表格（重新对比 / 保存原因后调用）。
     */
    refreshTable() {
      this.compareWhere = this.withProject(this.compareModel);
      this.$nextTick(() => {
        this.$refs.compareTable && this.$refs.compareTable.init(true);
      });
    },

    /**
     * 差异标记编码转中文（字典 SW_DIFF_FLAG）；未知编码原样返回。
     * @param {String} code 字典值
     * @returns {String}
     */
    flagText(code) {
      if (!code) {
        return '—';
      }
      return this.flagTextMap[code] || code;
    },

    /**
     * 命中维度编码串转中文（字典 SW_DIFF_DIMENSION，多值以「、」分隔）。
     * @param {String} code 字典值串
     * @returns {String}
     */
    dimensionsText(code) {
      if (!code) {
        return '—';
      }
      return code
        .split('、')
        .map((item) => this.dimensionTextMap[item] || item)
        .join('、');
    },

    /**
     * 差异百分比格式化：保留两位小数并加百分号。
     *
     * 空值保持「—」——差异不可计算时后端留空（BR-004），
     * 前端不得显示 0%，否则会被误读为「无差异」。
     * @param {*} value 差异值
     * @returns {String}
     */
    percent(value) {
      if (value === null || value === undefined || value === '') {
        return '—';
      }
      return `${Number(value).toFixed(2)}%`;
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
.btn-box {
  padding: 8px 0;
}
.reason-inline-btns {
  padding-top: 6px;
}
.reason-readonly {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
}
.ml-2 {
  margin-left: 8px;
}
.mt-2 {
  margin-top: 8px;
}
</style>
