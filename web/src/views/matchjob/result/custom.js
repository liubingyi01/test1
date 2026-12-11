/**
 * 作业匹配结果页 —— 字段与控件配置（设计 03 §6.2 场景 1 / §6.3 数据源绑定）
 *
 * 下拉数据源：
 *   sourceType  -> selectUpdate.sourceType  （字典 SW_MATCH_SOURCE，走 /matchjob/match/index.do）
 *   matchStatus -> selectUpdate.matchStatus （字典 SW_MATCH_STATUS，走 /matchjob/match/index.do）
 *
 * 字段可见性严格按设计 §6.2 的「明确不进入前端的字段」表：
 *   id / project_id / source_id / job_id / candidate_ids / labor_quota 等四维 /
 *   sync_time / source_lib / 审计字段 —— 均不出现在 tableCols 中。
 */

// 定额匹配页签搜索区（设计 §6.2 场景 1「定额匹配页签」搜索项：
// 定额编码 / 项目名称 / 匹配状态 / 来源类型）
export const quotaSearchCols = [
  { label: '定额编码', prop: 'sourceCode', type: 'text' },
  { label: '项目名称', prop: 'sourceName', type: 'text' },
  { label: '匹配状态', prop: 'matchStatus', type: 'select' },
  { label: '来源类型', prop: 'sourceType', type: 'select' }
];

// 定额匹配页签列表列（设计 §6.2 场景 1「定额匹配页签」，共 6 列）
export const quotaTableCols = [
  { label: '定额编码', prop: 'sourceCode', type: 'text' },
  { label: '项目名称', prop: 'sourceName', type: 'text' },
  { label: '数量', prop: 'sourceQty', type: 'text' },
  { label: '匹配状态', prop: 'matchStatus', type: 'text' },
  { label: '标准作业条目', prop: 'jobName', type: 'text' },
  { label: '候选数', prop: 'candidateCount', type: 'text' }
];

// 工作量匹配页签搜索区（设计 §6.2 场景 1「工作量匹配页签」搜索项：
// 工作事项 / 匹配状态）
export const proposalSearchCols = [
  { label: '工作事项', prop: 'sourceName', type: 'text' },
  { label: '匹配状态', prop: 'matchStatus', type: 'select' }
];

// 工作量匹配页签列表列（设计 §6.2 场景 1「工作量匹配页签」，共 6 列）
export const proposalTableCols = [
  { label: '工作事项', prop: 'sourceName', type: 'text' },
  { label: '命中关键字', prop: 'matchedKeyword', type: 'text' },
  { label: '标准作业条目', prop: 'jobName', type: 'text' },
  { label: '工作量数值', prop: 'sourceQty', type: 'text' },
  { label: '单位', prop: 'sourceUnit', type: 'text' },
  { label: '匹配状态', prop: 'matchStatus', type: 'text' }
];

// 候选条目弹窗列（设计 §6.2 场景 3，共 7 列）
export const candidateCols = [
  { label: '条目编码', prop: 'jobCode', type: 'text' },
  { label: '条目名称', prop: 'jobName', type: 'text' },
  { label: '电压等级', prop: 'voltageLevel', type: 'text' },
  { label: '设备类型', prop: 'deviceType', type: 'text' },
  { label: '人工', prop: 'laborQuota', type: 'text' },
  { label: '材料', prop: 'materialQuota', type: 'text' },
  { label: '合计', prop: 'totalQuota', type: 'text' }
];

// 匹配状态字典文案（与 docs/sql/02-dict.sql 的 code_value / code_desc 逐字一致）
export const MATCH_STATUS_TEXT = {
  MATCHED: '已匹配',
  UNMATCHED: '未匹配'
};

// 来源类型字典文案（与 docs/sql/02-dict.sql 的 code_value / code_desc 逐字一致）
export const SOURCE_TYPE_TEXT = {
  QUOTA: '定额条目',
  PROPOSAL: '技术实施方案'
};
