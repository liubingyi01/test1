/**
 *  此处声明的都是动态态路由(就是需要权限验证的路由)
 */ 
import el from './el'
import system from './system'
import submission from './submission'
import extract from './extract'
const asyncRoutes = [ 
   ...system,
   ...el,
   ...submission,
   ...extract
]
 
export default asyncRoutes