/**
 * 工程造价信息提取 动态路由（设计 02 §6.4 路由与菜单设计）
 *
 * 父路由 /submission 的 meta.code = sw_root（由 01 模块新建，本模块按 parentPath 挂载）
 * 子路由 /extract/result/:projectId -> meta.code = sw_extract
 *
 * meta.code 必须与 docs/sql/04-menu.sql 的 MENU_CODE 逐字一致。
 * 本文件只新增本模块自己的路由，不修改 asyncRoutes/index.js 既有的 ...system / ...el /
 * ...submission 三行 —— 由 01 模块（S1）独占该汇总文件的首次改动。
 */
const extract = [
  {
    path: '/extract/result/:projectId',
    name: 'ExtractResult',
    component: () => import(/* webpackChunkName: "extract-result-page" */ '@/views/extract/result/index.vue'),
    meta: {
      icon: 'el-icon-s-order',
      code: 'sw_extract',
      title: '造价信息提取'
    }
  }
];

export default extract;
