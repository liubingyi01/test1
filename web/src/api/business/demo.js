import request from "@/utils/request"

// 查询接口
export const queryList = (data) => request({
  url: "/xxx/queryList.do",
  method: 'post',
  data
})

// 删除接口  
export const deleteItem = (data) => request({
	url:'/xxx/delete.do',
	method:'post',
	data
})

// 新增接口
export const add = (data) => request({
	url:'/xxx/add.do',
	method:'post',
	data
})

// 更新接口
export const update = (data) => request({
	url:'/xxx/update.do',
	method:'post',
	data
})

// 详情接口
export const detail = (data) => request({
	url:'/xxx/detail.do',
	method:'post',
	data
})

// 批量删除接口
export const batchDelete = (data) => request({
	url:'/xxx/batchDelete.do',
	method:'post',
	data
})