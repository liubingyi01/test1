import request from "@/utils/request"

// api请求封装列表(最后所有的请求都会被引入到这个里面，进行按需引入，而不是全局配置，影响webpack打包)
export const login = (data) => request({
  url: "/doLogin.do",
  method: 'post',
  data
})

export const getUserInfo = (data) => request({
  url: "/getUserInfo.do",
  method: 'post',
  data
})
