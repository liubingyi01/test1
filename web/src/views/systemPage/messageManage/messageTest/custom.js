export let formList = [
  {label:"业务编码",prop:'businessCode',type:'select',width:90},
  {label:"手机号/邮箱",prop:'address',type:'text',width:90},
  {label:"短信对应key",prop:'paramKey',type:'text',width:90,placeholder:'用英文逗号隔开'},
]

export let popModel = {
  businessCode:"",
  address:'',
  paramKey:""
}