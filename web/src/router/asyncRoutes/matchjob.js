/**
 * 标准作业条目匹配 动态路由（设计 03 §6.4 路由与菜单设计）
 *
 * 父路由 /submission 的 meta.code = sw_root（由 01 模块新建，本模块按 parentPath 挂载）
 * 子路由：
 *   /matchjob/result/:projectId -> meta.code = sw_matchjob
 *   /matchjob/unmatched         -> meta.code = sw_unmatched
 *   /matchjob/stdJob            -> meta.code = sw_stdjob
 *
 * meta.code 必须与 docs/sql/04-menu.sql 的 MENU_CODE 逐字一致。
 * 本文件只新增本模块自己的路由，不修改 asyncRoutes/index.js 既有的 ...system / ...el /
 * ...submission / ...extract 四行。
 */
const matchjob = [
  {
    path: '/matchjob/result/:projectId',
    name: 'MatchJobResult',
    component: () => import(/* webpackChunkName: "matchjob-result-page" */ '@/views/matchjob/result/index.vue'),
    meta: {
      icon: 'el-icon-connection',
      code: 'sw_matchjob',
      title: '作业匹配结果'
    }
  },
  {
    path: '/matchjob/unmatched',
    name: 'MatchJobUnmatched',
    component: () => import(/* webpackChunkName: "matchjob-unmatched-page" */ '@/views/matchjob/unmatched/index.vue'),
    meta: {
      icon: 'el-icon-warning-outline',
      code: 'sw_unmatched',
      title: '未匹配清单'
    }
  },
  {
    path: '/matchjob/stdJob',
    name: 'MatchJobStdJob',
    component: () => import(/* webpackChunkName: "matchjob-stdjob-page" */ '@/views/matchjob/stdJob/index.vue'),
    meta: {
      icon: 'el-icon-tickets',
      code: 'sw_stdjob',
      title: '标准作业条目'
    }
  }
];

export default matchjob;
