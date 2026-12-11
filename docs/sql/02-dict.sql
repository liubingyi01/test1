-- =====================================================================
-- 数据字典初始化 SQL（项目级固定槽位，追加型）
-- 设计依据：docs/design/LARI-5/01-送审资料导入-设计.md §4.3
-- 只写入 t_dict_info / t_dict_code；写法幂等（先按 dict_eng 删后插）
-- =====================================================================

-- ===== 变更记录 =====
-- v1 | 2026-12-10 | LARI-13 | 新增 SW_IMPORT_TYPE / SW_BATCH_STATUS / SW_COST_FILE_TYPE / SW_PROJECT_STATUS / SW_FILE_TYPE 五个字典（Slice S1）
-- v2 | 2026-12-10 | LARI-14 | 新增 SW_QUOTA_SOURCE 一个字典（Slice S2）
-- v3 | 2026-12-10 | LARI-15 | 新增 SW_MATCH_SOURCE / SW_MATCH_STATUS 两个字典（Slice S3）
-- v4 | 2026-12-10 | LARI-16 | 新增 SW_MATERIAL_MATCH_STATUS / SW_PRICE_TYPE / SW_MATCH_LEVEL 三个字典（Slice S4）
-- v5 | 2026-12-10 | LARI-17 | 新增 SW_DIFF_FLAG / SW_DIFF_DIMENSION / SW_COST_SUMMARY_TYPE 三个字典（Slice S5）
-- ===================

-- 幂等清理：按 dict_eng 先删既有同名字典（含码值），保证本段可重复执行
DELETE FROM t_dict_code WHERE dict_id IN (
    SELECT dict_id FROM t_dict_info
    WHERE dict_eng IN ('SW_IMPORT_TYPE', 'SW_BATCH_STATUS', 'SW_COST_FILE_TYPE', 'SW_PROJECT_STATUS', 'SW_FILE_TYPE')
);
DELETE FROM t_dict_info
WHERE dict_eng IN ('SW_IMPORT_TYPE', 'SW_BATCH_STATUS', 'SW_COST_FILE_TYPE', 'SW_PROJECT_STATUS', 'SW_FILE_TYPE');

-- 1) 导入类型
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000imt', 'SW_IMPORT_TYPE', '送审导入类型', '1', '送审资料导入：批量/单工程');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000imt1', 'sw0000000000000000000000000000imt', 'BATCH',  '批量导入', 'SW_IMPORT_TYPE', 1, NULL, NULL),
 ('sw00000000000000000000000000imt2', 'sw0000000000000000000000000000imt', 'SINGLE', '单工程导入','SW_IMPORT_TYPE', 2, NULL, NULL);

-- 2) 批次状态
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000bst', 'SW_BATCH_STATUS', '导入批次状态', '1', '送审资料导入批次状态');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000bst1', 'sw0000000000000000000000000000bst', 'RUNNING', '处理中',     'SW_BATCH_STATUS', 1, NULL, NULL),
 ('sw00000000000000000000000000bst2', 'sw0000000000000000000000000000bst', 'SUCCESS', '成功',       'SW_BATCH_STATUS', 2, NULL, NULL),
 ('sw00000000000000000000000000bst3', 'sw0000000000000000000000000000bst', 'PARTIAL', '部分成功',   'SW_BATCH_STATUS', 3, NULL, NULL),
 ('sw00000000000000000000000000bst4', 'sw0000000000000000000000000000bst', 'FAILED',  '失败',       'SW_BATCH_STATUS', 4, NULL, NULL);

-- 3) 造价文件类型
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000cft', 'SW_COST_FILE_TYPE', '造价文件类型', '1', '送审资料导入：估算/概算/结算');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000cft1', 'sw0000000000000000000000000000cft', 'BUDGET',     '概算', 'SW_COST_FILE_TYPE', 1, NULL, NULL),
 ('sw00000000000000000000000000cft2', 'sw0000000000000000000000000000cft', 'SETTLEMENT', '结算', 'SW_COST_FILE_TYPE', 2, NULL, NULL),
 ('sw00000000000000000000000000cft3', 'sw0000000000000000000000000000cft', 'ESTIMATE',   '估算', 'SW_COST_FILE_TYPE', 3, NULL, NULL);

