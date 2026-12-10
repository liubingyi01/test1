import request from '@/utils/request'
export const msgTemplateLoad = (data)=> request({ // 消息模板列表接口
  url:'/sys/msgTemplate/load.do',
  method:'post',
  data
})

export const msgTemplateEdit = (data)=> request({ // 消息模板编辑接口
  url:'/sys/msgTemplate/edit.do',
  method:'post',
  data
})

export const msgTemplateUpdate = (data)=> request({ // 消息模板更新接口
  url:'/sys/msgTemplate/update.do',
  method:'post',
  data
})

export const msgTemplateSave = (data)=> request({ // 消息模板新增接口
  url:'/sys/msgTemplate/save.do',
  method:'post',
  data
})

export const msgTemplateDelete = (data)=> request({ // 消息模板单体删除接口
  url:'/sys/msgTemplate/delete.do',
  method:'post',
  data
})

export const msgTemplateDeleteBatch = (data)=> request({ // 消息模板批量删除接口
  url:'/sys/msgTemplate/deleteBatch.do',
  method:'post',
  data
})

export const msgConfigLoad = (data)=> request({ // 消息配置列表接口
  url:'/sys/msgConfig/load.do',
  method:'post',
  data
})

export const msgConfigSave = (data)=> request({ // 消息配置新增接口
  url:'/sys/msgConfig/save.do',
  method:'post',
  data
})

export const msgConfigUpdate = (data)=> request({ // 消息配置更新接口
  url:'/sys/msgConfig/update.do',
  method:'post',
  data
})

export const msgConfigDelete = (data)=> request({ // 消息配置单体删除接口
  url:'/sys/msgConfig/delete.do',
  method:'post',
  data
})

export const msgConfigDeleteBatch = (data)=> request({ // 消息配置批量删除接口
  url:'/sys/msgConfig/deleteBatch.do',
  method:'post',
  data
})

export const msgConfigEdit = (data)=> request({ // 消息模板编辑接口
  url:'/sys/msgConfig/edit.do',
  method:'post',
  data
})

export const msgExchangeLoad = (data)=> request({ // 业务编码列表接口
  url:'/sys/msgExchange/load.do',
  method:'post',
  data
})

export const msgExchangeSave = (data)=> request({ // 业务编码新增接口
  url:'/sys/msgExchange/save.do',
  method:'post',
  data
})

export const msgExchangeUpdate = (data)=> request({ // 业务编码更新接口
  url:'/sys/msgExchange/update.do',
  method:'post',
  data
})

export const msgExchangeDelete = (data)=> request({ // 业务编码单体删除接口
  url:'/sys/msgExchange/delete.do',
  method:'post',
  data
})

export const msgExchangeDeleteBatch = (data)=> request({ // 业务编码批量删除接口
  url:'/sys/msgExchange/deleteBatch.do',
  method:'post',
  data
})

export const msgExchangeEdit = (data)=> request({ // 业务编码编辑接口
  url:'/sys/msgExchange/edit.do',
  method:'post',
  data
})

export const msgInfoLoad = (data)=> request({ // 消息明细列表接口
  url:'/sys/msgInfo/load.do',
  method:'post',
  data
})

export const msgInfoDeleteBatch = (data)=> request({ // 消息明细批量删除接口
  url:'/sys/msgInfo/deleteBatch.do',
  method:'post',
  data
})

export const msgInfoDelete = (data)=> request({ // 消息明细单体删除接口
  url:'/sys/msgInfo/delete.do',
  method:'post',
  data
})

export const msgInfogetBusinessCode = (data)=> request({ // 消息明细测试获取弹窗值接口
  url:'/sys/msgInfo/getBusinessCode.do',
  method:'post',
  data
})

export const msgInfogetCheckChannel = (data)=> request({ // 消息明细测试发送接口
  url:'/sys/msgInfo/checkChannel.do',
  method:'post',
  data
})
