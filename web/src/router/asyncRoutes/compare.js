/**
 * 作业对比分析 动态路由（设计 05 §6.4 路由与菜单设计）
 *
 * 父路由 /submission 的 meta.code = sw_root（由 01 模块新建，本模块按 parentPath 挂载）
 * 子路由 /compare/detail/:projectId -> meta.code = sw_compare
 *        /compare/summary           -> meta.code = sw_costs
 *
 * meta.code 必须与 docs/sql/04-menu.sql 的 MENU_CODE 逐字一致。
 * 本文件只新增本模块自己的路由，不修改 asyncRoutes/index.js 既有的 ...system / ...el /
 * ...submission / ...extract / ...matchjob / ...material 行 —— 仅在汇总文件追加
 * 本文件的 import + spread 两行。
 */
const compare = [
  {
    path: '/compare/detail/:projectId',
    name: 'CompareDetail',
    component: () => import(/* webpackChunkName: "compare-detail-page" */ '@/views/compare/detail/index.vue'),
    meta: {
      icon: 'el-icon-s-marketing',
      code: 'sw_compare',
      title: '作业对比明细'
    }
  },
  {
    path: '/compare/summary',
    name: 'CompareSummary',
    component: () => import(/* webpackChunkName: "compare-summary-page" */ '@/views/compare/summary/index.vue'),
    meta: {
      icon: 'el-icon-data-analysis',
      code: 'sw_costs',
      title: '成本对比汇总'
    }
  }
];

export default compare;
