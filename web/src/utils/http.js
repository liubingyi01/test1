import request from './request';
import { createDialog } from './openPop'
import { resetMessage } from './auth'

const httpGet = (url, params, responseType, timeout) => {
  return request({
    url,
    method: 'get',
    params,
    responseType,
    timeout
  })
}

const httpPost = (url, data, responseType, timeout) => {
  return request({
    url,
    method: 'post',
    data,
    timeout,
    responseType
  })
}

export const HttpGetPost = {
  install: (Vue) => {
    Vue.prototype.$Get = httpGet;
    Vue.prototype.$Post = httpPost;
    Vue.prototype.createDialog = createDialog
    Vue.prototype.$message = resetMessage
  }
}
