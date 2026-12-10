/*表格配置项*/
export const tableList = [
  { label:'操作', prop:'btns', type:'custom', fixed: 'left',width: 200 },
  { label: "资源编码", prop: "resourceCode", type: "text", align: "left", width: 120 },
  { label: "父级资源id", prop: "parentId", type: "text", align: "left", width: 120 },
  { label: "资源类型", prop: "type", type: "text", align: "left", width: 120 },
  { label: "资源名称", prop: "resourceName", type: "text", align: "left", width: 120 },
  { label: "状态", prop: "status", type: "text", align: "left", width: 120 },

  { label: "可用角色类型", prop: "actionNode", type: "text", align: "left", width: 120 },
  { label: "消息跳转地址", prop: "timeoutReminder", type: "text", align: "left", width: 120 },
  { label: "超时提醒时长", prop: "moduleUrl", type: "text", align: "left", width: 120 },

  { label: "创建时间", prop: "createTime", type: "text", align: "left", width: 120 },
  { label: "修改时间", prop: "updateTime", type: "text", align: "left", width: 120 },
  { label: "创建者编号", prop: "creatorId", type: "text", align: "left", width: 120 },


  // { label: "扩展字段1", prop: "attr1", type: "text", align: "left", width: 120 },
  // { label: "扩展字段2", prop: "attr2", type: "text", align: "left", width: 120 },
  // { label: "扩展字段3", prop: "attr3", type: "text", align: "left", width: 120 },
  // { label: "扩展字段4", prop: "attr4", type: "text", align: "left", width: 120 },
  // { label: "扩展字段5", prop: "attr5", type: "text", align: "left", width: 120 },
]

/*
  顶部搜索栏配置项
 type 为替换类型 
// 输入框 search
// 下拉选择 select
// 时间选择 date
*/
export const searchList = [
  { label: "资源编码", prop: "resourceCode", type: "search" },
  { label: "资源类型", prop: "type", type: "search" },
  { label: "资源名称", prop: "resourceName", type: "search" },
  { label: "状态", prop: "status", type: "search" }
]

/*
  编辑配置项
*/
export const editList = [
  { label: '资源类型', prop: "type", type: "select", width: 45, validate: "", required: false },
  { label: '资源编码', prop: "resourceCode", type: "text", width: 45, validate: "", required: false },
  { label: '资源名称', prop: "resourceName", type: "text", width: 45, validate: "", required: false },
  { label: '状态', prop: "status", type: "select", width: 45, validate: "", required: false },
  { label: '可用角色类型', prop: 'actionNode', type: 'select', validate: "", required: true, width: 45 },
  { label: "消息跳转地址", prop: "timeoutReminder", type: "text", validate: "", width: 45 },
  { label: "超时提醒时长", prop: "moduleUrl", type: "text", validate: "", width: 45 },
]

/*
  新增配置项
*/
export const addList = [
  { label: '资源类型', prop: "type", type: "select", width: 45, validate: "", required: true },
  { label: '资源编码', prop: "resourceCode", type: "text", width: 45, validate: "", required: true },
  /* { label: '父级资源id', prop: "parentId", type: "text", width: 40, validate: "", required: false }, */
  { label: '资源名称', prop: "resourceName", type: "text", width: 45, validate: "", required: true },
  { label: '状态', prop: "status", type: "select", width: 45, validate: "", required: true },
  { label: '可用角色类型', prop: 'actionNode', type: 'select', validate: "", required: true, width: 45 },
  { label: "消息跳转地址", prop: "timeoutReminder", type: "text", validate: "", width: 45, required: false },
  { label: "超时提醒时长", prop: "moduleUrl", type: "text", validate: "", width: 45, required: false },
  /*   { label: '创建时间', prop: "createTime", type: "text", width: 40, validate: "", required: false },
    { label: '修改时间', prop: "updateTime", type: "text", width: 40, validate: "", required: false },
    { label: '创建者编号', prop: "creatorId", type: "text", width: 40, validate: "", required: false }, */
  /*  { label: '扩展字段1', prop: "attr1", type: "text", width: 40, validate: "", required: false },
   { label: '扩展字段2', prop: "attr2", type: "text", width: 40, validate: "", required: false },
   { label: '扩展字段3', prop: "attr3", type: "text", width: 40, validate: "", required: false },
   { label: '扩展字段4', prop: "attr4", type: "text", width: 40, validate: "", required: false },
   { label: '扩展字段5', prop: "attr5", type: "text", width: 40, validate: "", required: false }, */
]

export const childlist = [
  {
    label: '编码',
    prop: 'code',
    type: 'text',
    required: 'true',
  },
  {
    label: '描述',
    prop: 'describes',
    type: 'text',
    required: 'true',
  },
  {
    label: '值',
    prop: 'value',
    type: 'text',
    required: 'true',
  },
];

export const poplist = [
  {
    label: '编码',
    prop: 'code',
    type: 'text',
    required: 'true',
  },
  {
    label: '描述',
    prop: 'describes',
    type: 'text',
    required: 'true',
  },
  {
    label: '值',
    prop: 'value',
    type: 'text',
    required: 'true',
  },
];