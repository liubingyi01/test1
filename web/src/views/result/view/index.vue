<template>
  <!-- 对比成果页（设计 06 §6.1 场景 1：两页签工程维度报表 + 场景 2/4 弹窗 + 场景 3 进度区块；工程 ID 由路由带入） -->
  <div class="result-view">
    <!-- 工程未完成 / 失败提示（需求 UC-001 异常处理：失败或处理中不展示报表，两个页签均不请求数据） -->
    <el-alert v-if="!canViewReport" :title="viewTip" show-icon :closable="false" class="mb-2" :type="indexInfo.projectStatus === 'FAILED' ? 'error' : 'warning'" />
    <!-- 操作按钮区（设计 §6.1 按钮 1/2，均无按钮权限，可用性由 canExport 决定；批量按钮 loading+disabled 防重，需求 §3.3） -->
    <div class="btn-box">
      <el-button type="primary" size="small" :loading="batchExporting" :disabled="!canExport || batchExporting" @click="openBatch">批量导出</el-button>
      <el-button size="small" :disabled="!canExport" @click="openExportOne">导出本工程</el-button>
      <!-- 按钮 8（设计 §6.1 / 需求 UC-001 异常处理）：仅失败态出现，跳 01 工程列表页发起重新处理；无按钮权限 -->
      <el-button v-if="indexInfo.projectStatus === 'FAILED'" size="small" @click="goReprocess">重新处理</el-button>
    </div>
    <el-tabs v-model="activeTab" type="border-card">
      <!-- 页签一：作业对比汇总表（UC-001，设计 §5.2.1；分页 payload 由 bw-table 原样透传 pageSize / pageOffset + where，前端不改名） -->
      <el-tab-pane label="作业对比汇总表" name="compare">
        <bw-search :cols="compareSearchCols" :model="compareModel" :selectUpdate="selectUpdate" @search="(v) => doSearch('compare', v)">
          <template #btns><el-button size="small" @click="doReset('compare')">重置</el-button></template>
        </bw-search>
        <bw-table ref="compareTable" :cols="compareCols" url="/result/compare/load.do" :where="compareWhere" :pageSize="20">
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
          <template #thresholdFlag="val"><span>{{ flagText(val.data.thresholdFlag) }}</span></template>
          <template #hitDimensions="val"><span>{{ dimensionsText(val.data.hitDimensions) }}</span></template>
          <!-- 差异原因只读展示（§5.2.1，编辑入口归 05 模块 UC-004） -->
          <template #diffReason="val"><span>{{ dash(val.data.diffReason) }}</span></template>
        </bw-table>
      </el-tab-pane>
      <!-- 页签二：装置性材料明细（UC-001，设计 §5.2.2；未匹配行金额为空显示「—」） -->
      <el-tab-pane label="装置性材料明细" name="material">
        <bw-search :cols="materialSearchCols" :model="materialModel" :selectUpdate="selectUpdate" @search="(v) => doSearch('material', v)">
          <template #btns><el-button size="small" @click="doReset('material')">重置</el-button></template>
        </bw-search>
        <bw-table ref="materialTable" :cols="materialCols" url="/result/material/load.do" :where="materialWhere" :pageSize="20">
          <template #matchedName="val"><span>{{ dash(val.data.matchedName) }}</span></template>
          <template #unit="val"><span>{{ dash(val.data.unit) }}</span></template>
          <template #quantity="val"><span>{{ dash(val.data.quantity) }}</span></template>
          <template #unitPrice="val"><span>{{ dash(val.data.unitPrice) }}</span></template>
          <template #totalPrice="val"><span>{{ dash(val.data.totalPrice) }}</span></template>
          <template #stdPrice="val"><span>{{ dash(val.data.stdPrice) }}</span></template>
          <template #stdTotalPrice="val"><span>{{ dash(val.data.stdTotalPrice) }}</span></template>
          <template #priceDiff="val"><span>{{ dash(val.data.priceDiff) }}</span></template>
          <template #matchStatus="val"><span>{{ matchStatusText(val.data.matchStatus) }}</span></template>
        </bw-table>
      </el-tab-pane>
    </el-tabs>
    <!-- 场景 2：批量导出范围确认弹窗（UC-002）；关闭时 watch 会清理异步轮询定时器 -->
    <bw-popup :show.sync="batchShow" title="批量导出" :width="70" :model.sync="batchModel" :showBtn="true" @confirm="confirmBatch">
      <bw-form :cols="batchExportFormCols" :model="batchModel"></bw-form>
      <!-- 场景 3：异步导出进度区块（工程数 > 50 转后台时展示，设计 §6.1「导出提交后自动展示」） -->
      <div v-if="progress.show" class="progress-box">
        <el-progress :percentage="progress.percent" :status="progress.status === 'FAILED' ? 'exception' : (progress.status === 'DONE' ? 'success' : undefined)" />
        <div class="progress-text">已完成 {{ progress.done }}/{{ progress.total }} 个工程<span v-if="progress.message">，{{ progress.message }}</span></div>
      </div>
      <!-- 手工勾选：可翻页 / 按工程名搜索；勾选态保存在 pickedMap，翻页不丢失 -->
      <template v-if="batchModel.exportScope === 'MANUAL'">
        <bw-search :cols="exportProjectSearchCols" :model="projectModel" @search="searchProjects"></bw-search>
        <bw-table ref="projectTable" :cols="exportProjectCols" url="/result/exportableProjects.do" :where="projectWhere" :pageSize="20" :select="false" :tableRowClassName="projectRowClass">
          <template #picked="val">
            <el-tooltip v-if="!isProjectSelectable(val.data)" :content="unselectableTip(val.data)" placement="top">
              <span><el-checkbox :value="false" disabled /></span>
            </el-tooltip>
            <el-checkbox v-else :value="isPicked(val.data)" @change="(checked) => toggleProject(val.data, checked)" />
          </template>
          <template #processStatus="val">
            <span>{{ projectStatusText(val.data.processStatus) }}</span>
            <el-tag v-if="isNoContent(val.data)" size="mini" type="info" class="ml-2">无内容</el-tag>
            <el-tag v-else-if="!isProjectSelectable(val.data)" size="mini" type="info" class="ml-2">未完成</el-tag>
          </template>
        </bw-table>
      </template>
    </bw-popup>
    <!-- 场景 4：单工程导出确认弹窗（UC-003，导出内容默认全选；custom 插槽渲染复选组，因 checkBox 类型会把 label 绑定为值） -->
    <bw-popup :show.sync="oneShow" title="导出本工程" :width="50" :model.sync="oneModel" :showBtn="true" @confirm="confirmExportOne">
      <bw-form :cols="oneExportFormCols" :model="oneModel">
        <template #exportContents>
          <el-checkbox-group v-model="oneModel.exportContents">
            <el-checkbox v-for="opt in EXPORT_CONTENT_OPTIONS" :key="opt.value" :label="opt.value">{{ opt.label }}</el-checkbox>
          </el-checkbox-group>
        </template>
      </bw-form>
    </bw-popup>
  </div>