-- 4) 工程处理状态
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000pst', 'SW_PROJECT_STATUS', '工程处理状态', '1', '送审工程处理状态');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000pst1', 'sw0000000000000000000000000000pst', 'PENDING', '待处理', 'SW_PROJECT_STATUS', 1, NULL, NULL),
 ('sw00000000000000000000000000pst2', 'sw0000000000000000000000000000pst', 'RUNNING', '处理中', 'SW_PROJECT_STATUS', 2, NULL, NULL),
 ('sw00000000000000000000000000pst3', 'sw0000000000000000000000000000pst', 'DONE',    '已完成', 'SW_PROJECT_STATUS', 3, NULL, NULL),
 ('sw00000000000000000000000000pst4', 'sw0000000000000000000000000000pst', 'FAILED',  '失败',   'SW_PROJECT_STATUS', 4, NULL, NULL);

-- 5) 送审文件类型
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000ftp', 'SW_FILE_TYPE', '送审文件类型', '1', '送审资料导入：文件类型识别结果');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000ftx1', 'sw0000000000000000000000000000ftp', 'ESTIMATE',    '估算书',         'SW_FILE_TYPE', 1, NULL, NULL),
 ('sw00000000000000000000000000ftx2', 'sw0000000000000000000000000000ftp', 'BUDGET',      '概算书',         'SW_FILE_TYPE', 2, NULL, NULL),
 ('sw00000000000000000000000000ftx3', 'sw0000000000000000000000000000ftp', 'SETTLEMENT',  '结算书',         'SW_FILE_TYPE', 3, NULL, NULL),
 ('sw00000000000000000000000000ftx4', 'sw0000000000000000000000000000ftp', 'PROPOSAL',    '项目建议书',     'SW_FILE_TYPE', 4, NULL, NULL),
 ('sw00000000000000000000000000ftx5', 'sw0000000000000000000000000000ftp', 'FEASIBILITY', '可行性研究报告', 'SW_FILE_TYPE', 5, NULL, NULL),
 ('sw00000000000000000000000000ftx6', 'sw0000000000000000000000000000ftp', 'OTHER',       '其他/未识别',    'SW_FILE_TYPE', 6, NULL, NULL);

-- ============================================================
-- LARI-14（Slice S2 工程造价信息提取）：定额来源表字典
--
-- 幂等清理：按 dict_eng 先删既有同名字典（含码值），保证本段可重复执行
-- 说明：本切片只新增 SW_QUOTA_SOURCE 一个字典；SW_FILE_TYPE / SW_PROJECT_STATUS /
--       SW_COST_FILE_TYPE 复用 Slice S1 已定义内容，不在此重复 INSERT。
-- ============================================================
DELETE FROM t_dict_code WHERE dict_id IN (
    SELECT dict_id FROM t_dict_info WHERE dict_eng = 'SW_QUOTA_SOURCE'
);
DELETE FROM t_dict_info WHERE dict_eng = 'SW_QUOTA_SOURCE';

-- 6) 定额来源表
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000qsc', 'SW_QUOTA_SOURCE', '定额来源表', '1', '工程造价信息提取：定额行来源表');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000qsc1', 'sw0000000000000000000000000000qsc', 'TABLE_3A', '设备检修单位工程估算表（表三甲）', 'SW_QUOTA_SOURCE', 1, NULL, NULL),
 ('sw00000000000000000000000000qsc2', 'sw0000000000000000000000000000qsc', 'TABLE_3B', '建筑修缮单位工程估算表（表三乙）', 'SW_QUOTA_SOURCE', 2, NULL, NULL);
-- ============================================================
-- LARI-15（Slice S3 标准作业条目匹配）：作业匹配两个字典（设计 03 §4.3）
--
-- 幂等清理：按 dict_eng 先删既有同名字典（含码值），保证本段可重复执行
-- 本段只追加，不改写 S1/S2 段落
-- ============================================================
DELETE FROM t_dict_code WHERE dict_id IN (
    SELECT dict_id FROM t_dict_info WHERE dict_eng IN ('SW_MATCH_SOURCE', 'SW_MATCH_STATUS')
);
DELETE FROM t_dict_info WHERE dict_eng IN ('SW_MATCH_SOURCE', 'SW_MATCH_STATUS');

