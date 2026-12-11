/**
 * 造价信息提取结果页 —— 字段与控件配置（设计 02 §6.2 场景 1 / §6.3 数据源绑定）
 *
 * 下拉数据源：
 *   sourceTable -> selectUpdate.sourceTable（字典 SW_QUOTA_SOURCE，走 /extract/quota/index.do）
 *
 * 字段可见性严格按设计 §6.2 的「明确不进入前端的字段」表：
 *   id / project_id / source_file_id / repair_unit_price / material_fee / total_fee /
 *   keyword / row_no（定额条目）/ 审计字段 —— 均不出现在 tableCols 中。
 */

// 定额条目搜索区（设计 §6.2 场景 1「搜索项」：来源表 / 编制依据 / 项目名称）
export const quotaSearchCols = [
  { label: '来源表', prop: 'sourceTable', type: 'select' },
  { label: '编制依据', prop: 'quotaCode', type: 'text' },
  { label: '项目名称', prop: 'itemName', type: 'text' }
];

// 定额条目列表列（设计 §6.2 场景 1「列表列」，共 9 列）
export const quotaTableCols = [
  { label: '来源表', prop: 'sourceTable', type: 'text' },
  { label: '编制依据', prop: 'quotaCode', type: 'text' },
  { label: '项目名称', prop: 'itemName', type: 'text' },
  { label: '单位', prop: 'unit', type: 'text' },
  { label: '数量', prop: 'quantity', type: 'text' },
  { label: '合价-费用金额', prop: 'repairFee', type: 'text' },
  { label: '人工', prop: 'laborFee', type: 'text' },
  { label: '机械', prop: 'machineFee', type: 'text' },
  { label: '备注', prop: 'dataIssue', type: 'text' }
];

// 工作量条目搜索区（设计 §6.2 场景 1「搜索项」：仅工作事项；
// 该场景无下拉字段，故无 select 型字段 —— 对应设计 §6.3 第 2 行「—」）
export const proposalSearchCols = [
  { label: '工作事项', prop: 'workItem', type: 'text' }
];

// 工作量条目列表列（设计 §6.2 场景 1「列表列」，共 5 列）
export const proposalTableCols = [
  { label: '工作事项', prop: 'workItem', type: 'text' },
  { label: '工作量数值', prop: 'workQty', type: 'text' },
  { label: '单位', prop: 'workUnit', type: 'text' },
  { label: '来源位置', prop: 'sourceText', type: 'text' },
  { label: '备注', prop: 'dataIssue', type: 'text' }
];

// 未取到定额编码清单弹窗列（设计 §6.2 场景 2，共 4 列）
export const unmatchedCodeCols = [
  { label: '行号', prop: 'rowNo', type: 'text' },
  { label: '来源表', prop: 'sourceTable', type: 'text' },
  { label: '项目名称', prop: 'itemName', type: 'text' },
  { label: '原因', prop: 'reason', type: 'text' }
];

// 来源表字典文案（与 docs/sql/02-dict.sql 的 code_value / code_desc 逐字一致）
export const SOURCE_TABLE_TEXT = {
  TABLE_3A: '设备检修单位工程估算表（表三甲）',
  TABLE_3B: '建筑修缮单位工程估算表（表三乙）'
};
