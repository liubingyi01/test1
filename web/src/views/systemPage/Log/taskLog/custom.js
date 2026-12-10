export const searclist = [
  { label: '操作员编号', prop: 'operatorId', type: 'search' },
  { label: '操作时间', prop: 'date', type: 'daterange',values: ['operatorTimeBegin','operatorTimeEnd'] },
]

export const tableList = [
  { label: '模块名', prop: 'moduleName', type: 'text' },
  { label: '操作员编号', prop: 'operatorId', type: 'text' },
  { label: '操作员姓名', prop: 'operatorName', type: 'text' },
  { label: '操作员IP', prop: 'reqIp', type: 'text' },
  { label: '操作时间', prop: 'operatorTime', type: 'text' },
  { label: '请求地址', prop: 'reqUrl', type: 'text' },
  { label: '请求参数', prop: 'name', type: 'text' },
  { label: '请求结果', prop: 'reqFlagName', type: 'text' },
  { label: '备注信息', prop: 'name', type: 'text' },
]