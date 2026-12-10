// 搜索配置项
export let searchList = [
  { label:'标题',prop:'title',type:'search' },
  { label:'内容',prop:'content',type:'search'},
  { label:'业务编号',prop:'code',type:'search' },
  { label:'消息类型',prop:'msgType',type:'select',select:[
    { label:'WEB消息',value:'0' },
    { label:'MAIL消息',value:'1' },
    { label:'SMS消息',value:'2' }
  ]},
  { label:'消息状态',prop:'sendState',type:'select',select:[
    { label:'未发送',value:'0' },
    { label:'发送中',value:'1' },
    { label:'重试中',value:'2' },
    { label:'发送失败',value:'3' },
    { label:'发送成功',value:'4' }
  ]},
  { label:'阅读状态',prop:'status',type:'select',select:[
    { label:'未读',value:'0' },
    { label:'已读',value:'1' },
  ]},
  { label:'创建开始及结束时间',prop:'createTime',type:'daterange',values:['createTimeBegin','createTimeEnd'] },
  { label:'截止开始及结束时间',prop:'expireTime',type:'daterange',values:['expireTimeBegin','expireTimeEnd'] },
  { label:'执行开始及结束时间',prop:'excutetime',type:'daterange',values:['excutetimeBegin','excutetimeEnd'] },
]

// 表格配置项
export let tableList = [
  { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150 },
  { label:'标题',prop:'title',type:'text' ,width:150,align:'left'},
  { label:'内容',prop:'content',type:'text' ,width:150},
  { label:'业务编号',prop:'code',type:'text' ,width:150},
  { label:'阅读状态',prop:'status',type:'text' ,width:150},
  { label:'消息类型',prop:'msgType',type:'text' ,width:150},
  { label:'消息状态',prop:'sendState',type:'text' ,width:150},
  { label:'接收人地址【电话或邮箱】',prop:'receiveAdress',type:'text',width:300 },
  { label:'重试次数',prop:'trytimes',type:'text' ,width:150},
  { label:'发送人',prop:'sendOpId',type:'text' ,width:150},
  { label:'接收人',prop:'receiveOpId',type:'text' ,width:150},
  { label:'跳转地址',prop:'url',type:'text',width:150 },
  { label:'列表字段',prop:'record',type:'text',width:150 },
  { label:'创建时间',prop:'createTime',type:'text',width:150 },
  { label:'截止时间',prop:'expireTime',type:'text',width:150 },
  { label:'执行时间',prop:'excutetime',type:'text',width:150 },
]
