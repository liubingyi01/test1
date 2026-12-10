/**
 * 工程列表页 —— 字段与控件配置（设计 01 §6.2 场景 3 / §6.3 数据源绑定）
 *
 * 下拉数据源：
 *   costFileType  -> selectUpdate.costFileType（字典 SW_COST_FILE_TYPE）
 *   processStatus -> selectUpdate.processStatus（字典 SW_PROJECT_STATUS）
 *   voltageLevel  -> options（动态业务数据，走 voltageOptions.do）
 */

// 搜索区（设计 §6.2 场景 3「搜索项」）
export const searchCols = [
  { label: '工程名称', prop: 'projectName', type: 'text' },
  { label: '电压等级', prop: 'voltageLevel', type: 'select' },
  { label: '造价文件类型', prop: 'costFileType', type: 'select' },
  { label: '处理状态', prop: 'processStatus', type: 'select' },
  { label: '导入批次', prop: 'batchNo', type: 'text' }
];

// 列表列（设计 §6.2 场景 3「列表列」）
export const tableCols = [
  { label: '操作', prop: 'btns', type: 'custom', fixed: 'left', width: 200 },
  { label: '工程名称', prop: 'projectName', type: 'text' },
  { label: '电压等级', prop: 'voltageLevel', type: 'text' },
  { label: '造价文件类型', prop: 'costFileType', type: 'text' },
  { label: '送审文件数', prop: 'fileCount', type: 'text' },
  { label: '处理状态', prop: 'processStatus', type: 'text' },
  { label: '导入批次', prop: 'batchNo', type: 'text' },
  { label: '导入时间', prop: 'createTime', type: 'text' }
];
