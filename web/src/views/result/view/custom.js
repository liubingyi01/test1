/**
 * 对比成果页 —— 字段与控件配置（设计 06 §6.2 场景 1/2/4 / §6.3 数据源绑定契约）
 *
 * 下拉数据源（均走 /result/index.do，字典编码只出现在后端，前端配置里不出现 SW_* 码）：
 *   thresholdFlag -> selectUpdate.thresholdFlag（字典 SW_DIFF_FLAG）
 *   hitDimension  -> selectUpdate.hitDimension（字典 SW_DIFF_DIMENSION，多选）
 *   costFileType  -> selectUpdate.costFileType（字典 SW_COST_FILE_TYPE）
 *   matchStatus   -> selectUpdate.matchStatus（字典 SW_MATERIAL_MATCH_STATUS）
 *   processStatus -> selectUpdate.processStatus（字典 SW_PROJECT_STATUS，勾选列另有兜底映射）
 *
 * 字段可见性严格按设计 §6.2「明确不进入前端的字段」表：
 *   id / project_id / job_match_id / threshold_value / version / reason_editor_* /
 *   data_issue / 审计字段 —— 均不出现在列配置中（差异原因在本页只读，编辑入口归 05 模块）。
 */

// 作业对比汇总表页签搜索区（设计 §6.2 场景 1「搜索项」：差异标记 / 命中维度 / 造价文件类型）
export const compareSearchCols = [
  { label: '差异标记', prop: 'thresholdFlag', type: 'select' },
  { label: '命中维度', prop: 'hitDimension', type: 'select', multiple: true },
  { label: '造价文件类型', prop: 'costFileType', type: 'select' }
];

// 装置性材料明细页签搜索区（设计 §6.2 场景 1「搜索项」：匹配状态 / 材料名称）
export const materialSearchCols = [
  { label: '匹配状态', prop: 'matchStatus', type: 'select' },
  { label: '材料名称', prop: 'materialName', type: 'text' }
];

// 作业对比汇总表列（设计 §5.2.3 Sheet 表头去掉「工程名称」后的页面列序，18 列，BR-007）
export const compareCols = [
  { label: '明细作业名称', prop: 'jobName', type: 'text' },
  { label: '设备单位', prop: 'deviceUnit', type: 'text' },
  { label: '作业人工', prop: 'jobLabor', type: 'text' },
  { label: '作业材料', prop: 'jobMaterial', type: 'text' },
  { label: '作业机械', prop: 'jobMachine', type: 'text' },
  { label: '作业合计', prop: 'jobTotal', type: 'text' },
  { label: '定额编码', prop: 'quotaCode', type: 'text' },
  { label: '定额人工', prop: 'quotaLabor', type: 'text' },
  { label: '定额材料', prop: 'quotaMaterial', type: 'text' },
  { label: '定额机械', prop: 'quotaMachine', type: 'text' },
  { label: '定额合计', prop: 'quotaTotal', type: 'text' },
  { label: '人工差异(%)', prop: 'diffLabor', type: 'text' },
  { label: '材料差异(%)', prop: 'diffMaterial', type: 'text' },
  { label: '机械差异(%)', prop: 'diffMachine', type: 'text' },
  { label: '合计差异(%)', prop: 'diffTotal', type: 'text' },
  { label: '差异标记', prop: 'thresholdFlag', type: 'text' },
  { label: '命中维度', prop: 'hitDimensions', type: 'text' },
  { label: '差异原因', prop: 'diffReason', type: 'text' }
];

// 装置性材料明细列（设计 §5.2.3 Sheet「装置性材料明细」表头去掉「工程名称」后的页面列序，10 列）
export const materialCols = [
  { label: '材料名称', prop: 'materialName', type: 'text' },
  { label: '匹配到的库名称', prop: 'matchedName', type: 'text' },
  { label: '单位', prop: 'unit', type: 'text' },
  { label: '工程数量', prop: 'quantity', type: 'text' },
  { label: '工程单价', prop: 'unitPrice', type: 'text' },
  { label: '工程合价', prop: 'totalPrice', type: 'text' },
  { label: '标准单价', prop: 'stdPrice', type: 'text' },
  { label: '标准合价', prop: 'stdTotalPrice', type: 'text' },
  { label: '价差', prop: 'priceDiff', type: 'text' },
  { label: '匹配状态', prop: 'matchStatus', type: 'text' }
];

// 导出范围选项（设计 §5.2.3 exportScope 枚举；BwForm radio 渲染取 value + label/text）
export const EXPORT_SCOPE_OPTIONS = [
  { value: 'ALL', label: '全部已完成工程' },
  { value: 'FILTERED', label: '当前筛选结果' },
  { value: 'MANUAL', label: '手工勾选' }
];

// 导出内容选项（设计 §5.2.5 exportContents 枚举，BR-006：未勾项不生成对应 Sheet）
export const EXPORT_CONTENT_OPTIONS = [
  { value: 'COMPARE', label: '作业对比汇总表' },
  { value: 'MATERIAL', label: '装置性材料明细' }
];

