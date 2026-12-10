/**
 * 装置性材料匹配 动态路由（设计 04 §6.4 路由与菜单设计）
 *
 * 父路由 /submission 的 meta.code = sw_root（由 01 模块新建，本模块按 parentPath 挂载）
 * 子路由 /material/list/:projectId -> meta.code = sw_material
 *        /material/price            -> meta.code = sw_price
 *
 * meta.code 必须与 docs/sql/04-menu.sql 的 MENU_CODE 逐字一致。
 * 本文件只新增本模块自己的路由，不修改 asyncRoutes/index.js 既有的 ...system / ...el /
 * ...submission / ...extract 行 —— 仅在汇总文件追加本文件的 import + spread 两行。
 */
const material = [
  {
    path: '/material/list/:projectId',
    name: 'MaterialList',
    component: () => import(/* webpackChunkName: "material-list-page" */ '@/views/material/list/index.vue'),
    meta: {
      icon: 'el-icon-s-grid',
      code: 'sw_material',
      title: '装置性材料明细'
    }
  },
  {
    path: '/material/price',
    name: 'MaterialPrice',
    component: () => import(/* webpackChunkName: "material-price-page" */ '@/views/material/price/index.vue'),
    meta: {
      icon: 'el-icon-s-goods',
      code: 'sw_price',
      title: '设备材料价格库'
    }
  }
];

export default material;
