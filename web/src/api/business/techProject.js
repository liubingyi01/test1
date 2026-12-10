import request from "@/utils/request"

// 删除接口
export const deleteItem = (data) => request({
  url: '/techProject/delete.do',
  method: 'post',
  data
})

// 新增接口
export const add = (data) => request({
  url: '/techProject/add.do',
  method: 'post',
  data
})

// 更新接口
export const update = (data) => request({
  url: '/techProject/update.do',
  method: 'post',
  data
})

// 详情接口
export const detail = (data) => request({
  url: '/techProject/detail.do',
  method: 'post',
  data
})

// 校验项目编码是否存在
export const checkProjectCode = (data) => request({
  url: '/techProject/checkCode.do',
  method: 'post',
  data
})

// 导入接口
export const importData = (data) => request({
  url: '/techProject/import.do',
  method: 'post',
  data
})

// 导出接口
export const exportData = (data) => request({
  url: '/techProject/export.do',
  method: 'post',
  data,
  responseType: 'blob'
})