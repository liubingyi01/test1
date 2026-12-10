import request from "@/utils/request"

// 获取部门管理的数据
export const sysdepe = (data)=>
request({
  url:"/sys/dept/load.do",
  method:'post',
  data
})

// 部门管理数据的删除(示例)
export const sysdepelist = (params)=>
request({
  url:"/sys/dept/load.do",
  method:'get',
  params
})

// 获取字典数据
export const dictinfo = (data)=>
request({
  url:"/sys/dictinfo/load.do",
  method:'post',
  data
})

// 添加字典
export const dictinfoadd = (data)=>
request({
  url:"/sys/dictinfo/add.do",
  method:'post',
  data
})

// 保存字典
export const dictinfoSave = (data)=>
request({
  url:"/sys/dictinfo/save.do",
  method:'post',
  data
})

//删除字典
export const dictinfoDel = (data)=>
request({
  url:"/sys/dictinfo/delete.do",
  method:'post',
  data
})

// 更新字典
export const dictinfoUpdate = (data)=>
request({
  url:"/sys/dictinfo/update.do",
  method:'post',
  data
})

// 字典详情
export const dictcode = (data)=>
request({
  url:"/sys/dictcode/load.do",
  method:'post',
  data
})

// 字典详情添加保存
export const dictcodeSave = (data)=>
request({
  url:"/sys/dictcode/save.do",
  method:'post',
  data
})

// 字典详情删除
export const dictcodeDel = (data)=>
request({
  url:"/sys/dictcode/delete.do",
  method:'post',
  data
})

// 字典详情更新
export const dictcodeUpdate = (data)=>
request({
  url:"/sys/dictcode/update.do",
  method:'post',
  data
})

// 获取部门管理树结构的数据 
export const treeData = (data)=>
request({
  url:"/sys/dept/treeData.do",
  method:'post',
  data
})

// 添加部门管理 
export const deptSave = (data)=>
request({
  url:"/sys/dept/save.do",
  method:'post',
  data
})

// 添加部门管理 
export const deptUpdate = (data)=>
request({
  url:"/sys/dept/update.do",
  method:'post',
  data
})

// 删除部门 
export const deptDel = (data)=>
request({
  url:"/sys/dept/delete.do",
  method:'post',
  data
})

// 角色管理列表
export const roleLoad = (data)=>
request({
  url:"/sys/role/load.do",
  method:'post',
  data
})

// 下载模板 接口错误
export const downRoleTemp = (data)=>
request({
  url:"/sys/operator/downRoleImpTemp.do",
  method:'post',
  data,
  responseType:'blob'
})

// 角色权限数据 
export const menuBtn = (data)=>
request({
  url:"/sys/role/menuBtn.do",
  method:'post',
  data
})

// 获取角色列表弹窗里的初始化数据 
export const roleAdd = (data)=>
request({
  url:"/sys/role/add.do",
  method:'post',
  data
})

// 提交权限数据 /sys/role/bind.do
export const roleBind = (data)=>
request({
  url:"/sys/role/bind.do",
  method:'post',
  data
})


// 添加角色
export const roleSave = (data)=>
request({
  url:"/sys/role/save.do",
  method:'post',
  data
})

// 编辑角色
export const roleEdit = (data) =>
request({
  url: '/sys/role/edit.do',
  method:'post',
  data
})

// 删除事件
export const roleDel = (data)=>
request({
  url:"/sys/role/delete.do",
  method:'post',
  data
})

// 更新事件
export const roleUpdate = (data)=>
request({
  url:"/sys/role/update.do",
  method:'post',
  data
})

// 获取用户管理数据 
export const operatorLoad = (data)=>
request({
  url:"/sys/operator/load.do",
  method:'post',
  data
})

// 保存用户管理数据
export const operatorSave = (data)=>
request({
  url:"/sys/operator/save.do",
  method:'post',
  data
})

// 获取用户信息 
export const operatorAdd = (data) => request({
  url:"/sys/operator/add.do",
  method:'post',
  data
})

