import request from "@/utils/request"

// 获取定时任务
export const quartzJob = (data) =>{
  return request({
    url:'/sys/quartzJob/load.do',
    method:'post',
    data
  })
}

// 初始化事件 
export const quartzJobreInit = (data) =>{
  return request({
    url:'/sys/quartzJob/reInit.do',
    method:'post',
    data
  })
}

// 获取定时任务列表 
export const quartzJobLog = (data) =>{
  return request({
    url:'/sys/quartzJobLog/load.do',
    method:'post',
    data
  })
}

// 清除事件
export const quartzJobLogclean = (data) =>{
  return request({
    url:'/sys/quartzJobLog/clean.do',
    method:'post',
    data
  })
}

// 新增定时任务事件 
export const quartzJobAdd = (data) =>{
  return request({
    url:'/sys/quartzJob/add.do',
    method:'post',
    data
  })
}

// 定时任务保存事件 
export const quartzJobSave = (data) =>{
  return request({
    url:'/sys/quartzJob/save.do',
    method:'post',
    data
  })
}

// 编辑定时任务的接口
export const quartzJobEdit = (data) =>{
  return request({
    url:'/sys/quartzJob/edit.do',
    method:'post',
    data
  })
}

// 更新事件 
export const quartzJobUpdate = (data) =>{
  return request({
    url:'/sys/quartzJob/update.do',
    method:'post',
    data
  })
}

// 恢复事件 
export const resume = (data) =>{
  return request({
    url:'/sys/quartzJob/resume.do',
    method:'post',
    data
  })
}

// 启动事件 
export const run = (data) =>{
  return request({
    url:'/sys/quartzJob/run.do',
    method:'post',
    data
  })
}

// 暂停事件 
export const pause = (data) =>{
  return request({
    url:'/sys/quartzJob/pause.do',
    method:'post',
    data
  })
}

// 删除事件 
export const deleteLog = (data) =>{
  return request({
    url:'/sys/quartzJob/delete.do',
    method:'post',
    data
  })
}

// 日志事件 
export const loadLog = (data) =>{
  return request({
    url:'/sys/quartzJobLog/load.do',
    method:'post',
    data
  })
}