-- =====================================================================
-- 菜单 SQL（项目级固定槽位，追加型：只追加自己的菜单行）
-- 设计依据：docs/design/LARI-5/01-送审资料导入-设计.md §6.4
-- 表结构：t_base_menu（见 test/src/main/resources/META-INF/initsql/bw_test_m.sql:270-289）
-- 本段独占：业务根菜单 sw_root（PARENT_ID='0'）+ sw_import / sw_project 两行子菜单
-- 写法幂等：按 MENU_CODE 先删后插
-- =====================================================================

-- ===== 变更记录 =====
-- v1 | 2026-12-10 | LARI-13 | 新增 3 条 t_base_menu：sw_root（根）+ sw_import + sw_project（Slice S1）
-- v2 | 2026-12-10 | LARI-14 | 新增 1 条 t_base_menu：sw_extract（Slice S2）
-- v3 | 2026-12-10 | LARI-15 | 新增 3 条 t_base_menu：sw_matchjob + sw_unmatched + sw_stdjob（Slice S3）
-- v4 | 2026-12-10 | LARI-16 | 新增 2 条 t_base_menu（sw_material / sw_price，Slice S4）
-- v5 | 2026-12-10 | LARI-17 | 新增 2 条 t_base_menu（sw_compare / sw_costs，Slice S5）
-- v6 | 2026-12-10 | LARI-18 | 新增 1 条 t_base_menu：sw_result（Slice S6，对比成果输出）
-- ===================

-- 幂等清理：先删本切片负责的 3 条菜单（按 MENU_CODE，含唯一索引保护）
DELETE FROM t_base_role_menu WHERE MENU_ID IN (
    SELECT MENU_ID FROM t_base_menu WHERE MENU_CODE IN ('sw_root', 'sw_import', 'sw_project')
);
DELETE FROM t_base_menu WHERE MENU_CODE IN ('sw_import', 'sw_project', 'sw_root');

-- 1) 业务根菜单（一级目录，PARENT_ID='0'）
INSERT INTO `t_base_menu`
    (`MENU_ID`, `MENU_CODE`, `MENU_NAME`, `URL`, `MENU_ORDER`, `STATUS`, `MENU_TYPE`, `MENU_ICON`,
     `CREATE_TIME`, `DISPLAY_FLAG`, `HIERARCHY`, `UPDATE_TIME`, `ORG`, `RESOURCE_TYPE`, `CREATOR_ID`, `PARENT_ID`)
VALUES
    ('sw0000000000000000000000000000root', 'sw_root', '标准作业对比', '/submission', 900, '1', 0, 'el-icon-s-data',
     '2026-12-10', '1', '1', '2026-12-10', '10', '00', NULL, '0');

-- 2) 二级菜单：送审资料导入 / 工程列表（PARENT_ID 指向 sw_root 的 MENU_ID）
INSERT INTO `t_base_menu`
    (`MENU_ID`, `MENU_CODE`, `MENU_NAME`, `URL`, `MENU_ORDER`, `STATUS`, `MENU_TYPE`, `MENU_ICON`,
     `CREATE_TIME`, `DISPLAY_FLAG`, `HIERARCHY`, `UPDATE_TIME`, `ORG`, `RESOURCE_TYPE`, `CREATOR_ID`, `PARENT_ID`)