// 更新用户数据
export const operatorUpdate = (data)=>
request({
  url:"/sys/operator/update.do",
  method:'post',
  data
})

// 解锁用户
export const removeLock = (data)=>
request({
  url:"/sys/operator/removeLock.do",
  method:'post',
  data
})

// 批量删除用户
export const operatorDeleteBatch = (data)=>
request({
  url:"/sys/operator/deleteBatch.do",
  method:'post',
  data
})

// 批量绑定用户
export const operatorOperRoleBatch = (data)=>
request({
  url:"/sys/operator/operRoleBatch.do",
  method:'post',
  data
})

// 批量绑定角色后的保存事件 
export const bindRoleBatch = (data)=>
request({
  url:"/sys/operator/bindRoleBatch.do",
  method:'post',
  data
})

// 重置用户密码 
export const operatorResetPwd = (data)=>
request({
  url:"/sys/operator/resetPwd.do",
  method:'post',
  data
})

//注销用户 
export const operatorDestroy = (data)=>
request({
  url:"/sys/operator/destroy.do",
  method:'post',
  data
})

// 冻结用户 
export const operatorFrozen = (data)=>
request({
  url:"/sys/operator/frozen.do",
  method:'post',
  data
})

// 解冻用户 
export const operatorNormal = (data)=>
request({
  url:"/sys/operator/normal.do",
  method:'post',
  data
})

// 删除用户 
export const operatorDelete = (data)=>
request({
  url:"/sys/operator/delete.do",
  method:'post',
  data
})

// 获取绑定角色目录
export const operatorOperRole = (data)=>
request({
  url:"/sys/operator/operRole.do",
  method:'post',
  data
})

// 绑定角色
export const operatorBindRole = (data)=>
request({
  url:"/sys/operator/bindRole.do",
  method:'post',
  data
})

// 更新密码 
export const modifyPwd = (data)=>
request({
  url:"/sys/operator/modifyPwd.do",
  method:'post',
  data
})

// 动态表头设置 
export const Headload = (data)=>
request({
  url:"/sys/dyncTbHead/load.do",
  method:'post',
  data
})

// 获取弹窗内的单选参数 /sys/dyncTbHead/add.do
export const dyncTbHead = (data)=>
request({
  url:"/sys/dyncTbHead/add.do",
  method:'post',
  data
})

// 弹窗内容保存事件 
export const HeadSave = (data)=>
request({
  url:"/sys/dyncTbHead/save.do",
  method:'post',
  data
})

// 勾选删除事件 
export const HeadDelAll = (data)=>
request({
  url:"/sys/dyncTbHead/deleteBatch.do",
  method:'post',
  data
})

export const downDyncTbHeadTemp = (data)=>
request({
  url:"/sys/dyncTbHead/downImportTemp.do",
  method:'post',
  data,
  responseType:'blob'
})

// 导出表头内容 
export const HeadExp = (data)=>
request({
  url:"/sys/dyncTbHead/exp.do",
  method:'post',
  data,
  responseType:'blob'
})

// 单个数据删除事件 
export const HeadDel = (data)=>
request({
  url:"/sys/dyncTbHead/delete.do",
  method:'post',
  data,
})

// 更新事件 
export const HeadUpdate = (data)=>
request({
  url:"/sys/dyncTbHead/update.do",
  method:'post',
  data,
})

// 在线用户列表事件 
export const operatorOnline = (data)=>
request({
  url:"/sys/operatorOnline/load.do",
  method:'post',
  data,
})

// 强退事件 
export const logout = (data)=>
request({
  url:"/sys/operatorOnline/forceLogout.do",
  method:'post',
  data,
})

// 上传事件 
export const upload = (data)=>
request({
  url:"/sys/att/upload.do",
  method:'post',
  data,
})

// 应用系统配置 
export const sysload = (data)=>
request({
  url:"/sys/sys/load.do",
  method:'post',
  data,
})

