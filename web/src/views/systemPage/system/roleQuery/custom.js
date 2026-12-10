// 搜索栏配置项
export const searchList = [
  { label: '角色名称', prop: 'roleName', type: 'search' },
  { label: '来源', prop: 'org', type: 'select', clearable: false,},
]

// 表格配置项
export const tableList = [
  { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150 },
  { label: '角色名称', prop: 'roleName', type: 'text' },
  { label: '角色编号', prop: 'roleCode', type: 'text' },
  { label: '状态', prop: 'statusName', type: 'text' },
  { label: '来源', prop: 'orgName', type: 'text' },
  { label: '角色功能',prop: 'menuDes',type: 'text', width: 450 },
]

// 表单配置项
export const formList = [
  {
    label: '角色名称',
    prop: 'roleName',
    type: 'text',
    required: true,
    width: 45,
  },
  {
    label: '角色编号',
    prop: 'roleCode',
    type: 'text',
    required: true,
    width: 45,
  },
  {
    label: '角色状态',
    prop: 'status',
    type: 'radio',
    required: true,
    width: 45,
  },
  {
    label: '来源',
    prop: 'org',
    type: 'select',
    required: true,
    width: 45,
  },
  {
    label: '备注',
    prop: 'description',
    type: 'text',
    width: 45,
  }
]