export const searchList = [
    {
      label: '用户姓名', prop: 'fdOperatorName', type: 'search',
    },
    {
      label: '状态', prop: 'fdStatus', type: 'select', select: [{ value: '1', label: '在线' }, { value: '0', label: '离线' }],
    },
    { label: '登录IP', prop: 'fdIp', type: 'search' },
    {
      label: '令牌状态', prop: 'fdTokenStatus', type: 'select', select: [{ value: '1', label: '正常' }, { value: '0', label: '无效' }],
    },
  ]

export const tableList = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150 },
    { label: '用户姓名', prop: 'fdOperatorName', type: 'text' },
    { label: '登录IP', prop: 'fdIp', type: 'text' },
    { label: '浏览器', prop: 'fdBrowser', type: 'text' },
    { label: '操作系统', prop: 'fdOs', type: 'text' },
    { label: '登录时间', prop: 'fdExpireTime', type: 'text' },
    { label: '最后访问时间', prop: 'fdLastTime', type: 'text' },
    { label: '在线状态', prop: 'statusName', type: 'text' },
    { label: '登录方式', prop: 'loginMethodName', type: 'text' },
    { label: '登录地址', prop: 'index', type: 'text' },
    { label: '令牌状态', prop: 'tokenStatusName', type: 'text' },
    { label: '令牌有效时间', prop: 'fdLoginTime', type: 'text' },
  ]