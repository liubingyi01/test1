/**
 * 送审资料导入页 —— 字段与控件配置（设计 01 §6.2 场景 1+2）
 *
 * 控件关键词与框架控件的对应关系见设计 §6.2：
 *   附件上传 -> BwUpload，单行文本 -> BwForm/BwSearch，下拉单选 -> BwSearch
 */

// 批量导入弹窗表单：送审资料（附件上传，必填）+ 导入说明（单行文本，≤100）
export const batchFormCols = [
  {
    label: '送审资料',
    prop: 'files',
    type: 'file',
    required: true,
    width: 100,
    tip: '支持 zip/rar/7z/pdf/xls/xlsx/doc/docx/bt1，单文件 ≤200MB，单次总量 ≤2GB'
  },
  {
    label: '导入说明',
    prop: 'remark',
    type: 'text',
    width: 100
  }
];

// 单工程导入弹窗表单：送审资料（必填）+ 工程名称（单行文本，≤200，可空自动推导）
export const singleFormCols = [
  {
    label: '送审资料',
    prop: 'files',
    type: 'file',
    required: true,
    width: 100,
    tip: '请选择一个工程的文件或文件夹；多个工程请使用「批量导入」'
  },
  {
    label: '工程名称',
    prop: 'projectName',
    type: 'text',
    width: 100,
    tip: '留空时自动取文件夹名或文件名'
  }
];

// 导入结果弹窗 —— 工程页签的列（设计 §6.2 场景 2）
export const resultProjectCols = [
  { label: '工程名称', prop: 'projectName', type: 'text' },
  { label: '电压等级', prop: 'voltageLevel', type: 'text' },
  { label: '造价文件类型', prop: 'costFileType', type: 'text' },
  { label: '送审文件数', prop: 'fileCount', type: 'text' },
  { label: '处理状态', prop: 'processStatus', type: 'text' }
];

// 导入结果弹窗 —— 择一排除清单的列（设计 §6.2 is_excluded / exclude_reason）
export const resultExcludedCols = [
  { label: '文件名', prop: 'fileName', type: 'text' },
  { label: '所属工程', prop: 'projectName', type: 'text' },
  { label: '排除原因', prop: 'excludeReason', type: 'text' }
];

// 导入结果弹窗 —— 未识别清单的列（设计 §6.2 未识别清单）
export const resultUnrecognizedCols = [
  { label: '文件名', prop: 'fileName', type: 'text' },
  { label: '原因', prop: 'reason', type: 'text' }
];
