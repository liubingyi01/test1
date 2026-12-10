import { layoutHomePageCode } from "@/config/buildConfiguration"
import businessRoute from "@/router/asyncRoutes/el"
import store from '@/store'

/**
 * 根据当前route获取激活菜单
 * @param route 当前路由
 * @param isTab 是否是标签
 * @returns {string|*}
 */
 export function handleActivePath(route, isTab = false) {
  const { meta, path } = route
  const rawPath = route.matched
    ? route.matched[route.matched.length - 1].path
    : path
  const fullPath =
    route.query && Object.keys(route.query).length
      ? `${route.path}?${JSON.stringify(route.query)}`
      : route.path
  if (isTab) return meta.dynamicNewTab ? fullPath : rawPath
  if (meta.activeMenu) return meta.activeMenu
  return fullPath
}

/**
 * 生成单个多标签元素，可用于同步/异步添加多标签
 * @param tag route页信息
 */
export function handleTabs(tag) {
  let parentIcon = null
  if (tag.matched)
    for (let i = tag.matched.length - 2; i >= 0; i--)
      if (!parentIcon && tag.matched[i].meta.icon)
        parentIcon = tag.matched[i].meta.icon
  if (!parentIcon) parentIcon = 'menu-line'
  const path = handleActivePath(tag, true)
  if ((tag.meta && tag.meta.tabHidden !== true) || tag.name) {
    return {
      path: path,
      query: tag.query,
      params: tag.params,
      name: tag.name || tag.meta.title,
      parentIcon,
      meta: tag.meta ? { ...tag.meta } : {},
    }
  }
}

// 过滤权限标签方法
export const filterPermission = (data) =>{
  let result = []
  if(!Array.isArray(data)) return result
  
  let map = {}
  data.forEach(item => {
    delete item.children;
    item.path = item.url;
    map[item.id] = item
  });
  data.forEach(item => {
    let parent = map[item.parentId];
    if(parent) {
      if(item.isDisplay == "1"){
        (parent.children || (parent.children = [])).push(item);
      }
    } else if(item.isDisplay == "1"){
      result.push(item);
    }
  });
  // result.forEach((v,i)=>{
  //   if(!v.children){
  //     result.splice(i,1)
  //   }
  // })
  return result
}

// 判断当前用户的权限
export const hasPermission = (roles, route) => {
  // 对于根页面进行默认展示
  if(route.path == '/home') return true
  // 对于父节点下的跟路由默认添加
  if(route.path == '/') return true
  // 对于详情路由进行默认添加
  if(route.path.split('/:').length == 2){
    if(roles.find((item)=> item.url == route.path.split(':')[0])){
      return true
    }else{
      return false
    }
  }
  // 对于路由后面携带参数？开头的结尾理由进行code码筛选
  // 对于路由为#的进行code筛选
  if(roles.some((role) => route.meta.code == role.code) || layoutHomePageCode.includes(route.meta.code)) {
    return true
  }else{
    return false
  }
}

// 筛选出符合当前用户的权限
export const filterAsyncRoutes = (routes, roles) => {
  const res = []
  routes.forEach(route => {
    const r = { ...route }
    if (hasPermission(roles, r)) {
      if (r.children) {
        r.children = filterAsyncRoutes(r.children, roles)
      }
      res.push(r)
    }
  })
  return res
}

/**
 * 此函数方法适用于通过子节点寻找父节点
 * @params id 路由唯一id值, menuList 获取的权限菜单（扁平化）
 * return parent code  
 */
export const findParentName = (id, menuList) => {
  let target = menuList.find(v=> v.id == id);
  if(target && target.parentId != '0'){
    return findParentName(target.parentId, menuList)
  }else{
    return target ? target.id : ''
  }
}

/**
 * 
 * @param { 扁平化的权限数据 } menuList 
 * @returns 
 */
export const findAllBtnList = (menuList) => {
  let arr = [];
  menuList.forEach(v=>{
    v.btnList && arr.push(...v.btnList)
  })
  return arr;
}

/**
 * 
 * @param {*页面code码} code 
 * @param {*扁平化的权限菜单} menuList 
 * @param {*最终返回的集合} arr 
 * @returns 
 */
export const findBreadList = (id, menuList, arr = []) => {
  let tar = menuList.find(v=> v.id == id);
  tar && arr.push(tar);
  if(Object.keys(tar || {}).length && tar.parentId != '0'){
    return findBreadList(tar.parentId, menuList, arr)
  }else{
    let result = arr.reverse();
    if(result.at(-1).parentId == '0' && result.length > 0) {
      result.pop()
    }
    return result
  }
}

/**
 * 
 * @param {第一个数组集合} val 
 * @returns 
 */
export const findFirstRoute = (val) =>{
  if(val.children && val.children.length){
    return findFirstRoute(val.children[0])
  }else{
    return val.url
  }
}

/**
 * 路由跳转获取activeMenu
 * 不是el里面的路由就不需要走menuList查询方法，是则需要查询上一节点的信息
 */
export const findActiveMenu = (route) => {
  if(route.meta.activeMenu){
    return route.meta.activeMenu
  }

  let clapRoute = [];
  businessRoute.forEach(v=> {
    if(v.children && v.children.length){
      clapRoute.push(...v.children)
    }
  })

  // 这里查询出来的就表示是低代码生成的路由权限需要查询上一级的路由
  if(clapRoute.find(v=> v.meta.code == route.meta.code)){
    let oldList = store.getters['user/oldList'];
    let target = oldList.find(v=> v.code == route.meta.code);
    if(target){
      let finallyRoute = oldList.find(v=> v.id == target.parentId)
      if(finallyRoute){
        return finallyRoute.url
      }
    }
  }

  return route.fullPath
}

/**
 * 收集所有的icon对象
 */
export const formatMenuIcon = (menuList) => {
  return menuList.reduce((acc, menu) => {
    acc[menu.code] = menu.styleClass;
    return acc;
  }, {});
}