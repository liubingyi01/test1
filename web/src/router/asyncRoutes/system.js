const system = [
  {
    path: '/system',
    meta: {
      icon: 'el-icon-s-platform',
      code:"sys_manage",
      title: '系统管理',
    },
    component: () => import(/* webpackChunkName: "layouts-page" */ '@/components/layouts/index.vue'),
    children: [
      {
        path: '/security/menuManage/menuQuery/',
        name: '菜单管理',
        component: () => import(/* webpackChunkName: "menuQuery-page" */ '@/views/systemPage/system/menuQuery/index.vue'),
        meta: {
          icon: 'el-icon-notebook-2',
          activeMenu: '/security/menuManage/menuQuery/?org=10',
          code:"menu_query",
          title: '菜单管理',
        },
      },
      {
        path:"/security/weakcode/bwWeakpwd/",
        name:"弱口令的数据库",
        component: () => import('@/views/systemPage/system/weakcode/index.vue'),
        meta:{
          icon: 'el-icon-unlock',
          code:"bwWeakpwd",
          title:"弱口令的数据库",
        }
      },
      { 
        path: '/security/roleManager/roleQuery/',
        name: '角色管理',
        component: () => import(/* webpackChunkName: "permission-page" */ '@/views/systemPage/system/roleQuery/index.vue'),
        meta: {
          icon: 'el-icon-set-up',
          activeMenu: '/security/roleManager/roleQuery/?org=10',
          code: 'role_query',
          title: '角色管理',
        },
      },
      {
        path: '/security/operManager/operQuery/',
        name: '用户管理',
        component: () => import(/* webpackChunkName: "operQuery-page" */ '@/views/systemPage/system/operQuery/index.vue'),
        meta: {
          icon: 'el-icon-user',
          code: 'oper_query',
          title: '用户管理',
        }
      },
      {
        path: '/security/modifyPwd/',
        name: '修改密码',
        component: () => import(/* webpackChunkName: "editPrd-page" */ '@/views/systemPage/system/editPrd/index.vue'),
        meta: {
          icon: 'el-icon-lock',
          code: 'update_pwd',
          title: '修改密码',
        }
      },
      {
        path: '/security/baseDept/',
        name: '部门管理',
        component: () => import(/* webpackChunkName: "department-page" */ '@/views/systemPage/system/department/index.vue'),
        meta: {
          icon: 'el-icon-office-building',
          code: 'baseDept',
          title: '部门管理',
        }
      },
      {
        path: '/security/baseSys/',
        name: '应用系统配置',
        component: () => import(/* webpackChunkName: "baseSys-page" */ '@/views/systemPage/system/baseSys/index.vue'),
        meta: { 
          icon: 'el-icon-wind-power',
          code: 'baseSys',
          title: '应用系统配置',
        }
      },
      {
        path: '/security/dictManage/',
        name: '字典管理',
        component: () => import(/* webpackChunkName: "dictManage-page" */ '@/views/systemPage/system/dictManage/index.vue'),
        meta: {
          icon: 'el-icon-bank-card',
          code: 'dict_manager',
          title: '字典管理',
        }
      },
      {
        // 路由懒加载
        path: '/security/dictManage/:id',
        component: () => import(/* webpackChunkName: "directoryDetail-page" */ '@/views/systemPage/system/directoryDetail/index.vue'),
        meta:{
          code: 'code_manager',
          activeMenu: '/security/dictManage/',
          title: '字典管理详情',
        },
        props: true
      },
      {
        path: '/security/dynamicCols/',
        name: '动态表头配置',
        component: () => import(/* webpackChunkName: "dynamicCols-page" */ '@/views/systemPage/system/dynamicCols/index.vue'),
        meta: {
          icon: 'el-icon-ship',
          code: 'dynamic_cols',
          title: '动态表头配置',
        }
      },
      {
        path: '/security/operatorOnline/',
        name: '在线用户',
        component: () => import(/* webpackChunkName: "operatorOnline-page" */ '@/views/systemPage/system/operatorOnline/index.vue'),
        meta: {
          icon: 'el-icon-sunrise',
          code: 'operatorOnline',
          title: '在线用户',
        }
      }

    ]
  },
  // 日志路由
  {
    path:"/log",
    component: () => import(/* webpackChunkName: "layouts-page" */ '@/components/layouts/index.vue'),
    meta:{
      code:"sysLog_manage"
    },
    children:[
      {
        path:"/security/operLog/",
        name:"系统操作日志",
        component: () => import(/* webpackChunkName: "permission-page" */ '@/views/systemPage/Log/systemLog/index.vue'),
        meta:{
          icon: 'el-icon-alarm-clock',
          code:"trace_query",
          title:"系统操作日志",
        }
      },
      {
        path:"/security/operLogBackup/",
        name:"备份日志记录",
        component: () => import(/* webpackChunkName: "permission-page" */ '@/views/systemPage/Log/taskLog/index.vue'),
        meta:{
          icon: 'el-icon-timer',
          code:"sysLogBack",
          title:"备份日志记录",
        }
      }
    ]
  },
  // 定时任务
  {
    path:"/timing",
    component: () => import(/* webpackChunkName: "layouts-page" */ '@/components/layouts/index.vue'),
    meta:{
      code:"bw_quartz"
    },
    children:[
      {
        // 路由懒加载
        path: '/security/taskLog/:id',
        name: '日志详情',
        component: () => import(/* webpackChunkName: "permission-page" */ '@/views/systemPage/timing/detailLog/index.vue'),
        meta:{
          code: 'task-log',
          activeMenu: '/security/timingTask/',
          title: '日志详情',
        },
        props: true
      },
      {
        path:"/security/timingTask/",
        name:"定时任务",
        component: () => import(/* webpackChunkName: "permission-page" */ '@/views/systemPage/timing/timeTask/index.vue'),
        meta:{
          icon: 'el-icon-watch',
          code:"timing-Task",
          title:"定时任务",
        }
      },
      {
        path:"/security/taskLogMain/",
        name:"执行任务日志",
        component: () => import(/* webpackChunkName: "permission-page" */ '@/views/systemPage/timing/taskLog/index.vue'),
        meta:{
          icon: 'el-icon-truck',
          code:"quartzJobLog",
          title:"执行任务日志",
        }
      }
    ]
  },
  //消息管理
  {
    path:"/information",
    component: () => import(/* webpackChunkName: "layouts-page" */ '@/components/layouts/index.vue'),
    meta:{
      code:"msgManager"
    },
    children:[
      {
        path:"/security/msg/msgTest/",
        name:"消息测试",
        component: () => import(/* webpackChunkName: "messageTest-page" */ '@/views/systemPage/messageManage/messageTest/index.vue'),
        meta:{
          icon: 'el-icon-key',
          code:"msgTest",
          title:"消息测试",
        }
      },
      {
        path:"/security/msg/msgInfo/",
        name:"消息明细",
        component: () => import(/* webpackChunkName: "messageDetail-page" */ '@/views/systemPage/messageManage/messageDetail/index.vue'),
        meta:{
          icon: 'el-icon-cloudy-and-sunny',
          code:"msgInfo",
          title:"消息明细",
        }
      },
      {
        path:"/security/msg/msgTemplate/",
        name:"消息模板",
        component: () => import(/* webpackChunkName: "messageTemplate-page" */ '@/views/systemPage/messageManage/messageTemplate/index.vue'),
        meta:{
          icon: 'el-icon-postcard',
          code:"msgTemplate",
          title:"消息模板",
        }
      },
      {
        path:"/security/msg/msgConfig/",
        name:"消息配置",
        component: () => import(/* webpackChunkName: "messageConfig-page" */ '@/views/systemPage/messageManage/messageConfig/index.vue'),
        meta:{
          icon: 'el-icon-connection',
          code:"msgConfig",
          title:"消息配置",
        }
      },
      {
        path:"/security/msg/msgExchange/",
        name:"业务编码关系",
        component: () => import(/* webpackChunkName: "bussinessCode-page" */ '@/views/systemPage/messageManage/bussinessCode/index.vue'),
        meta:{
          icon: 'el-icon-chat-dot-round',
          code:"msgExchange",
          title:"业务编码关系",
        }
      }
    ]
  },
  // 流程管理
  {
    path: 'process',
    component: () => import(/* webpackChunkName: "layouts-page" */ '@/components/layouts/index.vue'),
    meta: {
      code: "bw_flowable"
    },
    children: [
      {
        path: '/security/flowable/bwActLaunchForm/',
        name: '可发起表单流程',
        component: () => import('@/views/systemPage/process/bwActLaunchForm/index.vue'),
        meta: {
          icon: 'el-icon-refresh',
          code: 'bwActLaunchForm',
          title: '可发起表单流程'
        }
      },
      {
        path: '/security/flowable/bwActFormUser/',
        name: '表单流程权限',
        component: () => import('@/views/systemPage/process/bwActFormUser/index.vue'),
        meta: {
          icon: 'el-icon-rank',
          code: 'bwActFormUser',
          title: '表单流程权限'
        }
      },
      {
        path: '/security/flowable/bwActFormLaunch/',
        name: '我发起表单流程',
        component: () => import('@/views/systemPage/process/bwActFormLaunch/index.vue'),
        meta: {
          icon: 'el-icon-d-arrow-right',
          code: 'bwActFormLaunch',
          title: '我发起表单流程'
        }
      },
      // 流程资源管理
      {
        path: '/security/flowable/bwActResource/',
        name: '流程资源管理',
        component: () => import('@/views/systemPage/process/bwActResource/index.vue'),
        meta: {
          icon: 'el-icon-edit',
          activeMenu: '/security/flowable/bwActResource/',
          code: 'bwActResource',
          title: '流程资源管理'
        }
      },
      // 流程节点信息
      {
        path: '/security/flowable/bwActNode/',
        name: '流程节点信息',
        component: () => import('@/views/systemPage/process/bwActNode/index.vue'),
        meta: {
          icon: 'el-icon-folder-opened',
          activeMenu: '/security/flowable/bwActModule/',
          code: 'bwActNode',
          title: '流程节点信息'
        }
      },
      {
        path: '/security/flowable/bwActBusiness/',
        name: '业务数据流程',
        component: () => import('@/views/systemPage/process/bwActBusiness/index.vue'),
        meta: {
          icon: 'el-icon-folder-checked',
          code: 'bwActBusiness',
          title: '业务数据流程'
        }
      },
      {
        path: '/security/flowable/bwActModule/',
        name: '业务模块流程',
        component: () => import('@/views/systemPage/process/bwActModule/index.vue'),
        meta: {
          icon: 'el-icon-monitor',
          code: 'bwActModule',
          title: '业务模块流程'
        }
      }
    ]
  },
]



export default system