/**
 *  此处声明的都是动态态路由(就是需要权限验证的路由)
 */ 
import el from './el'
import system from './system'
import submission from './submission'
import extract from './extract'
import matchjob from './matchjob'
import material from './material'
import compare from './compare'
import result from './result'
const asyncRoutes = [ 
   ...system,
   ...el,
   ...submission,
   ...extract,
   ...matchjob,
   ...material,
   ...compare,
   ...result
]
 
export default asyncRoutes
