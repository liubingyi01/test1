/**
 * 作业对比明细页 —— 字段与控件配置（设计 05 §6.2 场景 1/2 / §6.3 数据源绑定）
 *
 * 下拉数据源（均走 /compare/detail/index.do）：
 *   thresholdFlag -> selectUpdate.thresholdFlag（字典 SW_DIFF_FLAG）
 *   hitDimension  -> selectUpdate.hitDimension（字典 SW_DIFF_DIMENSION，多选）
 *
 * 字段可见性严格按设计 §6.2「明确不进入前端的字段」表：
 *   id（行内编辑隐藏标识）/ project_id / job_match_id / threshold_value /
 *   version（保存时隐藏回传）/ 审计字段 —— 均不出现在 tableCols 中。
 *   reason_editor_id / reason_editor / reason_edit_time 以 tooltip 展示最后修改人，不独立成列。
 */

// 对比明细搜索区（设计 §6.2 场景 1「搜索项」：明细作业名称 / 定额编码 / 差异标记 / 命中维度）
export const compareSearchCols = [
  { label: '明细作业名称', prop: 'jobName', type: 'text' },
  { label: '定额编码', prop: 'quotaCode', type: 'text' },
  { label: '差异标记', prop: 'thresholdFlag', type: 'select' },
  { label: '命中维度', prop: 'hitDimension', type: 'select', multiple: true }
];

// 对比明细列表列（设计 §6.2 场景 1「列表列」，17 列）
export const compareTableCols = [
  { label: '明细作业名称', prop: 'jobName', type: 'text' },
  { label: '设备单位', prop: 'deviceUnit', type: 'text' },
  { label: '定额编码', prop: 'quotaCode', type: 'text' },
  { label: '作业人工', prop: 'jobLabor', type: 'text' },
  { label: '作业材料', prop: 'jobMaterial', type: 'text' },
  { label: '作业机械', prop: 'jobMachine', type: 'text' },
  { label: '作业合计', prop: 'jobTotal', type: 'text' },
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
  { label: '差异原因', prop: 'diffReason', type: 'text' },
  { label: '备注', prop: 'dataIssue', type: 'text' }
];

/**
 * 差异原因行内编辑表单（设计 §6.2 场景 2：多行文本，仅超阈值行可编辑）
 *
 * 控件为框架 BwForm 的 textarea 类型（设计 §6.2「框架控件 BwForm」），
 * 故配置键沿用 BwForm 的约定：`max` 对应 maxlength、`rows` 对应行数。
 * 校验（≤500 字、不得纯空白）在前端先做一遍，后端仍会按设计 §5.2.6
 * 的五步校验复检——前端校验只是减少无效请求，不替代服务端校验。
 */
export const compareReasonFormCols = [
  { label: '差异原因', prop: 'diffReason', type: 'textarea', max: 500, rows: 2,
    width: 100, placeholder: '请填写差异原因（≤500 字，允许清空）' }
];

// 差异标记字典文案（与 docs/sql/02-dict.sql 的 code_value / code_desc 逐字一致）
export const DIFF_FLAG_TEXT = {
  NORMAL: '正常',
  OVER_THRESHOLD: '超阈值',
  INSUFFICIENT: '数据不足'
};

// 差异维度字典文案（与 docs/sql/02-dict.sql 的 code_value / code_desc 逐字一致）
export const DIFF_DIMENSION_TEXT = {
  LABOR: '人工',
  MATERIAL: '材料',
  MACHINE: '机械',
  TOTAL: '合计'
};
