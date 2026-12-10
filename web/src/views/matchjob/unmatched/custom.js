/**
 * 未匹配条目清单页 —— 字段与控件配置（设计 03 §6.2 场景 2 / §6.3 数据源绑定）
 *
 * 下拉数据源：
 *   sourceType -> selectUpdate.sourceType（字典 SW_MATCH_SOURCE，走 /matchjob/match/index.do）
 *
 * 本页为纯列表页（无表单、无弹窗表结构），字段可见性严格按设计 §6.2 场景 2：
 * 只展示 来源类型 / 定额编码 / 名称 / 未匹配原因；内部列与审计字段均不展示。
 */

// 未匹配清单搜索区（设计 §6.2 场景 2 搜索项：仅来源类型）
export const unmatchedSearchCols = [
  { label: '来源类型', prop: 'sourceType', type: 'select' }
];

// 未匹配清单列表列（设计 §6.2 场景 2「列表列」，共 4 列）
export const unmatchedTableCols = [
  { label: '来源类型', prop: 'sourceType', type: 'text' },
  { label: '定额编码', prop: 'sourceCode', type: 'text' },
  { label: '名称', prop: 'sourceName', type: 'text' },
  { label: '未匹配原因', prop: 'unmatchReason', type: 'text' }
];

// 来源类型字典文案（与 docs/sql/02-dict.sql 的 code_value / code_desc 逐字一致）
export const SOURCE_TYPE_TEXT = {
  QUOTA: '定额条目',
  PROPOSAL: '技术实施方案'
};
