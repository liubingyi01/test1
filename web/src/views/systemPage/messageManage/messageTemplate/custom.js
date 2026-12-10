// 搜索栏配置项
export let searchList = [
  { label:'编码',prop:'code',type:'search'},
  { label:'名称',prop:'name',type:'search'},
]

// 表格配置项
export let tableList = [
  { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150 },
  { label:'编码',prop:'code',type:'text',width:150 },
  { label:'名称',prop:'name',type:'text',width:200,align:'left' },
  { label:'标题模板',prop:'title',type:'text',width:200 },
  { label:'内容模板',prop:'content',type:'text',width:150 },
  { label:'跳转地址模板',prop:'url',type:'text' },
]

// 新增和编辑的表单配置项
export let formList = [
  { label:'编码',prop:'code',type:'text',required: true,width:45 },
  { label:'名称',prop:'name',type:'text',required: true,width:45 },
  { label:'标题模板',prop:'title',type:'text',required: true,width:45 },
  { label:'跳转地址模板',prop:'url',type:'text',width:45 },
  { label:'内容模板',prop:'content',type:'textarea',rows:5,width:100 },
  { label:'列表字段模板',prop:'record',type:'textarea', rows:5, width:100 },
]

// 表单内容
export let popModel = {
  code:'',
  name:'',
  title:'',
  url:'',
  content:'',
  record:'',
}