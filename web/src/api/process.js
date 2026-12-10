import request from '@/utils/request'
export const loadLaunchForm = (data)=> request({ // 可发起表单流程表格数据及搜索
  url:'/sys/flowable/bwActModule/loadLaunchForm.do',
  method:'post',
  data
})

export const bwActFormUserload = (data) => request({  // 表单流程权限搜索下拉选择框
  url:'/sys/flowable/bwActFormUser/index.do',
  method:'post',
  data
})

export const loadBwActFormUserDto = (data) => request({  // 表格数据初始化以及搜索事件
  url:'/sys/flowable/bwActFormUser/loadBwActFormUserDto.do',
  method:'post',
  data
})

export const bwActFormUserEdit = (data) => request({ // 表单流程权限弹窗编辑事件
  url:'/sys/flowable/bwActFormUser/edit.do',
  method:'post',
  data
})

export const bwActFormUserUpdate = (data) => request({  // 表单流程权限编辑提交事件
  url:'sys/flowable/bwActFormUser/update.do',
  method:'post',
  data
})

export const bwActFormUserSave = (data) => request({  // 新建数据保存事件
  url:'/sys/flowable/bwActFormUser/save.do',
  method:'post',
  data
}) 

export const deleteBatch = (data) => request({  // 新建数据保存事件
  url:'/sys/flowable/bwActFormUser/deleteBatch.do',
  method:'post',
  data
}) 

export const bwActFormUserDelete = (data) => request({
  url:'/sys/flowable/bwActFormUser/delete.do',
  method:'post',
  data
})

export const bwActActionLoad = (data)=> request({  // 流程操作按钮的表格及其搜索事件
  url:'/sys/flowable/bwActAction/load.do',
  method:'post',
  data
})

export const bwActActionIndex = (data) => request({  // 流程操作按钮的下拉选择
  url:'/sys/flowable/bwActAction/index.do',
  method:'post',
  data
})

export const bwActActionEdit = (data) => request({ // 流程操作按钮下的编辑获取数据事件
  url:'/sys/flowable/bwActAction/edit.do',
  method:'post',
  data
})

export const bwActActionAdd = (data) => request({  // 流程操作按钮下的新增事件 获取下拉选择项
  url:'/sys/flowable/bwActAction/add.do',
  method:'post',
  data
})

export const bwActActionSave = (data) => request({ // 流程操作按钮下的新增保存事件
  url:'/sys/flowable/bwActAction/save.do',
  method:'post',
  data
})

export const bwActActionUpdate = (data) => request({ // 流程操作按钮下的更新事件
  url:'/sys/flowable/bwActAction/update.do',
  method:'post',
  data
})

export const bwActActionDel = (data) => request({ // 流程操作按钮下的表格内删除事件
  url:'/sys/flowable/bwActAction/delete.do',
  method:'post',
  data
})

export const bwActActionDeleteBatch = (data) => request({  // 流程操作按钮下的顶部删除事件
  url:'/sys/flowable/bwActAction/deleteBatch.do',
  method:'post',
  data
})

export const bwActActionProcessLoad = (data) => request({
  url:'/sys/flowable/bwActActionProcess/load.do',
  method:'post',
  data
})

/*  流程节点配置  */
export const bwActActionProcessUpdate = (data) => request({ // 编辑事件
  url:'/sys/flowable/bwActActionProcess/update.do',
  method:'post',
  data
})

export const bwActActionProcessSave = (data) => request({  // 新增事件
  url:'/sys/flowable/bwActActionProcess/save.do',
  method:'post',
  data
}) 

export const bwActActionProcessEdit = (data) => request({ // 编辑事弹窗内赋值
  url:'/sys/flowable/bwActActionProcess/edit.do',
  method:'post',
  data
})


export const bwActActionProcessDel = (data) => request({ // 表格内的删除事件
  url:'/sys/flowable/bwActActionProcess/delete.do',
  method:'post',
  data
})

export const bwActActionProcessDelBatch = (data) => request({  // 顶部删除事件
  url:'/sys/flowable/bwActActionProcess/deleteBatch.do',
  method:'post',
  data
})

/* 业务数据流程 */ 
export const bwActBusinessLoad = (data) => request({  // 搜索事件及其初始化事件
  url:'/sys/flowable/bwActBusiness/load.do',
  method:'post',
  data
})

/* 业务模块流程 */ 
export const bwActModuleLoad = (data) => request({  // 搜索事件及其初始化事件
  url:'/sys/flowable/bwActModule/loadRef.do',
  method:'post',
  data
})

export const bwActModuleAdd = (data) => request({  //新增事件下拉值
  url:'/sys/flowable/bwActModule/add.do',
  method:'post',
  data
})

export const bwActModuleSave = (data) => request({ // 弹窗保存事件
  url:'/sys/flowable/bwActModule/save.do',
  method:'post',
  data
})

export const bwActModuleEdit = (data) => request({ // 弹窗的编辑数据获取事件
  url:'/sys/flowable/bwActModule/edit.do',
  method:'post',
  data
})

export const bwActModuleUpdate = (data) => request({  // 编辑提交事件
  url:'/sys/flowable/bwActModule/update.do',
  method:'post',
  data
})


export const bwSuspend = (data) => request({  // 挂起流程
  url:'/sys/flowable/bwActModule/suspend.do',
  method:'post',
  data
})

export const bwDeploy = (data) => request({  // 部署流程
  url:'/sys/flowable/bwActModule/deploy.do',
  method:'post',
  data
})

export const bwProcessInstanceImageByKey = (data) => request({  // 流程图
  url:'/sys/flowable/reProcDef/processInstanceImageByKey.do',
  method:'post',
  data
})

export const bwActivate = (data) => request({  // 激活流程
  url:'/sys/flowable/bwActModule/activate.do',
  method:'post',
  data
})

export const bwDelete = (data) => request({  // 删除
  url:'sys/flowable/bwActModule/delete.do',
  method:'post',
  data
})
