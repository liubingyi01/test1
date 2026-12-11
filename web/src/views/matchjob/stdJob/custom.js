/**
 * 标准作业条目查看页 —— 字段与控件配置（设计 03 §6.2 场景 4 / §6.3 数据源绑定）
 *
 * 本页为**只读核对页**：无下拉字段（全部为单行文本，设计 §6.2 场景 4 明列
 * 「sourceType 数据源类型 = 无」），故无 selectUpdate 绑定。
 *
 * 字段可见性严格按设计 §6.2：只展示条目编码 / 名称 / 关联定额编码 / 电压等级 /
 * 设备类型 / 四维基准；sync_time / source_lib / 审计字段「不展示」。
 */

// 标准作业条目搜索区（设计 §6.2 场景 4 搜索项：全部为单行文本）
export const stdJobSearchCols = [
  { label: '条目编码', prop: 'jobCode', type: 'text' },
  { label: '条目名称', prop: 'jobName', type: 'text' },
  { label: '关联定额编码', prop: 'quotaCode', type: 'text' },
  { label: '电压等级', prop: 'voltageLevel', type: 'text' },
  { label: '设备类型', prop: 'deviceType', type: 'text' }
];

// 标准作业条目列表列（设计 §6.2 场景 4「列表列」，共 9 列）
export const stdJobTableCols = [
  { label: '条目编码', prop: 'jobCode', type: 'text' },
  { label: '条目名称', prop: 'jobName', type: 'text' },
  { label: '关联定额编码', prop: 'quotaCode', type: 'text' },
  { label: '电压等级', prop: 'voltageLevel', type: 'text' },
  { label: '设备类型', prop: 'deviceType', type: 'text' },
  { label: '单位', prop: 'jobUnit', type: 'text' },
  { label: '人工', prop: 'laborQuota', type: 'text' },
  { label: '材料', prop: 'materialQuota', type: 'text' },
  { label: '合计', prop: 'totalQuota', type: 'text' }
];
