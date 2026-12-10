import request from "@/utils/request";

// 登录获取token信息
export const login = (data) => request({
  url: "/doLogin.do",
  method: 'post',
  data,
})

// 通过token信息获取用户信息以及权限菜单
export const getUserInfo = (data) => request({
  url: "/getUserInfo.do",
  method: 'post',
  data
})

// isc登录接口
export const LoginIsc = (data) => request({
  url: "/doLogin.do",
  method: 'post',
  data
})

// isc单用户多角色接口
export const loginIscRole = (data) => request({
  url: "/doLoginNew.do",
  method: 'post',
  data
})

// 根据角色id获取当前角色信息
export const getRoleUserInfo = (data) => request({
  url: "/roleDoLoginNew.do",
  method: 'post',
  data
})

// 获取验证码功能
export const verificationCode = (data) => request({
  url: "/captcha.do",
  method: 'post',
  data,
  headers: {
    'FullScreenLoading': true
  }
})
