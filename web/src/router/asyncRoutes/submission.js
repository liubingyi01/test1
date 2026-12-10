/**
 * 送审资料导入 / 工程列表 动态路由（设计 01 §6.4 路由与菜单设计）
 *
 * 父路由 /submission 的 meta.code = sw_root（一级目录菜单，PARENT_ID='0'）
 * 子路由 /submission/import  -> meta.code = sw_import
 * 子路由 /submission/project -> meta.code = sw_project
 *
 * meta.code 必须与 docs/sql/04-menu.sql 的 MENU_CODE 逐字一致。
 */
const submission = [
  {
    path: '/submission',
    meta: {
      icon: 'el-icon-s-data',
      code: 'sw_root',
      title: '标准作业对比'
    },
    component: () => import(/* webpackChunkName: "layouts-page" */ '@/components/layouts/index.vue'),
    children: [
      {
        path: '/submission/import',
        name: 'SubmissionImport',
        component: () => import(/* webpackChunkName: "submission-import-page" */ '@/views/submission/import/index.vue'),
        meta: {
          icon: 'el-icon-upload2',
          code: 'sw_import',
          title: '送审资料导入'
        }
      },
      {
        path: '/submission/project',
        name: 'SubmissionProject',
        component: () => import(/* webpackChunkName: "submission-project-page" */ '@/views/submission/project/index.vue'),
        meta: {
          icon: 'el-icon-document',
          code: 'sw_project',
          title: '工程列表'
        }
      }
    ]
  }
];

export default submission;
