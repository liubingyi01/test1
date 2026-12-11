/**
 * 装置性材料明细页 —— 字段与控件配置（设计 04 §6.2 场景 1/2 / §6.3 数据源绑定）
 *
 * 下拉数据源（均走 /material/item/index.do）：
 *   matchStatus -> selectUpdate.matchStatus（字典 SW_MATERIAL_MATCH_STATUS）
 *   sourceTable -> selectUpdate.sourceTable（字典 SW_QUOTA_SOURCE，复用 02）
 *
 * 字段可见性严格按设计 §6.2「明确不进入前端的字段」表：
 *   id / project_id / source_row_no / price_ref_id / std_unit / price_diff_pct /
 *   match_level / 审计字段 —— 均不出现在 tableCols 中。
 *   candidate_count 不单独成列（>1 时在匹配到的库名称旁显示徽标）。
 */

// 材料明细搜索区（设计 §6.2 场景 1「搜索项」：来源表 / 材料名称 / 匹配到的库名称 / 匹配状态）
export const materialSearchCols = [
  { label: '来源表', prop: 'sourceTable', type: 'select' },
  { label: '项目名称', prop: 'materialName', type: 'text' },
  { label: '匹配到的库名称', prop: 'matchedName', type: 'text' },
  { label: '匹配状态', prop: 'matchStatus', type: 'select' }
];

// 材料明细列表列（设计 §6.2 场景 1「列表列」，共 12 列）
export const materialTableCols = [
  { label: '来源表', prop: 'sourceTable', type: 'text' },
  { label: '编制依据', prop: 'quotaCode', type: 'text' },
  { label: '项目名称', prop: 'materialName', type: 'text' },
  { label: '单位', prop: 'unit', type: 'text' },
  { label: '数量', prop: 'quantity', type: 'text' },
  { label: '单价', prop: 'unitPrice', type: 'text' },
  { label: '合价', prop: 'totalPrice', type: 'text' },
  { label: '匹配到的库名称', prop: 'matchedName', type: 'text' },
  { label: '标准单价', prop: 'stdPrice', type: 'text' },
  { label: '标准合价', prop: 'stdTotalPrice', type: 'text' },
  { label: '价差', prop: 'priceDiff', type: 'text' },
  { label: '匹配状态', prop: 'matchStatus', type: 'text' },
  { label: '备注', prop: 'dataIssue', type: 'text' }
];

// 材料候选弹窗列（设计 §6.2 场景 2，共 4 列）
export const materialCandidateCols = [
  { label: '候选名称', prop: 'matchedName', type: 'text' },
  { label: '规格型号', prop: 'specModel', type: 'text' },
  { label: '单位', prop: 'unit', type: 'text' },
  { label: '标准单价', prop: 'stdPrice', type: 'text' }
];

// 未匹配材料清单弹窗列（设计 §5.2.4 返回体）
export const materialUnmatchedCols = [
  { label: '材料名称', prop: 'materialName', type: 'text' },
  { label: '单位', prop: 'unit', type: 'text' },
  { label: '数量', prop: 'quantity', type: 'text' },
  { label: '原因', prop: 'reason', type: 'text' },
  { label: '备注', prop: 'dataIssue', type: 'text' }
];

// 来源表字典文案（与 docs/sql/02-dict.sql 的 code_value / code_desc 逐字一致）
export const SOURCE_TABLE_TEXT = {
  TABLE_3A: '设备检修单位工程估算表（表三甲）',
  TABLE_3B: '建筑修缮单位工程估算表（表三乙）'
};

// 匹配状态字典文案（与 docs/sql/02-dict.sql 的 code_value / code_desc 逐字一致）
export const MATCH_STATUS_TEXT = {
  MATCHED: '已匹配',
  UNMATCHED: '未匹配'
};
