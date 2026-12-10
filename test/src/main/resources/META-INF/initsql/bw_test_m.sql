/*
 Navicat Premium Data Transfer

 Source Server         : 
 Source Server Type    : MySQL
 Source Server Version : 80021
 Source Host           : 
 Source Schema         : 

 Target Server Type    : MySQL
 Target Server Version : 80021
 File Encoding         : 65001

 Date: 17/11/2026 17:10:59
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for bw_attr_file
-- ----------------------------
DROP TABLE IF EXISTS `bw_attr_file`;
CREATE TABLE `bw_attr_file`  (
  `FD_MAIN_ID` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '父级ID',
  `FD_NAME` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '文件名称',
  `FD_SIZE` bigint NULL DEFAULT NULL COMMENT '文件大小',
  `FD_PATH` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '文件路径',
  `FD_MD5` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT 'MD5校验值（根据文件流生成唯一码）',
  `FD_TYPE` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '附件类型',
  `FD_UPLOADER_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '上传人ID',
  `FD_UPLOADER_NAME` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '上传人名称',
  `FD_UPLOAD_TIME` datetime NULL DEFAULT NULL COMMENT '上传时间',
  `FD_DESC` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '附件描述',
  `FD_SERVICE_IP` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '服务器IP',
  `SYS_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '应用系统ID',
  `FD_EXPAND1` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '扩展保留字段1',
  `FD_EXPAND2` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '扩展保留字段2',
  `FD_EXPAND3` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '扩展保留字段3',
  `FD_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'GUID',
  `ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci GENERATED ALWAYS AS (`FD_ID`) VIRTUAL COMMENT '主键' NULL,
  PRIMARY KEY (`FD_ID`) USING BTREE,
  UNIQUE INDEX `ID`(`ID` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '附件文件表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bw_attr_file
-- ----------------------------

-- ----------------------------
-- Table structure for bw_attr_preview
-- ----------------------------
DROP TABLE IF EXISTS `bw_attr_preview`;
CREATE TABLE `bw_attr_preview`  (
  `FD_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '扩展保留字段1',
  `FD_NAME` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '预览文件名称',
  `FD_SIZE` bigint NULL DEFAULT NULL COMMENT '预览文件大小',
  `FD_PATH` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '预览文件路径',
  `FD_MD5` varchar(100) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '原文件MD5校验值（根据文件流生成唯一码）',
  PRIMARY KEY (`FD_ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '附件预览文件表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bw_attr_preview
-- ----------------------------

-- ----------------------------
-- Table structure for bw_attr_sys
-- ----------------------------
DROP TABLE IF EXISTS `bw_attr_sys`;
CREATE TABLE `bw_attr_sys`  (
  `SYS_ID` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '系统ID',
  `SYS_CODE` varchar(50) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '系统编码',
  `SYS_NAME` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '系统名称',
  `SYS_SPACE` varchar(20) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '系统空间',
  PRIMARY KEY (`SYS_ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '附件系统表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bw_attr_sys
-- ----------------------------

-- ----------------------------
-- Table structure for bw_init_sql
-- ----------------------------
DROP TABLE IF EXISTS `bw_init_sql`;
CREATE TABLE `bw_init_sql`  (
  `ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '主键',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '初始化运行SQL脚本标识' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of bw_init_sql
-- ----------------------------

-- ----------------------------
-- Table structure for bw_permission
-- ----------------------------
DROP TABLE IF EXISTS `bw_permission`;
CREATE TABLE `bw_permission`  (
  `ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '主键id',
  `CODE` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '规则编码',
  `NAME` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '规则名称',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '数据权限角色' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bw_permission
-- ----------------------------

-- ----------------------------
-- Table structure for bw_role_permission
-- ----------------------------
DROP TABLE IF EXISTS `bw_role_permission`;
CREATE TABLE `bw_role_permission`  (
  `ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '主键id',
  `ROLE_CODE` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '角色code',
  `PERMISSION_CODE` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '权限code',
  `PERMISSION_NAME` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '规则名称',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '角色数据权限' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bw_role_permission
-- ----------------------------

-- ----------------------------
-- Table structure for bw_weakcode_info
-- ----------------------------
DROP TABLE IF EXISTS `bw_weakcode_info`;
CREATE TABLE `bw_weakcode_info`  (
  `ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '主键',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '初始化运行SQL脚本标识' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bw_weakcode_info
-- ----------------------------

-- ----------------------------
-- Table structure for bw_weakpwd
-- ----------------------------
DROP TABLE IF EXISTS `bw_weakpwd`;
CREATE TABLE `bw_weakpwd`  (
  `ID` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `WEAKACCOUNT` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '弱口令的数据库' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of bw_weakpwd
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_dept
-- ----------------------------
DROP TABLE IF EXISTS `t_base_dept`;
CREATE TABLE `t_base_dept`  (
  `ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'ID',
  `FD_NAME` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '单位名称',
  `FD_CODE` varchar(100) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '部门编码',
  `FD_LEVEL` varchar(2) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '层级',
  `PARENT_CODE` varchar(100) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '上级单位编码',
  `PARENT_NAME` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '上级单位名称',
  `FD_HIER` varchar(1000) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '层级ID',
  `FD_HIER_PATH` varchar(3000) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '层级路径',
  `FD_ONE` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '预留字段1',
  `FD_TWO` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '预留字段2',
  `FD_THREE` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '预留字段3',
  `FD_STATUS` varchar(2) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '状态：1-正常 2:无效',
  `FD_ORDER` int NULL DEFAULT NULL COMMENT '排序号',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '组织单位管理' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_dept
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_login_info
-- ----------------------------
DROP TABLE IF EXISTS `t_base_login_info`;
CREATE TABLE `t_base_login_info`  (
  `OPERATOR_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '用户ID',
  `FAIL_TIMES` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '失败次数',
  `LOCKED_TIME` datetime NULL DEFAULT NULL COMMENT '锁定时间',
  `LAST_LOGIN_TIME` datetime NULL DEFAULT NULL COMMENT '最后登录时间',
  `IS_UPDATE_PWD` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT '0' COMMENT '是否修改过密码 0-否 1-是',
  `PWD_MOD_TIME` datetime NULL DEFAULT NULL COMMENT '密码修改时间',
  PRIMARY KEY (`OPERATOR_ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '用户登录信息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_login_info
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_mb_auth
-- ----------------------------
DROP TABLE IF EXISTS `t_base_mb_auth`;
CREATE TABLE `t_base_mb_auth`  (
  `ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'ID',
  `FD_URL` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '权限URL',
  `FD_MAIN_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '主ID',
  `FD_TYPE` varchar(2) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '类型',
  `FD_CREATE_TIME` date NULL DEFAULT NULL COMMENT '创建时间',
  `FD_NAME` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '描述',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '菜单按钮权限' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_mb_auth
-- ----------------------------
INSERT INTO `t_base_mb_auth` VALUES ('0c755cd313e744a18cf44784e4b8c05b', '/sys/role/load.do', '19', '01', '2018-06-14', '列表数据');
INSERT INTO `t_base_mb_auth` VALUES ('0e498436994c423485439445fccca295', '/sys/log/queryListInfo.do', '6', '01', '2021-01-06', '统计分析-列表');
INSERT INTO `t_base_mb_auth` VALUES ('14c42397db064249ae831e5bbbcc581a', '/sys/dictcode/save.do', '569', '02', '2020-04-09', '保存');
INSERT INTO `t_base_mb_auth` VALUES ('1814886b5309471ea81dfcdb10fa198f', '/sys/menuBtn/delete.do', '471', '02', '2020-04-09', '菜单按钮删除');
INSERT INTO `t_base_mb_auth` VALUES ('21eb8423affd4b338173bc34e830b414', '/sys/menu/update.do', '482', '02', '2020-04-09', '更新');
INSERT INTO `t_base_mb_auth` VALUES ('2285f347c5aa4f60a49c1a08bf2da51e', '/sys/menuBtn/add.do', '471', '02', '2020-04-09', '菜单按钮添加');
INSERT INTO `t_base_mb_auth` VALUES ('28671b2a1f7b4753af949ad9f9faa6f6', '/sys/log/load.do', '6', '01', '2020-04-09', '列表查询');
INSERT INTO `t_base_mb_auth` VALUES ('291c116f5052419eb181359a8bd8ebec', '/sys/operator/update.do', '106', '02', '2018-06-14', '更新');
INSERT INTO `t_base_mb_auth` VALUES ('2e74e041aa954e7ca784cf89d203de6f', '/sys/dictinfo/load.do', '257', '01', '2018-06-14', '列表数据');
INSERT INTO `t_base_mb_auth` VALUES ('31ac4779381c440baf87d2fde01e187a', '/sys/mbAuth/save.do', '482', '02', '2020-04-09', '权限保存');
INSERT INTO `t_base_mb_auth` VALUES ('33bbc52131264c2db3e4d60c39687542', '/sys/menu/load.do', '8', '01', '2018-06-14', '列表数据');
INSERT INTO `t_base_mb_auth` VALUES ('4b05af090d754cd98c07086c8dbc2da4', '/sys/operator/bindRole.do', '913fcc6d4d884c9f9d0ec5072fc8a7c4', '02', '2020-03-31', '保存角色授权');
INSERT INTO `t_base_mb_auth` VALUES ('4d9c04ea38dc449c8f775998870c558f', '/sys/role/update.do', '82', '02', '2018-06-14', '更新');
INSERT INTO `t_base_mb_auth` VALUES ('4eb3c8e6f49548188a96ca78c7c16900', '/sys/mbAuth/load.do', '8', '01', '2020-04-09', '权限列表');
INSERT INTO `t_base_mb_auth` VALUES ('67d3e3e2f3ea452db93885793a002d6e', '/sys/operator/modifyPwd.do', '4', '01', '2018-06-15', '密码保存');
INSERT INTO `t_base_mb_auth` VALUES ('6e34d58a2cc0413688d843162f8ae351', '/sys/operator/check.do', '34aba4ad08724b659ae46db40cc2b174', '02', '2020-04-13', '重名验证');
INSERT INTO `t_base_mb_auth` VALUES ('7f26fcc1b68646a49be5a2ba39ef1819', '/sys/log/checkCap.do', '6', '01', '2021-01-06', '容量检测');
INSERT INTO `t_base_mb_auth` VALUES ('7f48a770d1dc44df90d682a6627b728e', '/sys/mbAuth/deleteBatch.do', '482', '02', '2020-04-09', '权限批量删除');
INSERT INTO `t_base_mb_auth` VALUES ('7f4d9984ddc245269b71e0cd67050bb4', '/sys/operator/downImportTemp.do', '9124f20b55df449d8b569dba9ced6925', '02', '2019-03-06', '下载模板');
INSERT INTO `t_base_mb_auth` VALUES ('82d3757f-c6ec-11f1-b638-005056a86466', '/sys/bwWeakpwd/index.do', '60b88b9927e5431f8c5a56a397c9f0d4', '01', '2026-10-13', '列表初始化');
INSERT INTO `t_base_mb_auth` VALUES ('82d424f3-c6ec-11f1-b638-005056a86466', '/sys/bwWeakpwd/load.do', '60b88b9927e5431f8c5a56a397c9f0d4', '01', '2026-10-13', '列表数据');
INSERT INTO `t_base_mb_auth` VALUES ('82d58cc6-c6ec-11f1-b638-005056a86466', '/sys/bwWeakpwd/delete.do', '82d4ddc5-c6ec-11f1-b638-005056a86466', '02', '2026-10-13', '删除');
INSERT INTO `t_base_mb_auth` VALUES ('82d6d17a-c6ec-11f1-b638-005056a86466', '/sys/bwWeakpwd/deleteBatch.do', '82d64751-c6ec-11f1-b638-005056a86466', '02', '2026-10-13', '批量删除');
INSERT INTO `t_base_mb_auth` VALUES ('82d8c62e-c6ec-11f1-b638-005056a86466', '/sys/bwWeakpwd/edit.do', '82d8290f-c6ec-11f1-b638-005056a86466', '02', '2026-10-13', '编辑');
INSERT INTO `t_base_mb_auth` VALUES ('82d955b8-c6ec-11f1-b638-005056a86466', '/sys/bwWeakpwd/update.do', '82d8290f-c6ec-11f1-b638-005056a86466', '02', '2026-10-13', '更新');
INSERT INTO `t_base_mb_auth` VALUES ('85df1ba8b8854144a95e8ced48eb38d3', '/sys/role/save.do', '509', '02', '2018-06-14', '保存');
INSERT INTO `t_base_mb_auth` VALUES ('87233736f05d43389982f8949da97521', '/sys/menu/add.do', '19', '01', '2020-03-31', '系统编码下拉获取');
INSERT INTO `t_base_mb_auth` VALUES ('9df8da418839492fab024b50711e0e69', '/sys/menuBtn/sort.do', '471', '02', '2020-04-09', '菜单按钮排序');
INSERT INTO `t_base_mb_auth` VALUES ('a23120de76504f5ea7a1980f4c34955f', '/sys/operator/downRoleImpTemp.do', '7b86a98de6a54641b80f53b42b2a8538', '02', '2020-04-09', '下载模板');
INSERT INTO `t_base_mb_auth` VALUES ('a8ddc09559024f6fa73505cfe3592728', '/sys/dept/load.do', '383', '01', '2018-06-14', '列表数据');
INSERT INTO `t_base_mb_auth` VALUES ('af671458fb884a03b42dffd86f7fef0b', '/sys/dictinfo/save.do', '498', '02', '2020-04-09', '保存');
INSERT INTO `t_base_mb_auth` VALUES ('bab9e2077026439588c9486c9ed1f01c', '/sys/menu/save.do', '487', '02', '2020-04-09', '保存');
INSERT INTO `t_base_mb_auth` VALUES ('bd4e02ce91644ba194651fb39ba64882', '/sys/menuBtn/update.do', '471', '02', '2020-04-09', '菜单按钮更新');
INSERT INTO `t_base_mb_auth` VALUES ('bde546b6-82d3-11ea-a275-005056a81674', '/sys/operatorOnline/load.do', 'bde0c0f3-82d3-11ea-a275-005056a81674', '01', '2020-04-20', '列表数据');
INSERT INTO `t_base_mb_auth` VALUES ('c2e999ed46cd46beaa0a5a2630d459a3', '/sys/dictcode/update.do', '720', '02', '2020-04-09', '详情更新');
INSERT INTO `t_base_mb_auth` VALUES ('c3456a72b1164e1f8ea7cb3aa91f2d04', '/sys/operator/save.do', '34aba4ad08724b659ae46db40cc2b174', '02', '2020-04-13', '保存');
INSERT INTO `t_base_mb_auth` VALUES ('c8a00e50467d4782be1dc5b4673693e4', '/sys/menuBtn/save.do', '471', '02', '2020-04-09', '菜单按钮保存');
INSERT INTO `t_base_mb_auth` VALUES ('c9520f21caa945f88944be17f524c1b8', '/sys/operator/saveImport.do', '9124f20b55df449d8b569dba9ced6925', '02', '2019-03-06', '保存导入');
INSERT INTO `t_base_mb_auth` VALUES ('d23cad0ba058429b88ad7b166b9e0ca6', '/sys/dept/save.do', '432', '02', '2018-06-14', '保存');
INSERT INTO `t_base_mb_auth` VALUES ('d86f8fac-72f8-11ea-a275-005056a81674', '/sys/sys/index.do', 'd868fbb2-72f8-11ea-a275-005056a81674', '01', '2020-03-31', '列表初始化');
INSERT INTO `t_base_mb_auth` VALUES ('d87050b57f014994af2eaecc86058683', '/sys/role/bind.do', '81', '02', '2018-06-14', '授权保存');
INSERT INTO `t_base_mb_auth` VALUES ('d879fc3d-72f8-11ea-a275-005056a81674', '/sys/sys/load.do', 'd868fbb2-72f8-11ea-a275-005056a81674', '01', '2020-03-31', '列表数据');
INSERT INTO `t_base_mb_auth` VALUES ('d889ee08-72f8-11ea-a275-005056a81674', '/sys/sys/save.do', 'd87e6f03-72f8-11ea-a275-005056a81674', '02', '2020-03-31', '保存');
INSERT INTO `t_base_mb_auth` VALUES ('d896cdb9-72f8-11ea-a275-005056a81674', '/sys/sys/update.do', 'd88e2868-72f8-11ea-a275-005056a81674', '02', '2020-03-31', '更新');
INSERT INTO `t_base_mb_auth` VALUES ('dbf4ba7b14eb41d9af1f5f7b5b2b11f1', '/sys/menu/treeData.do', '8', '01', '2020-04-09', '菜单树加载');
INSERT INTO `t_base_mb_auth` VALUES ('df8d5a4df9584c38be99b1b10e2173ef', '/sys/dictinfo/update.do', '499', '02', '2020-04-09', '更新');
INSERT INTO `t_base_mb_auth` VALUES ('e9d6cab332e1489e8adbf4a396a3034a', '/sys/dept/treeData.do', '383', '01', '2020-04-08', '获取部门树');
INSERT INTO `t_base_mb_auth` VALUES ('ebaa41f7ef0947f5b7da308116d8d31d', '/sys/menuBtn/edit.do', '471', '02', '2020-04-09', '菜单按钮编辑');
INSERT INTO `t_base_mb_auth` VALUES ('ef43754afd9f471dbc008dc6edb2471d', '/sys/log/queryChartInfo.do', '6', '01', '2021-01-06', '统计分析-图表');
INSERT INTO `t_base_mb_auth` VALUES ('fac7164fe4554a1d8839c70e9bb8c841', '/sys/operator/load.do', '12', '01', '2021-01-06', '列表数据');
INSERT INTO `t_base_mb_auth` VALUES ('fbdef44a1e6446cf9424d268cca217cb', '/sys/dept/update.do', '433', '02', '2018-06-14', '更新');

-- ----------------------------
-- Table structure for t_base_menu
-- ----------------------------
DROP TABLE IF EXISTS `t_base_menu`;
CREATE TABLE `t_base_menu`  (
  `MENU_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '主键',
  `MENU_CODE` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '菜单编号',
  `MENU_NAME` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '菜单名称',
  `URL` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '菜单链接地址',
  `MENU_ORDER` int NULL DEFAULT NULL COMMENT '菜单排列顺序',
  `STATUS` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '状态：1 正常 0 无效',
  `MENU_TYPE` int NULL DEFAULT NULL COMMENT '菜单类型：0 系统菜单 1 普通菜单',
  `MENU_ICON` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '菜单图标',
  `CREATE_TIME` date NULL DEFAULT NULL COMMENT '创建时间',
  `DISPLAY_FLAG` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '是否显示：默认为0 不显示 ，1为显示',
  `HIERARCHY` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '菜单层级：1：一级菜单，2：二级菜单，3 三级菜单...',
  `UPDATE_TIME` date NULL DEFAULT NULL COMMENT '最后修改时间',
  `ORG` varchar(2) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '10-系统菜单  11-国网APP',
  `RESOURCE_TYPE` varchar(10) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '资源类型',
  `CREATOR_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '创建者编号',
  `PARENT_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '父级ID',
  PRIMARY KEY (`MENU_ID`) USING BTREE,
  UNIQUE INDEX `MENU_CODE`(`MENU_CODE` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '菜单表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_menu
-- ----------------------------
INSERT INTO `t_base_menu` VALUES ('0c69c81b8b7a4ad08d4140388e2475ac', 'anfang_role', '角色管理', '/security/roleManager/roleQuery/?org=20', 10, '1', 0, '', '2020-04-08', '1', NULL, '2020-04-08', '10', '00', '100000', 'c5b823f7464c423c99d2460bf559a0b4');
INSERT INTO `t_base_menu` VALUES ('1', 'sys_manage', '系统管理', '#', 1, '1', 0, 'md-settings', '2016-03-11', '1', '1', '2016-03-11', '10', '00', NULL, '0');
INSERT INTO `t_base_menu` VALUES ('12', 'oper_query', '用户管理', '/security/operManager/operQuery/', 20, '1', 0, '', '2014-08-28', '1', '1', '2016-11-18', '10', '00', NULL, '1');
INSERT INTO `t_base_menu` VALUES ('12d2f11c8e234dce9c543785281eac3b', 'sysLogBack', '备份日志记录', '/security/operLogBackup/', 10, '1', 0, '', '2020-04-10', '1', NULL, '2020-04-10', '10', '01', '100000', '3554e79b2cef4841909b85a05f358cb3');
INSERT INTO `t_base_menu` VALUES ('19', 'role_query', '角色管理', '/security/roleManager/roleQuery/?org=10', 10, '1', 0, '', '2016-03-11', '1', NULL, '2016-03-11', '10', '00', '100000', '1');
INSERT INTO `t_base_menu` VALUES ('222e32d66ecd4813aea8cec30cb20a13', 'anfang_menu', '菜单管理', '/security/menuManage/menuQuery/?org=20', 1, '1', 0, '', '2020-04-08', '1', NULL, '2020-04-08', '10', '00', '100000', 'c5b823f7464c423c99d2460bf559a0b4');
INSERT INTO `t_base_menu` VALUES ('257', 'dict_manager', '字典管理', '/security/dictManage/', 60, '1', 0, '', '2018-04-20', '1', NULL, '2018-04-20', '10', '00', '100000', '1');
INSERT INTO `t_base_menu` VALUES ('3554e79b2cef4841909b85a05f358cb3', 'sysLog_manage', '日志管理', '#', 99, '1', 0, '', '2020-04-10', '1', NULL, '2020-04-10', '10', '01', '100000', '0');
INSERT INTO `t_base_menu` VALUES ('383', 'baseDept', '部门管理', '/security/baseDept/', 1, '1', 0, '', '2018-05-24', '1', NULL, '2018-05-24', '10', '00', '100000', '1');
INSERT INTO `t_base_menu` VALUES ('4', 'update_pwd', '个人密码修改', '/security/modifyPwd/', 30, '1', 0, '', '2016-03-11', '1', '1', '2016-03-11', '10', '00', NULL, '1');
INSERT INTO `t_base_menu` VALUES ('452', 'code_manager', '字典编码', '#', 1, '1', 0, '', '2018-06-07', '0', NULL, '2018-06-07', '10', '00', '100000', '257');
INSERT INTO `t_base_menu` VALUES ('461', 'sys_common', '系统通用', '#', 99, '1', 0, '', '2018-06-08', '0', NULL, '2018-06-08', '10', '00', '100000', '0');
INSERT INTO `t_base_menu` VALUES ('6', 'trace_query', '系统操作日志', '/security/operLog/', 1, '1', 0, '', '2016-03-11', '1', NULL, '2016-03-11', '10', '01', '100000', '3554e79b2cef4841909b85a05f358cb3');
INSERT INTO `t_base_menu` VALUES ('60b88b9927e5431f8c5a56a397c9f0d4', 'bwWeakpwd', '弱口令的数据库', '/security/weakcode/bwWeakpwd/', 50, '1', 0, '', '2026-10-13', '1', NULL, '2026-10-13', '10', '00', '100000', '1');
INSERT INTO `t_base_menu` VALUES ('8', 'menu_query', '菜单管理', '/security/menuManage/menuQuery/?org=10', 40, '1', 0, '', '2016-03-11', '1', '1', '2016-03-11', '10', '00', NULL, '1');
INSERT INTO `t_base_menu` VALUES ('a61d43500aa946e8af9c0e89f5aefa37', 'anfang_ceshi', '测试编码', '#', NULL, '1', 0, '', '2020-04-10', '1', NULL, '2020-04-10', '20', '00', '100000', '0');
INSERT INTO `t_base_menu` VALUES ('bde0c0f3-82d3-11ea-a275-005056a81674', 'operatorOnline', '在线用户', '/security/operatorOnline/', 90, '1', 0, '', '2020-04-20', '1', NULL, '2020-04-20', '10', '00', '100000', '1');
INSERT INTO `t_base_menu` VALUES ('c5b823f7464c423c99d2460bf559a0b4', 'anfang_sys', '安分物资系统管理', '#', 101, '1', 0, 'md-settings', '2020-04-08', '0', NULL, '2020-04-08', '10', '00', '100000', '0');
INSERT INTO `t_base_menu` VALUES ('d868fbb2-72f8-11ea-a275-005056a81674', 'baseSys', '应用系统配置', '/security/baseSys/', 50, '1', 0, '', '2020-03-31', '1', NULL, '2020-03-31', '10', '00', '100000', '1');

-- ----------------------------
-- Table structure for t_base_menu_button
-- ----------------------------
DROP TABLE IF EXISTS `t_base_menu_button`;
CREATE TABLE `t_base_menu_button`  (
  `B_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '按钮ID主键',
  `B_NAME` varchar(128) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '按钮名称',
  `B_CODE` varchar(100) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '按钮代码',
  `ORDER_NUM` int NULL DEFAULT NULL COMMENT '排序',
  `TYPE` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '类型1-顶部按钮  2-列表按钮',
  `F_NAME` varchar(128) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '方法名称',
  `B_CLASS` varchar(128) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '样式名',
  `STATUS` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '状态1-正常 0-隐藏',
  `B_URL` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '权限路径（跳转地址）',
  `MENU_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`B_ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '菜单按钮表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_menu_button
-- ----------------------------
INSERT INTO `t_base_menu_button` VALUES ('100', '解冻', 'sysOper_normal', 6, '1', 'thaw', 'btn-success', '1', '/sys/operator/normal.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('102', '重置密码', 'sysOper_resetPwd', 3, '1', 'restpwd', 'btn-success', '1', '/sys/operator/resetPwd.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('103', '永久注销', 'sysOper_destroy', 4, '1', 'destroy', 'btn-success', '1', '/sys/operator/destroy.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('104', '冻结', 'sysOper_frozen', 5, '1', 'lock', 'btn-success', '1', '/sys/operator/frozen.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('105', '删除', 'sysOper_del', 10, '2', 'del', 'fa-trash-o red', '1', '/sys/operator/delete.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('106', '编辑', 'sysOper_edit', 8, '2', 'edit', 'fa-edit blue', '1', '/sys/operator/edit.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('10b60b6a158c48ac9595a3a5285afca9', '容量上限设置', 'capacityUpperLimit', 1, '1', 'capacityUpperLimit', 'b', '1', '', '6');
INSERT INTO `t_base_menu_button` VALUES ('161', '导出', 'log_excel', 1, '1', 'exp', 'btn-success', '1', '/sys/log/excel.do', '6');
INSERT INTO `t_base_menu_button` VALUES ('21', '批量删除', 'sysOper_deleteBatch', 2, '1', 'batchDel', 'btn-success', '1', '/sys/operator/deleteBatch.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('34aba4ad08724b659ae46db40cc2b174', '新增', 'sysOper_add', 1, '1', 'oper_add', 'btn-success', '1', '/sys/operator/add.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('3e916683d73f49669f934525528d2e9c', '统计分析', 'log_calcAnalysis', 1, '1', 'calcAnalysis', 'btn-success', '1', '/sys/log/queryChartInfo.do', '6');
INSERT INTO `t_base_menu_button` VALUES ('432', '新增', 'sysDept_add', 1, '1', 'baseDept_add', 'btn-success', '1', '/sys/dept/add.do', '383');
INSERT INTO `t_base_menu_button` VALUES ('433', '编辑', 'sysDept_edit', 2, '2', 'baseDept_edit', 'fa-edit blue', '1', '/sys/dept/edit.do', '383');
INSERT INTO `t_base_menu_button` VALUES ('436', '删除', 'sysDept_del', 3, '2', 'baseDept_del', 'fa-trash-o red', '1', '/sys/dept/delete.do', '383');
INSERT INTO `t_base_menu_button` VALUES ('471', '子按钮管理', 'sysMenu_btn', 5, '2', 'addBtn', 'fa-cog blue', '1', '/sys/menuBtn/load.do', '8');
INSERT INTO `t_base_menu_button` VALUES ('482', '编辑', 'sysMenu_edit', 6, '2', 'edit', 'fa-edit blue', '1', '/sys/menu/edit.do', '8');
INSERT INTO `t_base_menu_button` VALUES ('483', '删除', 'sysMenu_del', 7, '2', 'del', 'fa-trash-o red', '1', '/sys/menu/delete.do', '8');
INSERT INTO `t_base_menu_button` VALUES ('486', '导入', 'sysMenu_import', 2, '1', 'import', 'fileupload', '0', '', '8');
INSERT INTO `t_base_menu_button` VALUES ('487', '新增菜单', 'sysMenu_add', 1, '1', 'addRoot', 'btn-success', '1', '/sys/menu/add.do', '8');
INSERT INTO `t_base_menu_button` VALUES ('498', '新增字典', 'dictInfo_add', 1, '1', 'addDict', 'btn-success', '1', '/sys/dictinfo/add.do', '257');
INSERT INTO `t_base_menu_button` VALUES ('499', '编辑', 'dictInfo_edit', 1, '2', 'editDict', 'fa-edit blue', '1', '/sys/dictinfo/edit.do', '257');
INSERT INTO `t_base_menu_button` VALUES ('500', '删除', 'dictInfo_delete', 1, '2', 'deleteDict', 'fa-trash-o red', '1', '/sys/dictinfo/delete.do', '257');
INSERT INTO `t_base_menu_button` VALUES ('509', '新增', 'sysRole_add', 1, '1', 'role_add', 'btn-success', '1', '/sys/role/add.do', '19');
INSERT INTO `t_base_menu_button` VALUES ('568', '查看字典数据', 'dictCode_load', 1, '2', 'loadDict', 'fa-sign-in blue', '1', '/sys/dictcode/load.do', '257');
INSERT INTO `t_base_menu_button` VALUES ('569', '新增', 'dictCode_add', 1, '1', 'addCode', 'btn-success', '1', '/sys/dictcode/add.do', '452');
INSERT INTO `t_base_menu_button` VALUES ('570', '返回', 'dictCode_back', 2, '1', 'back', 'btn-success', '1', NULL, '452');
INSERT INTO `t_base_menu_button` VALUES ('572', '删除', 'dictCode_delete', 4, '2', 'deleteCode', 'fa-trash-o red', '1', '/sys/dictcode/delete.do', '452');
INSERT INTO `t_base_menu_button` VALUES ('5d6ad2ee575a47e39ee39c75d4cc55cf', '绑定角色', 'batchBindRole', 1, '1', 'batchBindRole', 'btn-success', '1', '/sys/operator/operRoleBatch.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('720', '编辑', 'dictCode_edit', 3, '2', 'editCode', 'fa-edit blue', '1', '/sys/dictcode/edit.do', '452');
INSERT INTO `t_base_menu_button` VALUES ('77c713692ed74090a32742c644b701aa', '清除', 'logBack_clean', 1, '1', 'cleanBackup', 'btn-success', '1', '/sys/logBack/clean.do', '12d2f11c8e234dce9c543785281eac3b');
INSERT INTO `t_base_menu_button` VALUES ('7b86a98de6a54641b80f53b42b2a8538', '导入', 'sysOper_import', 1, '1', 'importRole', 'btn-success', '0', '/sys/operator/saveRoleImport.do', '19');
INSERT INTO `t_base_menu_button` VALUES ('81', '授权', 'sysRole_auth', 1, '2', 'auth', 'fa-cog blue', '1', '/sys/role/menuBtn.do', '19');
INSERT INTO `t_base_menu_button` VALUES ('82', '编辑', 'sysRole_edit', 2, '2', 'update', 'fa-edit blue', '1', '/sys/role/edit.do', '19');
INSERT INTO `t_base_menu_button` VALUES ('82d4ddc5-c6ec-11f1-b638-005056a86466', '删除', 'bwWeakpwd_del', 1, '2', 'bwWeakpwd_del', 'fa-trash-o red', '1', '', '60b88b9927e5431f8c5a56a397c9f0d4');
INSERT INTO `t_base_menu_button` VALUES ('82d64751-c6ec-11f1-b638-005056a86466', '批量删除', 'bwWeakpwd_delBatch', 1, '1', 'bwWeakpwd_delBatch', 'btn-danger', '1', '', '60b88b9927e5431f8c5a56a397c9f0d4');
INSERT INTO `t_base_menu_button` VALUES ('82d7776c-c6ec-11f1-b638-005056a86466', '添加', 'bwWeakpwd_add', 1, '1', 'bwWeakpwd_add', 'btn-success', '1', 'security/weakcode/bwWeakpwd/addForm.html', '60b88b9927e5431f8c5a56a397c9f0d4');
INSERT INTO `t_base_menu_button` VALUES ('82d8290f-c6ec-11f1-b638-005056a86466', '编辑', 'bwWeakpwd_edit', 1, '2', 'bwWeakpwd_edit', 'fa-edit blue', '1', 'security/weakcode/bwWeakpwd/editForm.html', '60b88b9927e5431f8c5a56a397c9f0d4');
INSERT INTO `t_base_menu_button` VALUES ('83', '删除', 'sysRole_del', 3, '2', 'del', 'fa-trash-o red', '1', '/sys/role/del.do', '19');
INSERT INTO `t_base_menu_button` VALUES ('9124f20b55df449d8b569dba9ced6925', '导入', 'sysOper_import', 7, '1', 'operator_toImport', 'btn-success', '1', '', '12');
INSERT INTO `t_base_menu_button` VALUES ('913fcc6d4d884c9f9d0ec5072fc8a7c4', '绑定角色', 'sysOper_operRole', 9, '2', 'bindRole', 'fa-edit blue', '1', '/sys/operator/operRole.do', '12');
INSERT INTO `t_base_menu_button` VALUES ('bdec1a50-82d3-11ea-a275-005056a81674', '强退', 'operatorOnline_forceLogout', 1, '2', 'operatorOnline_forceLogout', 'fa-trash-o red', '1', '/sys/operatorOnline/forceLogout.do', 'bde0c0f3-82d3-11ea-a275-005056a81674');
INSERT INTO `t_base_menu_button` VALUES ('c154225781894fa394629a9b9b2a4b92', '注销令牌', 'operatorOnline_abandon', 2, '2', 'operatorOnline_abandon', 'fa-trash-0 red', '1', '/sys/operatorOnline/abandon.do', 'bde0c0f3-82d3-11ea-a275-005056a81674');
INSERT INTO `t_base_menu_button` VALUES ('d87e6f03-72f8-11ea-a275-005056a81674', '新增', 'sysSys_add', 1, '1', 'baseSys_add', 'btn-success', '1', '/sys/sys/add.do', 'd868fbb2-72f8-11ea-a275-005056a81674');
INSERT INTO `t_base_menu_button` VALUES ('d88e2868-72f8-11ea-a275-005056a81674', '编辑', 'sysSys_edit', 1, '2', 'baseSys_edit', 'fa-edit blue', '1', '/sys/sys/edit.do', 'd868fbb2-72f8-11ea-a275-005056a81674');
INSERT INTO `t_base_menu_button` VALUES ('d89b1ea7-72f8-11ea-a275-005056a81674', '删除', 'sysSys_del', 2, '2', 'baseSys_del', 'fa-trash-o red', '1', '/sys/sys/delete.do', 'd868fbb2-72f8-11ea-a275-005056a81674');
INSERT INTO `t_base_menu_button` VALUES ('ed7c25007649468785e439bf8b40eecc', '备份', 'log_backup', 2, '1', 'backup', 'btn-success', '1', '/sys/log/backup.do', '6');

-- ----------------------------
-- Table structure for t_base_oper_extracheck
-- ----------------------------
DROP TABLE IF EXISTS `t_base_oper_extracheck`;
CREATE TABLE `t_base_oper_extracheck`  (
  `ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '主键',
  `MAINID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '主id',
  `RECORDTYPE` char(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '记录类型 【0-用户校验规则】',
  `IPLIM` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT 'IP限制',
  `TIMELIM` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '时段限制',
  `PERIOD` varchar(20) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '有效月数',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '校验规则拓展表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_oper_extracheck
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_oper_role
-- ----------------------------
DROP TABLE IF EXISTS `t_base_oper_role`;
CREATE TABLE `t_base_oper_role`  (
  `OPERATOR_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '用户ID',
  `ROLE_CODE` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '角色编码',
  `OPER_ROLE_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '主键',
  `ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci GENERATED ALWAYS AS (`OPER_ROLE_ID`) VIRTUAL COMMENT '主键' NULL,
  PRIMARY KEY (`OPER_ROLE_ID`) USING BTREE,
  UNIQUE INDEX `ID`(`ID` ASC) USING BTREE,
  INDEX `AutoIndex_t_base_oper_role_OperatorId`(`OPERATOR_ID` ASC) USING BTREE COMMENT '自动创建索引！'
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户角色' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_oper_role
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_operate_log
-- ----------------------------
DROP TABLE IF EXISTS `t_base_operate_log`;
CREATE TABLE `t_base_operate_log`  (
  `ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'ID',
  `MODULE_CODE` varchar(60) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '操作编码',
  `MODULE_NAME` varchar(60) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '操作名称',
  `OPERATOR_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '用户ID',
  `OPERATOR_NAME` varchar(60) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '用户姓名',
  `REQ_URL` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '请求地址',
  `OPERATOR_TIME` datetime NULL DEFAULT NULL COMMENT '操作时间',
  `REQ_DESC` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '详细描述',
  `REQ_PARAM` longtext CHARACTER SET utf8 COLLATE utf8_general_ci NULL COMMENT '请求参数',
  `REQ_IP` varchar(100) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '请求IP',
  `SYS_CODE` varchar(2) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '系统编码',
  `REQ_FLAG` char(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '请求结果',
  `EVENT_TYPE` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '事件分类',
  `RISK_LEVEL` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '风险等级',
  `FUN_NAME` varchar(500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '功能名称',
  `ERROR_MSG` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '错误信息',
  PRIMARY KEY (`ID`) USING BTREE,
  INDEX `OPERATOR_TIME_INDEX`(`OPERATOR_TIME` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '用户操作日志' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_operate_log
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_operate_log_back
-- ----------------------------
DROP TABLE IF EXISTS `t_base_operate_log_back`;
CREATE TABLE `t_base_operate_log_back`  (
  `ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'ID',
  `MODULE_CODE` varchar(60) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '操作编码',
  `MODULE_NAME` varchar(60) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '操作名称',
  `OPERATOR_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '用户ID',
  `OPERATOR_NAME` varchar(60) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '用户姓名',
  `REQ_URL` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '请求地址',
  `OPERATOR_TIME` datetime NULL DEFAULT NULL COMMENT '操作时间',
  `REQ_DESC` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '详细描述',
  `REQ_PARAM` longtext CHARACTER SET utf8 COLLATE utf8_general_ci NULL COMMENT '请求参数',
  `REQ_IP` varchar(100) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '请求IP',
  `SYS_CODE` varchar(2) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '系统编码',
  `REQ_FLAG` char(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '请求结果',
  `EVENT_TYPE` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '事件分类',
  `RISK_LEVEL` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '风险等级',
  `FUN_NAME` varchar(500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '功能名称',
  `ERROR_MSG` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '错误信息',
  PRIMARY KEY (`ID`) USING BTREE,
  INDEX `OPERATOR_BACK_TIME_INDEX`(`OPERATOR_TIME` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '用户操作日志' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_operate_log_back
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_operator
-- ----------------------------
DROP TABLE IF EXISTS `t_base_operator`;
CREATE TABLE `t_base_operator`  (
  `OPERATOR_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '运营员编号',
  `ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci GENERATED ALWAYS AS (`OPERATOR_ID`) VIRTUAL COMMENT '主键' NULL,
  `LOGIN_NAME` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '运营员登录名',
  `PASSWORD` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '登录密码',
  `OPERATOR_NAME` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '姓名',
  `STATUS` varchar(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '状态',
  `DEPT_CODE` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '部门编码',
  `OPERATOR_LEVEL` int NULL DEFAULT NULL COMMENT '用户等级',
  `CREATE_TIME` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `PHONE_NUMBER` bigint NULL DEFAULT NULL COMMENT '手机号码',
  `EMAIL` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '邮箱',
  `LOGIN_ERROR_COUNT` int NULL DEFAULT NULL COMMENT '登录失败次数',
  `LOCKED_TIME` datetime NULL DEFAULT NULL COMMENT '锁定时间',
  `DEPT` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '部门名称',
  `POSITION` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '位置',
  `LOGIN_STATUS` varchar(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '登录状态',
  `MAC` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT 'MAC地址',
  `ORG_ARRAY` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '所属系统集合',
  `P_ZONE_CODE` varchar(6) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT 'PzoneCode',
  `FD_HIER` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '层级ID',
  `FD_ONE` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '扩展字段1',
  `FD_TWO` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '扩展字段2',
  `FD_THREE` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '扩展字段3',
  `CREATOR_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '创建者编号',
  PRIMARY KEY (`OPERATOR_ID`) USING BTREE,
  UNIQUE INDEX `INDEX_OPERATOR_LOGIN`(`LOGIN_NAME` ASC) USING BTREE COMMENT 'null',
  UNIQUE INDEX `ID`(`ID` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '操作员信息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_operator
-- ----------------------------
INSERT INTO `t_base_operator` VALUES ('100000', DEFAULT, 'authManager', 'b854e1e126c5320a6c4f27518f9a365c53e85b0e', '权限管理员', '1', NULL, 1, '2020-01-01 00:00:00', NULL, NULL, 0, NULL, NULL, '100000', '0', NULL, NULL, NULL, 'x100000x', NULL, NULL, NULL, '100000');

-- ----------------------------
-- Table structure for t_base_operator_online
-- ----------------------------
DROP TABLE IF EXISTS `t_base_operator_online`;
CREATE TABLE `t_base_operator_online`  (
  `ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '编码',
  `FD_TOKEN_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '会话ID',
  `FD_OPERATOR_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户ID',
  `FD_OPERATOR_NAME` varchar(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '用户姓名',
  `FD_IP` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '登录IP',
  `FD_PLACE` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '登录地址',
  `FD_BROWSER` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '浏览器',
  `FD_OS` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作系统',
  `FD_LOGIN_TIME` datetime NULL DEFAULT NULL COMMENT '登录时间',
  `FD_LAST_TIME` datetime NULL DEFAULT NULL COMMENT '最后访问时间',
  `FD_STATUS` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '在线状态',
  `FD_LOGIN_METHOD` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '登录方式',
  `FD_TOKEN_STATUS` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '令牌状态',
  `FD_REFRESH_TOKEN` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '令牌ID',
  `FD_EXPIRE_TIME` datetime NULL DEFAULT NULL COMMENT '令牌过期时间',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '在线用户' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_operator_online
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_password
-- ----------------------------
DROP TABLE IF EXISTS `t_base_password`;
CREATE TABLE `t_base_password`  (
  `ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'ID',
  `OPERATOR_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '用户ID',
  `PASSWORD` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '密码',
  `SIGN` varchar(10) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '标识(0,1默认为0.0是激活状态)',
  `CREATOR_ID` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '创建者编号',
  `CREATED_TIME` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `UPDATED_TIME` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '密码表 ' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_password
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_role
-- ----------------------------
DROP TABLE IF EXISTS `t_base_role`;
CREATE TABLE `t_base_role`  (
  `ROLE_ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '主键',
  `ID` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci GENERATED ALWAYS AS (`ROLE_ID`) VIRTUAL COMMENT '主键' NULL,
  `ROLE_NAME` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '角色名称',
  `STATUS` varchar(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '状态1有效0无效',
  `CREATE_TIME` date NULL DEFAULT NULL COMMENT '创建时间',
  `ROLE_CODE` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '角色编号',
  `ORG` varchar(2) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '10系统管理11国网APP',
  `DESCRIPTION` varchar(800) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '描述',
  PRIMARY KEY (`ROLE_ID`) USING BTREE,
  UNIQUE INDEX `ID`(`ID` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '基本角色' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_role
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_role_menu
-- ----------------------------
DROP TABLE IF EXISTS `t_base_role_menu`;
CREATE TABLE `t_base_role_menu`  (
  `ROLE_MENU_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '主键',
  `MENU_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '菜单编号',
  `ROLE_ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '角色编号',
  `BTN_ID_ARRAY` longtext CHARACTER SET utf8 COLLATE utf8_general_ci NULL COMMENT '按钮ID',
  `CREATE_TIME` date NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`ROLE_MENU_ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '角色菜单' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_role_menu
-- ----------------------------

-- ----------------------------
-- Table structure for t_base_sys
-- ----------------------------
DROP TABLE IF EXISTS `t_base_sys`;
CREATE TABLE `t_base_sys`  (
  `ID` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '编码',
  `FD_NAME` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '名称',
  `FD_URL` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '首页地址',
  `FD_DESC` varchar(500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '描述',
  PRIMARY KEY (`ID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '系统信息' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_base_sys
-- ----------------------------
INSERT INTO `t_base_sys` VALUES ('10', '管理中心', '#', '系统后台管理中心');
INSERT INTO `t_base_sys` VALUES ('20', '主项目', 'http://test.bw.com/qd/', '');

-- ----------------------------
-- Table structure for t_dict_code
-- ----------------------------
DROP TABLE IF EXISTS `t_dict_code`;
CREATE TABLE `t_dict_code`  (
  `code_id` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT 'ID',
  `dict_id` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '字典类型',
  `code_value` varchar(50) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '值',
  `code_desc` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '名称',
  `priority` int NULL DEFAULT NULL COMMENT '排序号',
  `parent_value` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '父值，用于级联;a;b;',
  `children_text` varchar(1500) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '子集描述',
  `code_key` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT 'KEY',
  PRIMARY KEY (`code_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '数据字典明细' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_dict_code
-- ----------------------------
INSERT INTO `t_dict_code` VALUES ('d64acbedab644694ab19788dcea9d49c', '1e6d24430e214dc08bc427db105405af', '1', '日志容量', NULL, '', NULL, 'catacitySize');

-- ----------------------------
-- Table structure for t_dict_info
-- ----------------------------
DROP TABLE IF EXISTS `t_dict_info`;
CREATE TABLE `t_dict_info`  (
  `dict_id` varchar(40) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '明细编号',
  `dict_eng` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '英文名',
  `dict_chn` varchar(32) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '中文名',
  `dict_status` varchar(1) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '状态',
  `remark` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`dict_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_dict_info
-- ----------------------------
INSERT INTO `t_dict_info` VALUES ('1e6d24430e214dc08bc427db105405af', 'operLogCatacity', '日志容量', '1', '操作日志容量设置');

-- ----------------------------
-- Table structure for t_expand_mutexgroup
-- ----------------------------
DROP TABLE IF EXISTS `t_expand_mutexgroup`;
CREATE TABLE `t_expand_mutexgroup`  (
  `GROUPID` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '主键',
  `ROLEID` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '角色ID',
  `MUTEXROLEID` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '角色互斥ID',
  PRIMARY KEY (`GROUPID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '角色互斥组' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_expand_mutexgroup
-- ----------------------------

-- ----------------------------
-- Table structure for t_expand_mutexrole
-- ----------------------------
DROP TABLE IF EXISTS `t_expand_mutexrole`;
CREATE TABLE `t_expand_mutexrole`  (
  `MUTEXROLEID` varchar(200) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL COMMENT '互斥角色ID',
  `ISVALID` varchar(10) CHARACTER SET utf8 COLLATE utf8_general_ci NULL DEFAULT NULL COMMENT '是否生效',
  `CREATETIME` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`MUTEXROLEID`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8 COLLATE = utf8_general_ci COMMENT = '互斥角色' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of t_expand_mutexrole
-- ----------------------------

SET FOREIGN_KEY_CHECKS = 1;
