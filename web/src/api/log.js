import request from "@/utils/request"

// 获取系统操作日志
export const systemLog = (data)=>{
  return request({
    url:"/sys/log/load.do",
    method:'post',
    data
  })
}

// 备份数据
export const backup = (data) =>{
  return request({
    url:"/sys/log/backup.do",
    method:'post',
    data
  })
}

// 导出数据
export const excel = (data) =>{
  return request({
    url:"/sys/log/excel.do",
    method:'post',
    data,
    responseType:'blob'
  })
}

// 清除事件 
export const backClean = (data) =>{
  return request({
    url:"/sys/logBack/clean.do",
    method:'post',
    data
  })
}

// 获取备份数据列表信息
export const logBack = (data) =>{
  return request({
    url:"/sys/logBack/load.do",
    method:'post',
    data
  })
}

// 统计分析 
export const logListInfo = (data) =>{
  return request({
    url:"/sys/log/queryListInfo.do",
    method:'post',
    data
  })
}

// 容量设置
export const updateCap = (data)=>{
  return request({
    url:"/sys/log/updateCap.do",
    method:'post',
    data
  })
}

// 容量检测
export const checkCap = (data)=>{
  return request({
    url:"/sys/log/checkCap.do",
    method:'post',
    data
  })
}

// 获取统计分析echarts图的数据 
export const queryChartInfo = (data)=>{
  return request({
    url:"/sys/log/queryChartInfo.do",
    method:'post',
    data
  })
}