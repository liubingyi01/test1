import { filterAsyncRoutes } from "@/utils/routes";
import constantRoutes from "@/router/constantRoutes/index";
import asyncRoutes from '@/router/asyncRoutes/index'

const state = {
  routes: [],
  dynamicRoutes: []
}

const getters = {
  dynamicRoutes: (state) => state.dynamicRoutes
}

const mutations = {
  set_Routes(state, routes){
    state.routes = constantRoutes.concat(routes) // 筛选后的路由加固定路由
    state.dynamicRoutes = routes //单纯的就是筛选出来的路由
  }
}

const actions = {
  GenerateRoutes({ commit }, roles){
    if(!roles){ return }
    let accessedRoutes;
    // 拿到后端生成路由表，获取其中的url地址
    const url = roles;
    const urllist = []
    url.forEach((v)=>{
      urllist.push({ url:v.url,code:v.code })
    })
    accessedRoutes = filterAsyncRoutes(asyncRoutes,urllist)
    accessedRoutes.push(
      {
        path: '*', // 页面不存在的情况下会跳到404页面
        redirect: '/404',
        meta:{
          name: 'notFound',
        }
      },
    )
    commit('set_Routes', accessedRoutes)
  }
}

export default {
  state,
  getters,
  mutations,
  actions
}