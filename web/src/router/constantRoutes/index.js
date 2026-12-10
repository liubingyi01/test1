/**
 *  此处声明的都是固态路由(就是不需要任何权限验证的路由)
 */ 
import layout from "@/components/layouts/index.vue"
const constantRoutes = [ 
  {
    path: '/',
    name: 'Login',
    component: ()=> import('@/views/systemPage/Login/index.vue'),
    meta:{
      title:'系统登录'
    }
  },
  {
    path: '/home',
    component: layout,
    meta:{
      title:'首页'
    }
  },
  {
    path: '/404',
    meta:{
      title: '404',
    },
    component: ()=> import(/* webpackChunkName: "redirect" */ '@/components/layouts/404/index.vue'),
  },
  // onlyOffice预览页面
  {
    path: '/onlyOfficePreview',
    name: 'onlyOfficePreview',
    meta: {
      title: 'onlyOffice预览'
    },
    component: ()=> import(/* webpackChunkName: "redirect" */ '@/views/systemPage/onlyOffice/index.vue'),
  },
  {
    path: '/updatePwd',
    name: '密码修改',
    meta:{
      title: '密码修改',
      name: 'updatePwd',
    },
    component: () => import(/* webpackChunkName: "editPrd-page" */ '@/views/systemPage/system/editPrd/index.vue'),
  },
]

export default constantRoutes