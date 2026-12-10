const passwordFn = (model, rule, value, callBack) => {
  if(value && value.length < 8){
    callBack(new Error('密码长度不能小于8'))
  }
  callBack()
}

export const formList = [
  { label: '操作员', prop: 'name', type: 'text', width: 100, disabled: true },
  { label: '旧密码', prop: 'oldPassWord', type: 'password', required: true, width: 100},
  { label: '新密码', prop: 'passWord', type: 'password', required: true, width: 100, validate: passwordFn },
  { label: '确认密码', prop: 'confirmPwd', type: 'password', required: true, width: 100 },
]
