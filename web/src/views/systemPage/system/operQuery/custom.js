export const searchList = [
    { label: '用户账户', prop: 'loginName', type: 'search' },
    { label: '用户姓名', prop: 'operatorName', type: 'search' },
  ];

  

export const  tableList = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150,},
    {
      label: '用户账户', prop: 'loginName', type: 'text', width: 100,
    },
    {
      label: '用户姓名', prop: 'operatorName', type: 'text', width: 100,
    },
    {
      label: '邮箱', prop: 'email', type: 'text', width: 100,
    },
    {
      label: '状态', prop: 'lockStatus', type: 'text', width: 100,
    },
    {
      label: '登录限制', prop: 'statusName', type: 'text', width: 100,
    },
    {
      label: '部门', prop: 'dept', type: 'text', width: 100,
    },
    {
      label: '角色', prop: 'roleList', type: 'text', width: 300,
    },
    {
      label: '有效期', prop: 'period', type: 'text', width: 200,
    },
  ];

  const timeOut = (model, rule, value, callback)=> {
    // 一行多个输入框的校验规则
    if (value) {
      const inputTime = new Date(String(value)).getTime();
      const nowTime = new Date().getTime();
      if (nowTime > inputTime) {
        callback(new Error('填写有效期应大于当前日期！'));
      } else {
        callback();
      }
    } else {
      callback();
    }
  }

  const passwordConfirm = (model, rule, value, callback) => {
    if(model.passWord != value){
      callback(new Error('密码前后不一致'))
    }else{
      callback()
    }
  }

  export const formlist = [
    {
      label: '用户账号',
      prop: 'loginName',
      type: 'text',
      required: true,
      width: 45,
    },
    {
      label: '用户姓名',
      prop: 'operatorName',
      type: 'text',
      required: true,
      width: 45,
    },
    {
      label: '密码',
      prop: 'passWord',
      type: 'password',
      required: true,
      width: 45,
    },
    {
      label: '确认密码',
      prop: 'confirmPwd',
      type: 'password',
      required: true,
      width: 45,
      validate: passwordConfirm,
    },
    {
      label: '邮箱', prop: 'email', type: 'text', width: 45, validate: 'email',
    },
    {
      label: '预留字段1', prop: 'fdOne', type: 'text', width: 45,
    },
    {
      label: '预留字段2', prop: 'fdTwo', type: 'text', width: 45,
    },
    {
      label: '预留字段3', prop: 'fdThree', type: 'text', width: 45,
    },
    {
      label: '有效期',
      prop: 'period',
      type: 'date',
      width: 45,
      validate: timeOut,
    },
    {
      label: '部门',
      prop: 'dept',
      type: 'custom',
      width: 45,
    },
    {
      label: '登录时间段',
      type: 'custom',
      width: 90,
      prop: 'loginTimes'
    },
    {
      label: '允许IP段',
      type: 'custom',
      width: 90,
      prop: 'iplimit',
      // double: [{ prop: 'iplimLeft' }, { prop: 'iplimRight' }],
    },
  ];

  // 编辑弹窗配置项
  export const  formlistEdit = [
    {
      label: '用户账号',
      prop: 'loginName',
      type: 'text',
      required: true,
      width: 45,
      disabled: true,
    },
    {
      label: '用户姓名',
      prop: 'operatorName',
      type: 'text',
      required: true,
      width: 45,
    },
    {
      label: '邮箱', prop: 'email', type: 'text', width: 45, validate: 'email',
    },
    {
      label: '预留字段1', prop: 'fdOne', type: 'text', width: 45,
    },
    {
      label: '预留字段2', prop: 'fdTwo', type: 'text', width: 45,
    },
    {
      label: '预留字段3', prop: 'fdThree', type: 'text', width: 45,
    },
    {
      label: '有效期',
      prop: 'period',
      type: 'date',
      width: 45,
      validate: timeOut,
    },
    {
      label: '部门',
      prop: 'dept',
      type: 'custom',
      width: 45,
    },
    {
      label: '登录时间段',
      type: 'custom',
      width: 90,
      prop: 'loginTimes'
    },
    {
      label: '允许IP段',
      type: 'custom',
      width: 90,
      prop: 'iplimit',
      // double: [{ prop: 'iplimLeft' }, { prop: 'iplimRight' }],
    },
  ];