</template>

<script>
import {
  compareSearchCols, materialSearchCols, compareCols, materialCols, batchExportFormCols,
  oneExportFormCols, exportProjectSearchCols, exportProjectCols, EXPORT_CONTENT_OPTIONS,
  flagText, dimensionsText, matchStatusText, projectStatusText, percent, dash, EMPTY_MARK
} from './custom';
import {
  initSwResultIndex, exportSwResultBatch, exportSwResultOne,
  querySwResultProgress, downloadExportFile
} from '@/api/result';
import { asyncExport } from '@/utils/auth';

export default {
  name: 'ResultView',
  data() {
    return {
      // 路由参数携带的工程 ID（设计 §6.4 routePath `/result/view/:projectId`）
      projectId: this.$route.params.projectId || '',
      // 成果页初始化结果（ResultIndexVO；canViewReport / canExport 的开关源）
      indexInfo: {},
      canViewReport: false,
      canExport: false,
      // 页签与懒加载标记：进入页面只加载当前页签，切换时未加载过才请求（设计 §6.1 场景 1）
      activeTab: 'compare',
      tabLoaded: { compare: false, material: false },
      // 下拉选项容器（字典走 selectUpdate，键名与字段 prop 逐字一致，四处一致性契约）
      selectUpdate: {},
      // 页签一 / 页签二：查询模型与表格 where（配置常量来自 custom.js）
      compareSearchCols,
      compareCols,
      compareModel: {},
      compareWhere: {},
      materialSearchCols,
      materialCols,
      materialModel: {},
      materialWhere: {},
      // 批量导出弹窗（场景 2）
      batchShow: false,
      batchExportFormCols,
      batchModel: { exportScope: 'ALL' },
      batchExporting: false,
      // 手工勾选表格：勾选态跨页保存在 pickedMap（projectId -> 行），翻页 / 搜索不丢失
      exportProjectSearchCols,
      exportProjectCols,
      projectModel: {},
      projectWhere: {},
      projectLoaded: false,
      pickedMap: {},
      // 单工程导出弹窗（场景 4）
      oneShow: false,
      oneExportFormCols,
      oneModel: { exportContents: [] },
      oneExporting: false,
      EXPORT_CONTENT_OPTIONS,
      // 异步导出进度（场景 3）：progressTimer 存定时器 id，弹窗关闭 / 组件销毁必须清理
      progress: { show: false, taskId: '', status: 'RUNNING', percent: 0, done: 0, total: 0, message: '' },
      progressTimer: null,
      polling: false
    };
  },
  computed: {
    /** 工程未完成 / 失败时的页面提示文案（需求 UC-001 异常处理：失败附 failReason）。 @returns {String} 提示文本 */
    viewTip() {
      if (this.indexInfo.projectStatus === 'FAILED') {
        return `工程当前状态：失败，${this.indexInfo.failReason || '暂不可查看对比成果'}`;
      }
      const name = this.indexInfo.projectStatusName || projectStatusText(this.indexInfo.projectStatus);
      return `工程当前状态：${name || '未知'}，完成后可查看对比成果`;
    },
    /** 手工勾选已选工程数（确认前「至少选一个工程」校验用）。 @returns {Number} 勾选数 */
    pickedCount() {
      return Object.keys(this.pickedMap).length;
    }
  },
  watch: {
    // 切换页签时按需加载（canViewReport=false 时 ensureTabLoaded 内部直接拦截）
    activeTab(val) {
      this.ensureTabLoaded(val);
    },
    // 弹窗关闭即停止轮询并清理定时器（导出任务本身由后台继续，可从下载中心获取）
    batchShow(val) {
      if (!val) {
        this.stopPolling();
      }
    },
    // 切到「手工勾选」才首次加载工程表格；再次切回不重复请求
    'batchModel.exportScope'(val) {
      if (val === 'MANUAL' && !this.projectLoaded) {
        this.projectLoaded = true;
        this.$nextTick(() => {
          this.$refs.projectTable && this.$refs.projectTable.init();
        });
      }
    }
  },
  beforeDestroy() {
    this.stopPolling(); // 组件销毁清理轮询定时器，防止离开页面后继续请求
  },
  mounted() { this.initIndex(); },
  methods: {
    // 字典文案与空值 / 百分比格式化复用 custom.js 导出的纯函数（注释在 custom.js），两页签共用
    flagText, dimensionsText, matchStatusText, projectStatusText, percent, dash,

    /** 初始化下拉数据源与工程状态（§5.2.6 / §6.3 契约）：dicItems 是 BwDicItems 数组（{ name, values }），照 05 页 idiom 写入 selectUpdate[item.name]；canViewReport=true 才加载当前页签。 @returns {Promise<void>} */
    async initIndex() {
      try {
        const res = await initSwResultIndex({ projectId: this.projectId });
        const data = (res && res.data) || {};
        this.indexInfo = data;
        this.canViewReport = data.canViewReport !== false;
        this.canExport = data.canExport !== false;
        const update = {};
        (data.dicItems || []).forEach((item) => {
          update[item.name] = item.values;
        });
        this.selectUpdate = update;
        if (this.canViewReport) {
          this.ensureTabLoaded(this.activeTab);
        }
      } catch (e) {
        // 初始化失败：拦截器已弹错；canViewReport 保持 false，页签不发无效请求
      }
    },

    /** 按需加载页签数据：仅工程可查看（canViewReport）且该页签未加载过时发起首查。 @param {String} name 页签名（compare / material） */
    ensureTabLoaded(name) {
      if (!this.canViewReport || this.tabLoaded[name]) {
        return;
      }
      this.tabLoaded[name] = true;
      this.$nextTick(() => {
        this.reloadTab(name, true);
      });
    },

    /** 刷新指定页签表格：按当前查询模型重拼 where（含 projectId）后 init。 @param {String} name 页签名（compare / material） @param {Boolean} resetPage 是否重置页码（首查重置） */
    reloadTab(name, resetPage) {
      this[`${name}Where`] = this.withProject(this[`${name}Model`]);
      const table = this.$refs[`${name}Table`];
      if (table) {
        table.init(resetPage);
      }
    },

    /** 页签查询：合并路由工程 ID 与筛选条件刷新对应表格（§6.1 按钮「查询」；canViewReport=false 不发无效请求）。 @param {String} name 页签名（compare / material） @param {Object} val 搜索表单值 */
    doSearch(name, val) {
      if (!this.canViewReport) {
        return;
      }
      this[`${name}Where`] = this.withProject(val);
      this.tabLoaded[name] = true;
      this.$refs[`${name}Table`] && this.$refs[`${name}Table`].init();
    },

    /** 页签重置：清空筛选并按空条件刷新（设计 §6.1 按钮「重置」）。 @param {String} name 页签名（compare / material） */
    doReset(name) {
      this[`${name}Model`] = {};
      this.doSearch(name, {});
    },

    /** 把路由参数 projectId 合并进查询条件（bw-table 的 where，最终与分页参数一起 POST）。 @param {Object} where 用户筛选条件 @returns {Object} 含 projectId 的查询条件 */
    withProject(where) {
      const merged = Object.assign({}, where || {});
      merged.projectId = this.projectId;
      return merged;
    },

    /** 打开批量导出弹窗：重置范围为 ALL、清空跨页勾选与工程搜索态（设计 §6.1 按钮 1）。 */
    openBatch() {
      this.batchModel = { exportScope: 'ALL' };
      this.pickedMap = {};
      this.projectModel = {};
      this.projectWhere = {};
      this.projectLoaded = false;
      this.batchShow = true;
    },

    /** 提交批量导出：按范围组装入参，MANUAL 缺勾选前端同口径拦截（§5.2.3 校验 3）；防重由 batchExporting + 按钮 loading/disabled 拦截（需求 §3.3）。 @returns {Promise<void>} */
    async confirmBatch() {
      if (this.batchExporting) {
        return;
      }
      const scope = this.batchModel.exportScope || 'ALL';
      if (scope === 'MANUAL' && this.pickedCount === 0) {
        this.$message.error('请至少选择一个工程');
        return;
      }
      if (this.progress.show) {
        this.$message.warning('已有导出任务正在处理，请稍候');
        return;
      }
      const payload = {
        exportScope: scope,
        // ALL / FILTERED 由后端按范围圈定工程，projectIds 仅 MANUAL 生效；
        // 「当前筛选结果」以对比汇总页签当前筛选条件为准（§5.2.3 三个 filter* 字段，BR-009 写入表头）
        projectIds: scope === 'MANUAL' ? Object.keys(this.pickedMap) : [],
        filterThresholdFlag: this.compareModel.thresholdFlag || '',
        filterHitDimension: this.compareModel.hitDimension || '',
        filterCostFileType: this.compareModel.costFileType || ''
      };
      this.batchExporting = true;
      try {
        const res = await exportSwResultBatch(payload);
        const kind = await this.handleExportResult(res, '评审差异分析表.xlsx');
        if (kind === 'sync') {
          this.batchShow = false;
        }
      } catch (e) {
        // 校验失败（code=1 等）已由响应拦截器统一弹错（request.js 第 104~107 行），此处不二次提示
      } finally {
        this.batchExporting = false;
      }
    },

    /** 打开单工程导出弹窗：导出内容默认全选（需求 UC-003 表单「默认全选」）。 */
    openExportOne() {
      this.oneModel = { exportContents: ['COMPARE', 'MATERIAL'] };
      this.oneShow = true;
    },

    /** 提交单工程导出：先校验「至少一项」（同后端校验 2 口径）；筛选条件取两页签当前搜索状态（BR-009 筛选态导出，写入表头）。 @returns {Promise<void>} */
    async confirmExportOne() {
      if (this.oneExporting) {
        return;
      }
      const contents = this.oneModel.exportContents || [];
      if (contents.length === 0) {
        this.$message.error('请至少选择一项导出内容');
        return;
      }
      const payload = {
        projectId: this.projectId,
        exportContents: contents,
        filterThresholdFlag: this.compareModel.thresholdFlag || '',
        filterHitDimension: this.compareModel.hitDimension || '',
        filterMatchStatus: this.materialModel.matchStatus || ''
      };
      this.oneExporting = true;
      try {
        const res = await exportSwResultOne(payload);
        const kind = await this.handleExportResult(res, '对比成果表.xlsx');
        if (kind === 'sync') {
          this.oneShow = false;
        }
      } catch (e) {
        // 同 confirmBatch：拦截器已弹错，页面只中断流程
      } finally {
        this.oneExporting = false;
      }
    },

    /**
     * 识别「异步任务已提交」：request.js 第 79~117 行既有行为的适配，不是后端新契约——responseType:'blob'
     * 时后端返回 JSON（提交回执 ExportProgressVO），拦截器不区分语义，把已解析 JSON 塞进 blob 字段返回
     * （fileName 为 undefined），故「blob 字段存在但不是 Blob 实例」即视为异步任务。
     * @param {Object} res 导出接口的返回值 @returns {Boolean} true 表示异步任务已提交
     */
    isAsyncSubmit(res) {
      return !!(res && res.blob && !(res.blob instanceof Blob));
    },

    /**
     * 处理文件流接口的双语义返回：无 blob / falsy —— 导出异常（HTTP 500），拦截器已 toast，不落盘；
     * 异步回执 —— 启动进度轮询，弹窗保持打开展示进度；正常文件 —— asyncExport 落盘 + 「导出成功」，
     * 文件名带「_无对比数据」标记时额外提示空表（设计 §7.2），下载照常执行。
     * @param {Object} res 导出接口返回值 { blob, fileName } @param {String} fallbackName 兜底文件名
     * @returns {String} 'sync' 已落盘 / 'async' 转轮询 / '' 未处理
     */
    async handleExportResult(res, fallbackName) {
      if (!res || !res.blob) {
        return '';
      }
      if (this.isAsyncSubmit(res)) {
        this.startProgress(res.blob.data || {});
        return 'async';
      }
      asyncExport(res, null, res.fileName || fallbackName);
      if (res.fileName && res.fileName.indexOf(EMPTY_MARK) > -1) {
        this.$message.warning('本工程无对比数据，已导出空表');
      }
      this.$message.success('导出成功');
      return 'sync';
    },

    /** 启动异步导出进度轮询（1 秒一次，设计 §5.2.4：工程数 > 50 转后台）。 @param {Object} task 提交回执 ExportProgressVO（含 taskId / total / message） */
    startProgress(task) {
      this.progress = {
        show: true, taskId: task.taskId || '', status: task.status || 'RUNNING',
        percent: Number(task.percent) || 0, done: Number(task.done) || 0,
        total: Number(task.total) || 0, message: task.message || ''
      };
      this.$message.info(task.message || '导出任务已提交，完成后可在下载中心获取');
      this.progressTimer = setInterval(this.pollProgress, 1000);
    },

    /** 轮询一次导出进度：DONE 停轮询并从附件接口取文件，FAILED 停轮询并显示失败原因；polling 标记防并发轮询。 @returns {Promise<void>} */
    async pollProgress() {
      if (this.polling || !this.progress.taskId) {
        return;
      }
      this.polling = true;
      try {
        const res = await querySwResultProgress({ taskId: this.progress.taskId });
        const data = (res && res.data) || {};
        this.progress.status = data.status || this.progress.status;
        this.progress.percent = Number(data.percent) || this.progress.percent;
        this.progress.done = Number(data.done) || 0;
        this.progress.total = Number(data.total) || this.progress.total;
        if (this.progress.status === 'DONE') {
          this.stopPolling();
          if (data.attId) {
            // 异步任务完成后走框架附件下载（BwUpload 同款 idiom），文件名优先取进度返回值
            const fileRes = await downloadExportFile(data.attId);
            if (fileRes && fileRes.blob) {
              asyncExport(fileRes, null, data.fileName || fileRes.fileName);
            }
          }
          this.$message.success(data.message || '导出成功');
          this.batchShow = false;
        } else if (this.progress.status === 'FAILED') {
          this.stopPolling();
          this.$message.error(data.message || '导出失败，请稍后重试');
        }
      } catch (e) {
        // 轮询链路异常（网络断开 / 服务不可用）：停止轮询避免死循环刷屏，拦截器已弹错
        this.stopPolling();
      } finally {
        this.polling = false;
      }
    },

    /** 停止进度轮询并清理定时器（弹窗关闭、任务终态、组件销毁共用）。 */
    stopPolling() {
      if (this.progressTimer) {
        clearInterval(this.progressTimer);
        this.progressTimer = null;
      }
      this.progress.show = false;
    },

    /** 工程行是否可勾选（后端 selectable = 已完成且已匹配作业数>0；字段缺失时按同口径兜底）。 @param {Object} row 工程行 @returns {Boolean} 是否可勾选 */
    isProjectSelectable(row) {
      if (!row) {
        return false;
      }
      if (row.selectable !== undefined && row.selectable !== null) {
        return !!row.selectable;
      }
      return row.processStatus === 'DONE' && Number(row.matchedJobCount) > 0;
    },

    /** 工程行是否「无内容」（已完成但已匹配作业数为 0，勾选后端也会排除）。 @param {Object} row 工程行 @returns {Boolean} */
    isNoContent(row) {
      return row.processStatus === 'DONE' && !(Number(row.matchedJobCount) > 0);
    },

    /** 不可勾选原因提示文案（未完成 / 无内容两种置灰场景）。 @param {Object} row 工程行 @returns {String} */
    unselectableTip(row) {
      return this.isNoContent(row) ? '已匹配作业数为 0，无可导出内容' : '工程未完成处理，不可导出';
    },

    /** 工程勾选状态（勾选集以 projectId 为键跨页保存）。 @param {Object} row 工程行 @returns {Boolean} 是否已勾选 */
    isPicked(row) {
      return !!this.pickedMap[row.projectId];
    },

    /** 勾选 / 取消勾选工程：勾选集以 projectId 为键 $set/$delete（selectable=false 的行已禁勾，此处再兜一层防御）。 @param {Object} row 工程行 @param {Boolean} checked 目标勾选态 */
    toggleProject(row, checked) {
      if (!this.isProjectSelectable(row)) {
        return;
      }
      if (checked) {
        this.$set(this.pickedMap, row.projectId, row);
      } else {
        this.$delete(this.pickedMap, row.projectId);
      }
    },

    /** 工程名搜索（弹窗内 bw-search 的 search 事件，重置回第一页）。 @param {Object} val 搜索表单值 { projectName } */
    searchProjects(val) {
      this.projectWhere = Object.assign({}, val || {});
      this.$refs.projectTable && this.$refs.projectTable.init();
    },

    /** 工程勾选表格置灰行样式（不可选行整行灰显，与设计 §6.2「未完成的置灰」一致）。 @param {Object} param el-table 行参数 { row } @returns {String} 行 class 名 */
    projectRowClass({ row }) {
      return this.isProjectSelectable(row) ? '' : 'row-disabled';
    },

    /** 失败态「重新处理」：跳 01 工程列表页并带上当前工程 ID（设计 §6.1 按钮 8）；06 全程只读，重新处理的接口与状态流转都归 01，本页只送到入口。 */
    goReprocess() {
      this.$router.push({ path: '/submission/project', query: { projectId: this.projectId } });
    }
  }
};
</script>

<style scoped>
.btn-box { padding: 8px 0; }
.mb-2 { margin-bottom: 8px; }
.ml-2 { margin-left: 8px; }
.progress-box { padding: 8px 0; }
.progress-text { font-size: 13px; color: #606266; line-height: 20px; }
/* bw-table 内部行样式需穿透 scoped（置灰不可勾选的工程行） */
::v-deep .row-disabled { color: #c0c4cc; }
</style>