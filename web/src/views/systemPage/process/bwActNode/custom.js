/* 编辑配置项 */
export const editList = [
  { label: '节点编码', prop: "overrideid", type: "text", width: 45, validate: "", required: false },
  { label: '节点名称', prop: "nodeName", type: "text", width: 45, validate: "", required: false },
  { label: '流程编码', prop: "flowCode", type: "text", width: 45, validate: "", required: false },
  { label: '流程名称', prop: "flowName", type: "text", width: 45, validate: "", required: false },
  { label: '流程节点中变化的量', prop: "variable", type: "text", width: 45, validate: "", required: false },
  { label: '动态表id', prop: "dynamicformidnode", type: "text", width: 45, validate: "", required: false },
  { label: '是否开始节点', prop: "isStartNode", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段1', prop: "attr1", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段2', prop: "attr2", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段3', prop: "attr3", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段4', prop: "attr4", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段5', prop: "attr5", type: "text", width: 45, validate: "", required: false },
]

/*表格配置项*/
export const tableList = [
  { label:'操作', prop:'btns', type:'custom', fixed: 'left',width: 200 },
  { label: "节点编码", prop: "overrideid", type: "text", align: "left", width: 120 },
  { label: "节点名称", prop: "nodeName", type: "text", align: "left", width: 120 },
  { label: "流程编码", prop: "flowCode", type: "text", align: "left", width: 120 },
  { label: "流程名称", prop: "flowName", type: "text", align: "left", width: 120 },
  { label: "部署版本", prop: "version", type: "text", align: "left", width: 120 },
  { label: "流程节点中变化的量", prop: "variable", type: "text", align: "left", width: 120 },
  { label: "动态表id", prop: "dynamicformidnode", type: "text", align: "left", width: 120 },
  { label: "是否开始节点", prop: "isStartNode", type: "text", align: "left", width: 120 }
]

/*
  顶部搜索栏配置项
 type 为替换类型 
// 输入框 search
// 下拉选择 select
// 时间选择 date
*/
export const searchList = [
  { label: "节点编码", prop: "overrideid", type: "search" },
  { label: "部署版本", prop: "version", type: "search" },
  { label: "节点名称", prop: "nodeName", type: "search" },
  { label: "流程编码", prop: "flowCode", type: "search" },
  { label: "流程名称", prop: "flowName", type: "search" },
  { label: "动态表id", prop: "dynamicformidnode", type: "search" },
  { label: "是否开始节点", prop: "isStartNode", type: "search" }
]

/*
  新增配置项
*/
export const addList = [
  { label: '节点编码', prop: "overrideid", type: "text", width: 45, validate: "", required: false },
  { label: '节点名称', prop: "nodeName", type: "text", width: 45, validate: "", required: false },
  { label: '流程编码', prop: "flowCode", type: "text", width: 45, validate: "", required: false },
  { label: '流程名称', prop: "flowName", type: "text", width: 45, validate: "", required: false },
  { label: '流程节点中变化的量', prop: "variable", type: "text", width: 45, validate: "", required: false },
  { label: '动态表id', prop: "dynamicformidnode", type: "text", width: 45, validate: "", required: false },
  { label: '是否开始节点', prop: "isStartNode", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段1', prop: "attr1", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段2', prop: "attr2", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段3', prop: "attr3", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段4', prop: "attr4", type: "text", width: 45, validate: "", required: false },
  { label: '扩展字段5', prop: "attr5", type: "text", width: 45, validate: "", required: false },
]