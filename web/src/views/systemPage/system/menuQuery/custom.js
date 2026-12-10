export const  searchList = [
    { label: '菜单名称', prop: 'name', type: 'search' },
  ]

  export const  tableList = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150,},
    {
      label: '菜单编码', prop: 'menuCode', type: 'text', width: 160,
    },
    { label: '菜单名称', prop: 'menuName', type: 'text' },
    {
      label: 'URL', prop: 'url', type: 'text', width: 100,
    },
    { label: '排序号', prop: 'menuOrder', type: 'text' },
    { label: '按钮数量', prop: 'btnCount', type: 'text' },
    {
      label: '样式名', prop: 'icon', type: 'text', width: 150,
    },
    { label: '状态', prop: 'statusName', type: 'text' },
    { label: '是否显示', prop: 'displayFlagName', type: 'text' },
    { label: '来源', prop: 'orgName', type: 'text' },
  ]

 

  export const  formlist = [
    {
      label: '父菜单', prop: 'parentName', type: 'text', width: 45, disabled: true,
    },
    {
      label: '菜单名称', prop: 'menuName', type: 'text', required: true, width: 45,
    },
    {
      label: '菜单编号', prop: 'menuCode', type: 'text', required: true, width: 45,
    },
    {
      label: '菜单URL', prop: 'url', type: 'text', required: true, width: 45,
    },
    {
      label: '菜单状态', prop: 'status', type: 'radio', required: true, width: 45,
    },
    {
      label: '是否显示', prop: 'displayFlag', type: 'radio', required: true, width: 45,
    },
    {
      label: '来源', prop: 'org', type: 'select', required: true, width: 45,
    },
    {
      label: '样式名', prop: 'icon', type: 'text', width: 45,
    },
    {
      label: '排序号', prop: 'menuOrder', type: 'text', width: 45,
    },
    {
      label: '资源类型', prop: 'resourceType', type: 'select', width: 45,
    },
  ]

 

  export const  slicebtn = [
    {
      label: '菜单名称', prop: 'menuName', type: 'text', width: 45, disabled: true,
    },
    {
      label: '按钮名称', prop: 'bName', type: 'text', required: true, width: 45,
    },
    {
      label: '按钮编号', prop: 'bCode', type: 'text', required: true, width: 45,
    },
    {
      label: '函数名', prop: 'fName', type: 'text', required: true, width: 45,
    },
    {
      label: '样式名', prop: 'bClass', type: 'text', required: true, width: 45,
    },
    {
      label: '请求地址', prop: 'bUrl', type: 'text', width: 45,
    },
    {
      label: '状态', prop: 'status', type: 'radio', required: true, width: 45,
    },
    {
      label: '类型', prop: 'type', type: 'radio', required: true, width: 45,
    },
  ]
  export const  sliceList = [
    {
      label: '描述', prop: 'fdName', type: 'text', required: 'true',
    },
    {
      label: '权限URL', prop: 'fdUrl', type: 'text', required: 'true',
    },
  ]
 

  export const  ListBtn = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150,},
    { label: '按钮名称', prop: 'bName', type: 'text' },
    { label: '按钮编码', prop: 'bCode', type: 'text' },
    { label: '函数名', prop: 'fName', type: 'text' },
    { label: '样式名', prop: 'bClass', type: 'text' },
    { label: '类型', prop: 'typeName', type: 'text' },
    { label: '状态', prop: 'statusName', type: 'text' },
    { label: '请求地址', prop: 'bUrl', type: 'text' },
  ]

  

  export const  childlist = [
    {
      label: '描述', prop: 'fdName', type: 'text', required: 'true', width: 100
    },
    {
      label: '权限URL', prop: 'fdUrl', type: 'text', required: 'true', width: 100
    },
  ]