-- 7) 匹配来源类型（设计 03 §4.3 第 1 项）
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000msc', 'SW_MATCH_SOURCE', '匹配来源类型', '1', '作业匹配：定额条目/技术实施方案');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000msc1', 'sw0000000000000000000000000000msc', 'QUOTA',    '定额条目',     'SW_MATCH_SOURCE', 1, NULL, NULL),
 ('sw00000000000000000000000000msc2', 'sw0000000000000000000000000000msc', 'PROPOSAL', '技术实施方案', 'SW_MATCH_SOURCE', 2, NULL, NULL);

-- 8) 作业匹配结果（设计 03 §4.3 第 2 项；对齐需求 00-全局.md §5「作业匹配结果」字典）
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000mst', 'SW_MATCH_STATUS', '作业匹配结果', '1', '作业匹配：已匹配/未匹配');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000mst1', 'sw0000000000000000000000000000mst', 'MATCHED',   '已匹配', 'SW_MATCH_STATUS', 1, NULL, NULL),
 ('sw00000000000000000000000000mst2', 'sw0000000000000000000000000000mst', 'UNMATCHED', '未匹配', 'SW_MATCH_STATUS', 2, NULL, NULL);


-- ============================================================
-- LARI-16（Slice S4 装置性材料匹配）：材料匹配相关字典
--
-- 幂等清理：按 dict_eng 先删既有同名字典（含码值），保证本段可重复执行
-- 说明：本切片只新增 SW_MATERIAL_MATCH_STATUS / SW_PRICE_TYPE / SW_MATCH_LEVEL 三个字典；
--       SW_QUOTA_SOURCE 复用 Slice S2 已定义内容，不在此重复 INSERT。
-- ============================================================
DELETE FROM t_dict_code WHERE dict_id IN (
    SELECT dict_id FROM t_dict_info
    WHERE dict_eng IN ('SW_MATERIAL_MATCH_STATUS', 'SW_PRICE_TYPE', 'SW_MATCH_LEVEL')
);
DELETE FROM t_dict_info
WHERE dict_eng IN ('SW_MATERIAL_MATCH_STATUS', 'SW_PRICE_TYPE', 'SW_MATCH_LEVEL');

-- 7) 材料匹配状态
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000mms', 'SW_MATERIAL_MATCH_STATUS', '材料匹配状态', '1', '装置性材料匹配：已匹配/未匹配');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000mms1', 'sw0000000000000000000000000000mms', 'MATCHED',   '已匹配', 'SW_MATERIAL_MATCH_STATUS', 1, NULL, NULL),
 ('sw00000000000000000000000000mms2', 'sw0000000000000000000000000000mms', 'UNMATCHED', '未匹配', 'SW_MATERIAL_MATCH_STATUS', 2, NULL, NULL);

-- 8) 价格口径
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000prt', 'SW_PRICE_TYPE', '价格口径', '1', '材料价格：含税/不含税');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000prt1', 'sw0000000000000000000000000000prt', 'TAX_IN', '含税',   'SW_PRICE_TYPE', 1, NULL, NULL),
 ('sw00000000000000000000000000prt2', 'sw0000000000000000000000000000prt', 'TAX_EX', '不含税', 'SW_PRICE_TYPE', 2, NULL, NULL);

-- 9) 匹配级别
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000mpl', 'SW_MATCH_LEVEL', '匹配级别', '1', '材料名称三级/二级匹配');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000mpl1', 'sw0000000000000000000000000000mpl', 'L3',   '三级名称匹配（大类+小类+规格型号）', 'SW_MATCH_LEVEL', 1, NULL, NULL),
 ('sw00000000000000000000000000mpl2', 'sw0000000000000000000000000000mpl', 'L2',   '二级名称匹配（大类+小类，降级）',   'SW_MATCH_LEVEL', 2, NULL, NULL),
 ('sw00000000000000000000000000mpl3', 'sw0000000000000000000000000000mpl', 'NONE', '未匹配',                            'SW_MATCH_LEVEL', 3, NULL, NULL);


