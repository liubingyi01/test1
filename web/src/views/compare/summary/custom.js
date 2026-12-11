/**
 * 成本对比汇总页 —— 字段与控件配置（设计 05 §6.2 场景 3 / §6.3 数据源绑定）
 *
 * 下拉数据源（走 /compare/summary/index.do）：
 *   summaryType -> selectUpdate.summaryType（字典 SW_COST_SUMMARY_TYPE，必填）
 *
 * 字段可见性严格按设计 §6.2「明确不进入前端的字段」表：
 *   id / project_id / object_key（前端用 objectName）/ 审计字段 —— 不出现在 tableCols 中。
 *   item_count 不单独成列（在汇总页脚注展示）。
 */

// 成本汇总搜索区（设计 §6.2 场景 3「搜索项」：汇总维度 / 工程名称）
// 汇总维度为必填（需求 UC-003 表单字段标注「必填」）
export const summarySearchCols = [
  { label: '汇总维度', prop: 'summaryType', type: 'select', required: true },
  { label: '工程名称', prop: 'projectName', type: 'text' }
];

// 成本汇总列表列（设计 §6.2 场景 3「列表列」，7 列）
export const summaryTableCols = [
  { label: '汇总维度', prop: 'summaryType', type: 'text' },
  { label: '对象名称', prop: 'objectName', type: 'text' },
  { label: '工程侧合计', prop: 'engineerTotal', type: 'text' },
  { label: '标准侧合计', prop: 'standardTotal', type: 'text' },
  { label: '差额', prop: 'costDiff', type: 'text' },
  { label: '差额占比', prop: 'diffPct', type: 'text' },
  { label: '备注', prop: 'dataIssue', type: 'text' }
];

// 汇总维度字典文案（与 docs/sql/02-dict.sql 的 code_value / code_desc 逐字一致）
export const SUMMARY_TYPE_TEXT = {
  JOB: '作业成本',
  PROJECT: '项目成本',
  DEVICE: '设备成本',
  ASSET: '资产成本'
};