// 新增事件 
export const sysSave = (data)=>
request({
  url:"/sys/sys/save.do",
  method:'post',
  data,
})

// 更新事件 
export const sysUpdate = (data)=>
request({
  url:"/sys/sys/update.do",
  method:'post',
  data,
})

// 删除事件 
export const sysDel = (data)=>
request({
  url:"/sys/sys/delete.do",
  method:'post',
  data,
})

// 菜单管理 
export const menuLoad = (data)=>
request({
  url:"/sys/menu/load.do",
  method:'post',
  data,
})

// sys树表数据 
export const menuTree = (data)=>
request({
  url:"/sys/menu/treeData.do",
  method:'post',
  data,
})

// 获取添加参数 
export const menuAdd = (data)=>
request({
  url:"/sys/menu/add.do",
  method:'post',
  data,
})

// 保存事件 
export const menuSave = (data)=>
request({
  url:"/sys/menu/save.do",
  method:'post',
  data,
})

//获取编辑中的更新数据 
export const menuEdit = (data)=>
request({
  url:"/sys/menu/edit.do",
  method:'post',
  data,
})

//获取弹窗内的表格数据 
export const mbAuth = (data)=>
request({
  url:"/sys/mbAuth/load.do",
  method:'post',
  data,
})

// 弹窗内嵌套弹窗提交事件 
export const mbAuthSave = (data)=>
request({
  url:"/sys/mbAuth/save.do",
  method:'post',
  data,
})

// 弹窗内的批量删除 
export const mbAuthDel = (data)=>
request({
  url:"/sys/mbAuth/deleteBatch.do",
  method:'post',
  data,
})

// 编辑事件 
export const mbAuthUpdate = (data)=>
request({
  url:"/sys/menu/update.do",
  method:'post',
  data,
})

// 删除事件
export const menuDelete = (data)=>
request({
  url:"/sys/menu/delete.do",
  method:'post',
  data,
})

// 获取子按钮菜单列表 
export const menuBtnLoad = (data)=>
request({
  url:"/sys/menuBtn/load.do",
  method:'post',
  data,
})

//添加子按钮的添加参数 
export const menuBtnadd = (data)=>
request({
  url:"/sys/menuBtn/add.do",
  method:'post',
  data,
})

// 新增子按钮事件 
export const menuBtnSave = (data)=>
request({
  url:"/sys/menuBtn/save.do",
  method:'post',
  data,
})

// 编辑子按钮事件（获取参数）
export const menuBtnEdit = (data)=>
request({
  url:"/sys/menuBtn/edit.do",
  method:'post',
  data,
})

// 编辑事件子按钮 
export const menuBtnUpdate = (data)=>
request({
  url:"/sys/menuBtn/update.do",
  method:'post',
  data,
})

// 保存上传文件 
export const saveRoleImport = (data)=>
request({
  url:"/sys/dyncTbHead/saveImport.do",
  method:'post',
  data,
})

export const saveFile = (data) => 
request({
  url:"/sys/operator/saveImport.do",
  method:'post',
  data,
})
// 下载模板 
export const downRoleImpTemp = (data)=>
request({
  url:"/sys/operator/downImportTemp.do",
  method:'post',
  data,
  responseType:'blob'
})

export const saveRoleImportpart = (data)=>
request({
  url:"/sys/operator/saveRoleImport.do",
  method:'post',
  data,
})


// 菜单管理 按钮向下 
export const sortBbn = (data)=>
request({
  url:"/sys/menuBtn/sort.do",
  method:'post',
  data,
})

// 菜单管理 按钮删除
export const btnRemove = (data)=>
request({
  url:"/sys/menuBtn/delete.do",
  method:'post',
  data,
})

// 用户管理 编辑字段
export const operatorEdit = (data)=>
request({
  url:"/sys/operator/edit.do",
  method:'post',
  data,
})

// 系统管理编辑请求 
export const systemEdit = (data)=>
request({
  url:"/sys/dept/edit.do",
  method:'post',
  data,
})