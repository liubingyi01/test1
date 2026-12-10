// 搜索配置项
export let searchList = [
  { label:'业务编码',prop:'businesscode',type:'search' },
  { label:'模板编码',prop:'templatecode',type:'search'},
  { label:'配置编码',prop:'configcode',type:'search' },
]

// 表格配置项
export let tableList = [
  { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150 },
  { label:'业务编码',prop:'businesscode',type:'text' },
  { label:'配置编码',prop:'configcode',type:'text' },
  { label:'模板编码',prop:'templatecode',type:'text' },
]

// 表单配置项
export let formList = [
  { label:'配置编码',prop:'configcode',type:'text',width:100,required: true },
  { label:'业务编码',prop:'businesscode',type:'text',width:100,required: true },
  { label:'模板编码',prop:'templatecode',type:'text',width:100,required: true }
]

// 表单内容
export let popModel = {
  configcode:'',
  businesscode:'',
  templatecode:'',
}