VALUES
    ('sw00000000000000000000000000import', 'sw_import', '送审资料导入', '/submission/import', 901, '1', 0, 'el-icon-upload2',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root'),
    ('sw00000000000000000000000000project', 'sw_project', '工程列表', '/submission/project', 902, '1', 0, 'el-icon-document',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root');

-- =====================================================================
-- LARI-14（Slice S2 工程造价信息提取）：造价信息提取菜单
-- 设计依据：docs/design/LARI-5/02-工程造价信息提取-设计.md §6.4
-- 父菜单 /submission（MENU_CODE=sw_root）由 Slice S1 创建，本段按 parentPath
-- 引用其既有 MENU_ID，不重复新建父菜单。
-- 写法幂等：按 MENU_CODE 先删后插
-- =====================================================================

-- 幂等清理：仅删本切片负责的 1 条菜单
DELETE FROM t_base_role_menu WHERE MENU_ID IN (
    SELECT MENU_ID FROM t_base_menu WHERE MENU_CODE = 'sw_extract'
);
DELETE FROM t_base_menu WHERE MENU_CODE = 'sw_extract';

-- 3) 二级菜单：造价信息提取（PARENT_ID 指向 sw_root 的 MENU_ID）
INSERT INTO `t_base_menu`
    (`MENU_ID`, `MENU_CODE`, `MENU_NAME`, `URL`, `MENU_ORDER`, `STATUS`, `MENU_TYPE`, `MENU_ICON`,
     `CREATE_TIME`, `DISPLAY_FLAG`, `HIERARCHY`, `UPDATE_TIME`, `ORG`, `RESOURCE_TYPE`, `CREATOR_ID`, `PARENT_ID`)
VALUES
    ('sw00000000000000000000000000extrt', 'sw_extract', '造价信息提取', '/extract/result/:projectId', 903, '1', 0, 'el-icon-s-order',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root');

-- =====================================================================
-- LARI-15（Slice S3 标准作业条目匹配）：三条子菜单
-- 设计依据：docs/design/LARI-5/03-标准作业条目匹配-设计.md §6.4
-- 父菜单 /submission（MENU_CODE=sw_root）由 Slice S1 创建，本段按 parentPath
-- 引用其既有 MENU_ID，不重复新建父菜单。
-- 写法幂等：按 MENU_CODE 先删后插
-- =====================================================================

-- 幂等清理：仅删本切片负责的 3 条菜单
DELETE FROM t_base_role_menu WHERE MENU_ID IN (
    SELECT MENU_ID FROM t_base_menu WHERE MENU_CODE IN ('sw_matchjob', 'sw_unmatched', 'sw_stdjob')
);
DELETE FROM t_base_menu WHERE MENU_CODE IN ('sw_matchjob', 'sw_unmatched', 'sw_stdjob');

-- 4) 二级菜单：作业匹配结果 / 未匹配清单 / 标准作业条目（PARENT_ID 指向 sw_root 的 MENU_ID）
INSERT INTO `t_base_menu`
    (`MENU_ID`, `MENU_CODE`, `MENU_NAME`, `URL`, `MENU_ORDER`, `STATUS`, `MENU_TYPE`, `MENU_ICON`,
     `CREATE_TIME`, `DISPLAY_FLAG`, `HIERARCHY`, `UPDATE_TIME`, `ORG`, `RESOURCE_TYPE`, `CREATOR_ID`, `PARENT_ID`)
VALUES
    ('sw000000000000000000000000mjreslt', 'sw_matchjob', '作业匹配结果', '/matchjob/result/:projectId', 904, '1', 0, 'el-icon-connection',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root'),
    ('sw000000000000000000000000mjunmtc', 'sw_unmatched', '未匹配清单', '/matchjob/unmatched', 905, '1', 0, 'el-icon-warning-outline',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root'),
    ('sw000000000000000000000000mjstdjb', 'sw_stdjob', '标准作业条目', '/matchjob/stdJob', 906, '1', 0, 'el-icon-tickets',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root');

-- =====================================================================
-- LARI-16（Slice S4 装置性材料匹配）：装置性材料明细 / 设备材料价格库 菜单
-- 设计依据：docs/design/LARI-5/04-装置性材料匹配-设计.md §6.4
-- 父菜单 /submission（MENU_CODE=sw_root）由 Slice S1 创建，本段按 parentPath
-- 引用其既有 MENU_ID，不重复新建父菜单。
-- 写法幂等：按 MENU_CODE 先删后插
-- =====================================================================

-- 幂等清理：仅删本切片负责的 2 条菜单
DELETE FROM t_base_role_menu WHERE MENU_ID IN (
    SELECT MENU_ID FROM t_base_menu WHERE MENU_CODE IN ('sw_material', 'sw_price')
);
DELETE FROM t_base_menu WHERE MENU_CODE IN ('sw_material', 'sw_price');

-- 5) 二级菜单：装置性材料明细 / 设备材料价格库（PARENT_ID 指向 sw_root 的 MENU_ID）
INSERT INTO `t_base_menu`
    (`MENU_ID`, `MENU_CODE`, `MENU_NAME`, `URL`, `MENU_ORDER`, `STATUS`, `MENU_TYPE`, `MENU_ICON`,
     `CREATE_TIME`, `DISPLAY_FLAG`, `HIERARCHY`, `UPDATE_TIME`, `ORG`, `RESOURCE_TYPE`, `CREATOR_ID`, `PARENT_ID`)
VALUES
    ('sw0000000000000000000000000mtrl', 'sw_material', '装置性材料明细', '/material/list/:projectId', 907, '1', 0, 'el-icon-s-grid',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root'),
    ('sw0000000000000000000000000prce', 'sw_price', '设备材料价格库', '/material/price', 908, '1', 0, 'el-icon-s-goods',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root');


-- =====================================================================
-- LARI-17（Slice S5 作业对比分析）：作业对比明细 / 成本对比汇总 菜单
-- 设计依据：docs/design/LARI-5/05-作业对比分析-设计.md §6.4
-- 父菜单 /submission（MENU_CODE=sw_root）由 Slice S1 创建，本段按 parentPath
-- 引用其既有 MENU_ID，不重复新建父菜单。
-- 写法幂等：按 MENU_CODE 先删后插
-- =====================================================================

-- 幂等清理：仅删本切片负责的 2 条菜单
DELETE FROM t_base_role_menu WHERE MENU_ID IN (
    SELECT MENU_ID FROM t_base_menu WHERE MENU_CODE IN ('sw_compare', 'sw_costs')
);
DELETE FROM t_base_menu WHERE MENU_CODE IN ('sw_compare', 'sw_costs');

-- 6) 二级菜单：作业对比明细 / 成本对比汇总（PARENT_ID 指向 sw_root 的 MENU_ID）
INSERT INTO `t_base_menu`
    (`MENU_ID`, `MENU_CODE`, `MENU_NAME`, `URL`, `MENU_ORDER`, `STATUS`, `MENU_TYPE`, `MENU_ICON`,
     `CREATE_TIME`, `DISPLAY_FLAG`, `HIERARCHY`, `UPDATE_TIME`, `ORG`, `RESOURCE_TYPE`, `CREATOR_ID`, `PARENT_ID`)
VALUES
    ('sw0000000000000000000000000cmpr', 'sw_compare', '作业对比明细', '/compare/detail/:projectId', 909, '1', 0, 'el-icon-s-marketing',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root'),
    ('sw0000000000000000000000000csum', 'sw_costs', '成本对比汇总', '/compare/summary', 910, '1', 0, 'el-icon-data-analysis',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root');


-- =====================================================================
-- LARI-18（Slice S6 对比成果输出）：对比成果 菜单
-- 设计依据：docs/design/LARI-5/06-对比成果输出-设计.md §6.4
-- 父菜单 /submission（MENU_CODE=sw_root）由 Slice S1 创建，本段按 parentPath
-- 引用其既有 MENU_ID，不重复新建父菜单。
-- 本模块只有「按工程查看成果」一个页面（含批量导出与单工程导出两个按钮），
-- 需求未要求按钮级权限（导出按钮可用性由工程状态 canExport 控制，属业务门禁），
-- 故只插 1 条二级菜单，不写 t_base_menu_button。
-- URL 与 web/src/router/asyncRoutes/result.js 的 path 逐字一致，
-- MENU_CODE 与该路由 meta.code 逐字一致（sw_result）。
-- 写法幂等：按 MENU_CODE 先删后插
-- =====================================================================

-- 幂等清理：仅删本切片负责的 1 条菜单
DELETE FROM t_base_role_menu WHERE MENU_ID IN (
    SELECT MENU_ID FROM t_base_menu WHERE MENU_CODE = 'sw_result'
);
DELETE FROM t_base_menu WHERE MENU_CODE = 'sw_result';

-- 7) 二级菜单：对比成果（PARENT_ID 指向 sw_root 的 MENU_ID）
INSERT INTO `t_base_menu`
    (`MENU_ID`, `MENU_CODE`, `MENU_NAME`, `URL`, `MENU_ORDER`, `STATUS`, `MENU_TYPE`, `MENU_ICON`,
     `CREATE_TIME`, `DISPLAY_FLAG`, `HIERARCHY`, `UPDATE_TIME`, `ORG`, `RESOURCE_TYPE`, `CREATOR_ID`, `PARENT_ID`)
VALUES
    ('sw0000000000000000000000000rslt', 'sw_result', '对比成果', '/result/view/:projectId', 911, '1', 0, 'el-icon-s-order',
     '2026-12-10', '1', '2', '2026-12-10', '10', '00', NULL, 'sw0000000000000000000000000000root');