-- ============================================================
-- LARI-17（Slice S5 作业对比分析）：差异标记 / 差异维度 / 成本汇总维度三个字典
-- 设计依据：docs/design/LARI-5/05-作业对比分析-设计.md §4.3
--
-- 幂等清理：按 dict_eng 先删既有同名字典（含码值），保证本段可重复执行
-- 说明：SW_DIFF_FLAG 的「数据不足」码值源自需求 UC-002 异常处理；
--       SW_COST_SUMMARY_TYPE 为本设计新增（需求 UC-003 四类汇总维度未定义字典）。
-- ============================================================
DELETE FROM t_dict_code WHERE dict_id IN (
    SELECT dict_id FROM t_dict_info
    WHERE dict_eng IN ('SW_DIFF_FLAG', 'SW_DIFF_DIMENSION', 'SW_COST_SUMMARY_TYPE')
);
DELETE FROM t_dict_info
WHERE dict_eng IN ('SW_DIFF_FLAG', 'SW_DIFF_DIMENSION', 'SW_COST_SUMMARY_TYPE');

-- 10) 差异标记
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000dfl', 'SW_DIFF_FLAG', '差异标记', '1', '作业对比：正常/超阈值/数据不足');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000dfl1', 'sw0000000000000000000000000000dfl', 'NORMAL',         '正常',     'SW_DIFF_FLAG', 1, NULL, NULL),
 ('sw00000000000000000000000000dfl2', 'sw0000000000000000000000000000dfl', 'OVER_THRESHOLD', '超阈值',   'SW_DIFF_FLAG', 2, NULL, NULL),
 ('sw00000000000000000000000000dfl3', 'sw0000000000000000000000000000dfl', 'INSUFFICIENT',   '数据不足', 'SW_DIFF_FLAG', 3, NULL, NULL);

-- 11) 差异维度（多选）
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000ddm', 'SW_DIFF_DIMENSION', '差异维度', '1', '作业对比：人工/材料/机械/合计');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000ddm1', 'sw0000000000000000000000000000ddm', 'LABOR',    '人工', 'SW_DIFF_DIMENSION', 1, NULL, NULL),
 ('sw00000000000000000000000000ddm2', 'sw0000000000000000000000000000ddm', 'MATERIAL', '材料', 'SW_DIFF_DIMENSION', 2, NULL, NULL),
 ('sw00000000000000000000000000ddm3', 'sw0000000000000000000000000000ddm', 'MACHINE',  '机械', 'SW_DIFF_DIMENSION', 3, NULL, NULL),
 ('sw00000000000000000000000000ddm4', 'sw0000000000000000000000000000ddm', 'TOTAL',    '合计', 'SW_DIFF_DIMENSION', 4, NULL, NULL);

-- 12) 成本汇总维度
INSERT INTO t_dict_info (dict_id, dict_eng, dict_chn, dict_status, remark)
VALUES ('sw0000000000000000000000000000cst', 'SW_COST_SUMMARY_TYPE', '成本汇总维度', '1', '作业对比：四类成本并列');
INSERT INTO t_dict_code (code_id, dict_id, code_value, code_desc, code_key, priority, parent_value, children_text) VALUES
 ('sw00000000000000000000000000cst1', 'sw0000000000000000000000000000cst', 'JOB',     '作业成本', 'SW_COST_SUMMARY_TYPE', 1, NULL, NULL),
 ('sw00000000000000000000000000cst2', 'sw0000000000000000000000000000cst', 'PROJECT', '项目成本', 'SW_COST_SUMMARY_TYPE', 2, NULL, NULL),
 ('sw00000000000000000000000000cst3', 'sw0000000000000000000000000000cst', 'DEVICE',  '设备成本', 'SW_COST_SUMMARY_TYPE', 3, NULL, NULL),
 ('sw00000000000000000000000000cst4', 'sw0000000000000000000000000000cst', 'ASSET',   '资产成本', 'SW_COST_SUMMARY_TYPE', 4, NULL, NULL);