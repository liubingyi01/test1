/**
 * 设备材料价格库查询页 —— 字段与控件配置（设计 04 §6.2 场景 3）
 *
 * 本页为只读辅助核对页，三个筛选字段取值域不固定，均用单行文本（设计 §6.2 备注）。
 * 故无下拉数据源，不产生 selectUpdate 绑定。
 *
 * 字段可见性按设计 §6.2：material_code / source_lib / sync_time / price_type 与审计字段
 * 均不出现在 tableCols 中。
 */

// 价格库搜索区（设计 §6.2 场景 3「搜索项」：大类 / 小类 / 规格型号 / 材料全称）
export const priceSearchCols = [
  { label: '大类', prop: 'categoryL1', type: 'text' },
  { label: '小类', prop: 'categoryL2', type: 'text' },
  { label: '规格型号', prop: 'specModel', type: 'text' },
  { label: '材料全称', prop: 'materialName', type: 'text' }
];

// 价格库列表列（设计 §6.2 场景 3「列表列」，共 7 列）
export const priceTableCols = [
  { label: '大类', prop: 'categoryL1', type: 'text' },
  { label: '小类', prop: 'categoryL2', type: 'text' },
  { label: '规格型号', prop: 'specModel', type: 'text' },
  { label: '材料全称', prop: 'materialName', type: 'text' },
  { label: '单位', prop: 'unit', type: 'text' },
  { label: '标准单价', prop: 'stdPrice', type: 'text' }
];
