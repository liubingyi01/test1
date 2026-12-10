// 搜索配置项
export let searchList = [
  { label:'编码',prop:'configcode',type:'search' },
  { label:'配置类型',prop:'configtype',type:'select',select:[{ label:'邮件',value:'1' },{ label:'短信',value:'2' }] },
  { label:'邮件地址/短信签名',prop:'signature',type:'search' },
  { label:'授权KEY',prop:'accesskey',type:'search' },
  { label:'创建开始及结束时间',prop:'creatTime',type:'daterange',values:['creatTimeBegin','creatTimeEnd'] },
]

// 表格配置项
export let tableList = [
  { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150 },
  { label:'编码',prop:'configcode',type:'text',width: 200 },
  { label:'配置类型',prop:'configtype',type:'text',width: 200 },
  { label:'邮件地址/短信签名',prop:'signature',type:'text' ,width: 200 },
  { label:'授权KEY',prop:'accesskey',type:'text',width: 200 },
  { label:'授权密码',prop:'accesssecret',type:'text',width: 200 },
  { label:'创建时间',prop:'creatTime',type:'text',width: 200 },
]

// 表单配置项
export let formList = [
  { label:'编码',prop:'configcode',type:'text',required: true,width:100 },
  { label:'配置类型',prop:'configtype',type:'select',select:[{ label:'邮件',value:'1' },{ label:'短信',value:'2' }],required: true,width:100 },
  { label:'邮件地址/短信签名',prop:'signature',type:'text',required: true,width:100 },
  { label:'授权KEY',prop:'accesskey',type:'text',width:100 },
  { label:'授权密码',prop:'accesssecret',type:'text',width:100,required: true, }
]

// 表单内容
export let popModel = {
  configcode:'',
  configtype:'',
  signature:'',
  accesskey:'',
  accesssecret:'',
}