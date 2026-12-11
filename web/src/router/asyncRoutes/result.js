/**
 * 对比成果输出 动态路由（设计 06 §6.4 路由与菜单设计）
 *
 * 父路由 /submission 的 meta.code = sw_root（由 01 模块新建，本模块按 parentPath 挂载）
 * 子路由 /result/view/:projectId -> meta.code = sw_result（工程维度的「按工程查看」页，
 * 挂载写法与 compare.js 中 /compare/detail/:projectId 一致）
 *
 * meta.code 必须与 docs/sql/04-menu.sql 的 MENU_CODE 逐字一致。
 * 本文件只新增本模块自己的路由，不修改 asyncRoutes/index.js 既有的 ...system / ...el /
 * ...submission / ...extract / ...matchjob / ...material / ...compare 行 ——
 * 仅在汇总文件追加本文件的 import + spread 两行。
 */
const result = [
  {
    path: '/result/view/:projectId',
    name: 'ResultView',
    component: () => import(/* webpackChunkName: "result-view-page" */ '@/views/result/view/index.vue'),
    meta: {
      icon: 'el-icon-s-order',
      code: 'sw_result',
      title: '对比成果'
    }
  }
];

export default result;