// 批量导出弹窗表单（场景 2：导出范围平铺单选、必填，默认 ALL 由页面模型给定）
export const batchExportFormCols = [
  { label: '导出范围', prop: 'exportScope', type: 'radio', width: 100, radio: EXPORT_SCOPE_OPTIONS }
];

// 单工程导出弹窗表单（场景 4：导出内容多选、必填至少一项；
// BwForm 的 checkBox 类型以 label 作为选中值，无法承载 COMPARE/MATERIAL 编码，
// 故用 custom 类型 + 插槽渲染 el-checkbox-group，勾选值仍是字典编码）
export const oneExportFormCols = [
  { label: '导出内容', prop: 'exportContents', type: 'custom', width: 100 }
];

// 批量导出弹窗「手工勾选」搜索区（设计 §5.2.7 入参 projectName 模糊）
export const exportProjectSearchCols = [
  { label: '工程名称', prop: 'projectName', type: 'text' }
];

// 批量导出弹窗工程勾选表格列（设计 §6.2 场景 2：勾选列自绘以支持 selectable=false 置灰，
// 处理状态列渲染中文与「无内容/未完成」提示，故均为 custom）
export const exportProjectCols = [
  { label: '选择', prop: 'picked', type: 'custom', width: 60 },
  { label: '工程名称', prop: 'projectName', type: 'text' },
  { label: '处理状态', prop: 'processStatus', type: 'custom', width: 120 },
  { label: '已匹配作业数', prop: 'matchedJobCount', type: 'text', width: 110 }
];

// 空表文件名标记（设计 §7.2 exportOne 步骤 4：两表均无数据仍出文件，文件名带「_无对比数据」，
// 后端 ExportFileStore.EMPTY_MARK 逐字一致；前端据此把「空表」翻成页面提示文案）
export const EMPTY_MARK = '_无对比数据';

// 差异标记字典文案（与 05 页 compare/detail/custom.js 同名常量逐字一致）
export const DIFF_FLAG_TEXT = {
  NORMAL: '正常',
  OVER_THRESHOLD: '超阈值',
  INSUFFICIENT: '数据不足'
};

// 差异维度字典文案（与 05 页 compare/detail/custom.js 同名常量逐字一致）
export const DIFF_DIMENSION_TEXT = {
  LABOR: '人工',
  MATERIAL: '材料',
  MACHINE: '机械',
  TOTAL: '合计'
};

// 匹配状态字典文案（与 04 页 material/list/custom.js 同名常量逐字一致）
export const MATCH_STATUS_TEXT = {
  MATCHED: '已匹配',
  UNMATCHED: '未匹配'
};

// 工程处理状态字典文案（与 01 页 submission/project/index.vue statusText 取值逐字一致，
// 作为工程勾选列在 selectUpdate.processStatus 之外的兜底映射）
export const PROJECT_STATUS_TEXT = {
  PENDING: '待处理',
  RUNNING: '处理中',
  DONE: '已完成',
  FAILED: '失败'
};

/**
 * 空值统一显示「—」（设计 §6.2 各列备注：未匹配 / 缺失时显示「—」，有值原样返回）。
 * @param {*} value 字段值
 * @returns {String|Number} 展示文本
 */
export const dash = (value) => (value === null || value === undefined || value === '' ? '—' : value);

/**
 * 差异百分比格式化：后端给的是百分数数值本身（12.34 即 12.34%），保留两位小数加 %；
 * 空值显示「—」而不是 0%——差异不可计算时后端留空（BR-004），显示 0% 会被误读为「无差异」。
 * @param {*} value 差异值
 * @returns {String} 展示文本
 */
export const percent = (value) => (value === null || value === undefined || value === '' ? '—' : `${Number(value).toFixed(2)}%`);

/**
 * 通用字典码转中文：兜底映射缺失的编码原样返回（与 05 页同口径），空值显示「—」。
 * @param {Object} map 字典码 -> 中文映射
 * @param {String} code 字典值
 * @returns {String} 展示文本
 */
export const dictText = (map, code) => (!code ? '—' : map[code] || code);

/**
 * 差异标记编码转中文（字典 SW_DIFF_FLAG）。
 * @param {String} code 字典值
 * @returns {String} 展示文本
 */
export const flagText = (code) => dictText(DIFF_FLAG_TEXT, code);

/**
 * 匹配状态编码转中文（字典 SW_MATERIAL_MATCH_STATUS）。
 * @param {String} code 字典值
 * @returns {String} 展示文本
 */
export const matchStatusText = (code) => dictText(MATCH_STATUS_TEXT, code);

/**
 * 工程处理状态编码转中文（字典 SW_PROJECT_STATUS）。
 * @param {String} code 状态编码
 * @returns {String} 展示文本
 */
export const projectStatusText = (code) => dictText(PROJECT_STATUS_TEXT, code);

/**
 * 命中维度编码串转中文（字典 SW_DIFF_DIMENSION，多值以顿号「、」分隔，逐项翻译后再拼回）。
 * @param {String} code 字典值串
 * @returns {String} 展示文本
 */
export const dimensionsText = (code) => (!code ? '—' : code
  .split('、')
  .map((item) => DIFF_DIMENSION_TEXT[item] || item)
  .join('、'));
