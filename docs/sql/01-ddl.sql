-- =====================================================================
-- 建表 / 改表 DDL（项目级固定槽位，追加型：只追加自己负责的段落）
-- 设计依据：docs/design/LARI-5/01-送审资料导入-设计.md §4.1 / §4.5
-- =====================================================================

-- ===== 变更记录 =====
-- v1 | 2026-12-10 | LARI-13 | 新增 t_sw_import_batch / t_sw_project / t_sw_project_file 三表（Slice S1）
-- v2 | 2026-12-10 | LARI-14 | 新增 t_sw_quota_item / t_sw_proposal_item 两表（Slice S2）
-- v3 | 2026-12-10 | LARI-15 | 新增 t_sw_std_job_ref / t_sw_std_job_keyword / t_sw_job_match 三表（Slice S3）
-- v4 | 2026-12-10 | LARI-16 | 新增 t_sw_material_price_ref / t_sw_material_item 两表（Slice S4）
-- v5 | 2026-12-10 | LARI-17 | 新增 t_sw_compare_detail / t_sw_compare_summary 两表（Slice S5）
-- ===================

-- ============================================================
-- 导入批次表
-- ============================================================
CREATE TABLE t_sw_import_batch (
    id                  VARCHAR(40)   NOT NULL COMMENT '主键',
    batch_no            VARCHAR(64)   NOT NULL COMMENT '批次号（幂等键）',
    import_type         VARCHAR(20)   NOT NULL COMMENT '导入类型（字典 SW_IMPORT_TYPE：BATCH/SINGLE）',
    remark              VARCHAR(100)  COMMENT '导入说明',
    total_projects      INT           DEFAULT 0 COMMENT '识别出的工程数',
    success_projects    INT           DEFAULT 0 COMMENT '成功建立的工程数',
    excluded_files      INT           DEFAULT 0 COMMENT '被择一排除的文件数',
    unrecognized_files  INT           DEFAULT 0 COMMENT '未识别文件数',
    status              VARCHAR(20)   NOT NULL COMMENT '批次状态（字典 SW_BATCH_STATUS：RUNNING/SUCCESS/PARTIAL/FAILED）',
    error_msg           VARCHAR(500)  COMMENT '整批失败原因',
    start_time          DATETIME      COMMENT '开始时间',
    end_time            DATETIME      COMMENT '结束时间',
    creator             VARCHAR(50)   COMMENT '创建人',
    creator_user_id     VARCHAR(40)   COMMENT '创建人ID',
    create_time         DATETIME      COMMENT '创建时间',
    update_time         DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_batch_no (batch_no),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time)
) COMMENT='送审资料导入批次';

-- ============================================================
-- 工程表
-- ============================================================
CREATE TABLE t_sw_project (
    id                  VARCHAR(40)   NOT NULL COMMENT '主键',
    batch_id            VARCHAR(40)   NOT NULL COMMENT '所属批次ID（t_sw_import_batch.id）',
    batch_no            VARCHAR(64)   NOT NULL COMMENT '批次号（冗余，便于按批次筛选）',
    project_name        VARCHAR(200)  NOT NULL COMMENT '工程名称（最小层级文件夹名或文件名）',
    folder_path         VARCHAR(500)  NOT NULL COMMENT '最小层级文件夹相对路径（幂等键组成部分）',
    voltage_level       VARCHAR(20)   COMMENT '电压等级，统一为 {数值}kV，如 110kV',
    cost_file_type      VARCHAR(20)   COMMENT '造价文件类型（字典 SW_COST_FILE_TYPE：ESTIMATE/BUDGET/SETTLEMENT）',
    file_count          INT           DEFAULT 0 COMMENT '保留的送审文件数',
    process_status      VARCHAR(20)   NOT NULL COMMENT '处理状态（字典 SW_PROJECT_STATUS：PENDING/RUNNING/DONE/FAILED）',
    process_progress    TINYINT       DEFAULT 0 COMMENT '处理进度百分比 0-100',
    fail_reason         VARCHAR(500)  COMMENT '失败原因',
    creator             VARCHAR(50)   COMMENT '创建人',
    creator_user_id     VARCHAR(40)   COMMENT '创建人ID',
    create_time         DATETIME      COMMENT '创建时间',
    update_time         DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_batch_folder (batch_no, folder_path),
    INDEX idx_project_name (project_name),
    INDEX idx_process_status (process_status),
    INDEX idx_voltage_level (voltage_level),
    INDEX idx_create_time (create_time)
) COMMENT='送审工程';

-- ============================================================
-- 送审文件表
-- ============================================================
CREATE TABLE t_sw_project_file (
    id                  VARCHAR(40)   NOT NULL COMMENT '主键',
    project_id          VARCHAR(40)   NOT NULL COMMENT '所属工程ID（t_sw_project.id）',
    att_id              VARCHAR(40)   COMMENT '附件ID（bw-attachment 上传后返回，关联 bw_attr_file）',
    file_name           VARCHAR(255)  NOT NULL COMMENT '原始文件名（不含路径）',
    folder_path         VARCHAR(500)  COMMENT '文件相对路径（含层级）',
    file_ext            VARCHAR(20)   COMMENT '扩展名（小写）',
    file_size           BIGINT        COMMENT '文件大小（字节）',
    file_type           VARCHAR(30)   COMMENT '识别出的文件类型（字典 SW_FILE_TYPE：ESTIMATE/BUDGET/SETTLEMENT/PROPOSAL/FEASIBILITY/OTHER）',
    file_type_source    VARCHAR(20)   COMMENT '类型识别来源：NAME-文件名 / CONTENT-首个内容页 / NONE-未识别',
    multi_type_hit      VARCHAR(200)  COMMENT '多类型命中备注（BR-001 第 3 段）',
    is_excluded         TINYINT       DEFAULT 0 COMMENT '是否被造价文件择一排除：0-否 1-是',
    exclude_reason      VARCHAR(200)  COMMENT '排除原因',
    sort_no             INT           COMMENT '排序号（展开顺序）',
    creator             VARCHAR(50)   COMMENT '创建人',
    creator_user_id     VARCHAR(40)   COMMENT '创建人ID',
    create_time         DATETIME      COMMENT '创建时间',
    update_time         DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_project_id (project_id),
    INDEX idx_file_type (file_type),
    INDEX idx_is_excluded (is_excluded)
) COMMENT='送审文件';

-- ============================================================
-- 定额条目表（UC-001 产出，设计 02 §4.1）
--
-- 「未取到定额编码」行按设计 §5.2.4 也落本表（quota_code 为 NULL +
-- data_issue 标注原因），故 quota_code 可空、且不建唯一键（BR-003 要求同编码多行并存）。
-- ============================================================
CREATE TABLE t_sw_quota_item (
    id                VARCHAR(40)   NOT NULL COMMENT '主键',
    project_id        VARCHAR(40)   NOT NULL COMMENT '所属工程ID（t_sw_project.id）',
    source_table      VARCHAR(20)   NOT NULL COMMENT '来源表（字典 SW_QUOTA_SOURCE：TABLE_3A-表三甲 / TABLE_3B-表三乙）',
    quota_code        VARCHAR(100)  COMMENT '定额编码（编制依据）',
    item_name         VARCHAR(500)  COMMENT '项目名称',
    unit              VARCHAR(50)   COMMENT '单位',
    quantity          DECIMAL(18,6) COMMENT '数量',
    repair_fee        DECIMAL(18,2) COMMENT '合价-检修费-费用金额',
    labor_fee         DECIMAL(18,2) COMMENT '人工（合价分项）',
    material_fee      DECIMAL(18,2) COMMENT '材料（合价分项）',
    machine_fee       DECIMAL(18,2) COMMENT '机械（合价分项）',
    total_fee         DECIMAL(18,2) COMMENT '合计（合价分项）',
    repair_unit_price DECIMAL(18,2) COMMENT '修缮单价（仅表三乙，参考展示，不参与成本合计）',
    row_no            INT           COMMENT '原表行号（可追溯）',
    data_issue        VARCHAR(200)  COMMENT '数据异常标注：数值格式异常 / 汇总行 / 无定额编码 等',
    creator           VARCHAR(50)   COMMENT '创建人',
    creator_user_id   VARCHAR(40)   COMMENT '创建人ID',
    create_time       DATETIME      COMMENT '创建时间',
    update_time       DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_project_id (project_id),
    INDEX idx_quota_code (quota_code),
    INDEX idx_source_table (source_table)
) COMMENT='工程造价定额条目';

-- ============================================================
-- 项目建议书工作量条目表（UC-002 产出，设计 02 §4.1）
-- ============================================================
CREATE TABLE t_sw_proposal_item (
    id              VARCHAR(40)   NOT NULL COMMENT '主键',
    project_id      VARCHAR(40)   NOT NULL COMMENT '所属工程ID',
    source_file_id  VARCHAR(40)   COMMENT '来源文件ID（t_sw_project_file.id）',
    work_item       VARCHAR(500)  COMMENT '工作事项（命中的标准作业库关键字对应事项）',
    keyword         VARCHAR(200)  COMMENT '命中的关键字',
    work_qty        DECIMAL(18,6) COMMENT '工作量数值',
    work_unit       VARCHAR(50)   COMMENT '单位',
    source_text     VARCHAR(1000) COMMENT '来源原文片段',
    data_issue      VARCHAR(200)  COMMENT '数据异常标注：工作量缺失等',
    row_no          INT           COMMENT '原文序号（同一事项多次出现时区分）',
    creator         VARCHAR(50)   COMMENT '创建人',
    creator_user_id VARCHAR(40)   COMMENT '创建人ID',
    create_time     DATETIME      COMMENT '创建时间',
    update_time     DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_project_id (project_id),
    INDEX idx_source_file_id (source_file_id)
) COMMENT='技术实施方案工作量条目';

-- ============================================================
-- LARI-15（Slice S3 标准作业条目匹配）：三张新表（设计 03 §4.1）
--
-- t_sw_std_job_ref      标准作业条目只读映射（三库接入前的本地载体，供 LocalRefTableProvider）
-- t_sw_std_job_keyword  标准作业关键字库（BR-005 最长关键字模糊匹配）
-- t_sw_job_match        作业匹配结果（UC-001 定额匹配 + UC-002 工作量匹配产出，供 05 读取）
--
-- 本段只追加，不改写 S1/S2 段落。
-- ============================================================

-- ============================================================
-- 标准作业条目只读映射表（供 LocalRefTableProvider 使用）
-- 说明：这是「三库未接入」的本地替代载体，三库接入后本表可退化为缓存表或直接停用
-- ============================================================
CREATE TABLE t_sw_std_job_ref (
    id              VARCHAR(40)   NOT NULL COMMENT '主键',
    job_code        VARCHAR(100)  NOT NULL COMMENT '标准作业条目编码',
    job_name        VARCHAR(500)  NOT NULL COMMENT '标准作业条目名称',
    quota_code      VARCHAR(100)  COMMENT '关联定额编码（精确匹配用）',
    voltage_level   VARCHAR(20)   COMMENT '适用电压等级，如 110kV',
    device_type     VARCHAR(100)  COMMENT '设备类型',
    job_unit        VARCHAR(50)   COMMENT '设备/项目单位',
    labor_quota     DECIMAL(18,6) COMMENT '人工消耗量基准',
    material_quota  DECIMAL(18,6) COMMENT '材料消耗量基准',
    machine_quota   DECIMAL(18,6) COMMENT '机械消耗量基准',
    total_quota     DECIMAL(18,6) COMMENT '合计消耗量基准',
    source_lib      VARCHAR(50)   COMMENT '来源库标识（STD_JOB_PRICE / STD_MATERIAL / DEVICE_PRICE）',
    sync_time       DATETIME      COMMENT '同步时间',
    creator         VARCHAR(50)   COMMENT '创建人',
    creator_user_id VARCHAR(40)   COMMENT '创建人ID',
    create_time     DATETIME      COMMENT '创建时间',
    update_time     DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_code (job_code),
    INDEX idx_quota_code (quota_code),
    INDEX idx_voltage_level (voltage_level),
    INDEX idx_device_type (device_type)
) COMMENT='标准作业条目只读映射（三库接入前的本地载体）';

-- ============================================================
-- 标准作业关键字库（技术实施方案模糊匹配用）
-- ============================================================
CREATE TABLE t_sw_std_job_keyword (
    id              VARCHAR(40)   NOT NULL COMMENT '主键',
    keyword         VARCHAR(200)  NOT NULL COMMENT '关键字（长度即匹配优先级依据，BR-005 取最长）',
    job_id          VARCHAR(40)   NOT NULL COMMENT '关联的标准作业条目ID（t_sw_std_job_ref.id）',
    priority        INT           DEFAULT 0 COMMENT '同长度关键字的排序号',
    creator         VARCHAR(50)   COMMENT '创建人',
    creator_user_id VARCHAR(40)   COMMENT '创建人ID',
    create_time     DATETIME      COMMENT '创建时间',
    update_time     DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_keyword (keyword),
    INDEX idx_job_id (job_id)
) COMMENT='标准作业关键字库';

-- ============================================================
-- 作业匹配结果表（UC-001 + UC-002 产出）
-- ============================================================
CREATE TABLE t_sw_job_match (
    id              VARCHAR(40)   NOT NULL COMMENT '主键',
    project_id      VARCHAR(40)   NOT NULL COMMENT '所属工程ID',
    source_type     VARCHAR(20)   NOT NULL COMMENT '来源类型（字典 SW_MATCH_SOURCE：QUOTA-定额条目 / PROPOSAL-技术实施方案）',
    source_id       VARCHAR(40)   NOT NULL COMMENT '来源条目ID（t_sw_quota_item.id 或 t_sw_proposal_item.id）',
    source_name     VARCHAR(500)  COMMENT '来源条目名称（项目名称 / 工作事项）',
    source_code     VARCHAR(100)  COMMENT '来源编码（定额编码，PROPOSAL 时为空）',
    source_qty      DECIMAL(18,6) COMMENT '来源数量（定额数量 / 工作量数值）',
    source_unit     VARCHAR(50)   COMMENT '来源单位',
    job_id          VARCHAR(40)   COMMENT '命中的标准作业条目ID',
    job_name        VARCHAR(500)  COMMENT '命中的标准作业条目名称',
    job_unit        VARCHAR(50)   COMMENT '作业条目的设备/项目单位',
    labor_quota     DECIMAL(18,6) COMMENT '作业侧人工消耗量基准',
    material_quota  DECIMAL(18,6) COMMENT '作业侧材料消耗量基准',
    machine_quota   DECIMAL(18,6) COMMENT '作业侧机械消耗量基准',
    total_quota     DECIMAL(18,6) COMMENT '作业侧合计消耗量基准',
    match_status    VARCHAR(20)   NOT NULL COMMENT '匹配状态（字典 SW_MATCH_STATUS：MATCHED-已匹配 / UNMATCHED-未匹配）',
    candidate_count INT           DEFAULT 0 COMMENT '候选条数（>1 表示存在多条候选）',
    candidate_ids   VARCHAR(1000) COMMENT '候选作业条目ID列表（逗号分隔，供查看候选）',
    matched_keyword VARCHAR(200)  COMMENT '命中的关键字（PROPOSAL 时）',
    unmatch_reason  VARCHAR(300)  COMMENT '未匹配原因',
    data_issue      VARCHAR(300)  COMMENT '数据标注：工作量缺失 / 合计与分项不一致 等',
    creator         VARCHAR(50)   COMMENT '创建人',
    creator_user_id VARCHAR(40)   COMMENT '创建人ID',
    create_time     DATETIME      COMMENT '创建时间',
    update_time     DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_project_id (project_id),
    INDEX idx_source (source_type, source_id),
    INDEX idx_match_status (match_status),
    INDEX idx_job_id (job_id)
) COMMENT='作业匹配结果';


-- ============================================================
-- LARI-16（Slice S4 装置性材料匹配）：设备材料价格库只读映射表
-- 设计依据：docs/design/LARI-5/04-装置性材料匹配-设计.md §4.1 / §4.5
--
-- 两库（设备材料价格库 / 标准作业装置性材料库）未接入前的本地载体，
-- 业务侧通过 MaterialPriceProvider 接口访问，本表只读（BR-009 本系统不向两库写入）。
-- ============================================================
CREATE TABLE t_sw_material_price_ref (
    id              VARCHAR(40)   NOT NULL COMMENT '主键',
    material_code   VARCHAR(100)  NOT NULL COMMENT '材料编码',
    category_l1     VARCHAR(100)  COMMENT '大类',
    category_l2     VARCHAR(100)  COMMENT '小类',
    spec_model      VARCHAR(200)  COMMENT '规格型号',
    material_name   VARCHAR(500)  NOT NULL COMMENT '材料全称（大类+小类+规格型号的展示串，模糊匹配主键）',
    unit            VARCHAR(50)   COMMENT '计量单位',
    std_price       DECIMAL(18,4) COMMENT '标准单价',
    price_type      VARCHAR(20)   COMMENT '价格口径（字典 SW_PRICE_TYPE：TAX_IN-含税 / TAX_EX-不含税）',
    source_lib      VARCHAR(50)   COMMENT '来源库标识（DEVICE_PRICE-设备材料价格库 / STD_MATERIAL-标准作业装置性材料库）',
    sync_time       DATETIME      COMMENT '同步时间',
    creator         VARCHAR(50)   COMMENT '创建人',
    creator_user_id VARCHAR(40)   COMMENT '创建人ID',
    create_time     DATETIME      COMMENT '创建时间',
    update_time     DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_material_code (material_code),
    INDEX idx_category_l1 (category_l1),
    INDEX idx_category_l2 (category_l2),
    INDEX idx_material_name (material_name)
) COMMENT='设备材料价格库只读映射（两库接入前的本地载体）';

-- ============================================================
-- LARI-16（Slice S4 装置性材料匹配）：装置性材料明细与匹配结果表
-- 设计依据：docs/design/LARI-5/04-装置性材料匹配-设计.md §4.1 / §4.5
--
-- UC-001 产出识别行、UC-002 回填匹配结果。
-- 不设业务唯一键：同一材料名在工程内可多行（如不同编制依据），
-- 幂等靠「按 project_id 先删后插 + 同一事务」保证（设计 §3.3 ①）。
-- ============================================================
CREATE TABLE t_sw_material_item (
    id              VARCHAR(40)   NOT NULL COMMENT '主键',
    project_id      VARCHAR(40)   NOT NULL COMMENT '所属工程ID',
    source_table    VARCHAR(20)   NOT NULL COMMENT '来源表（字典 SW_QUOTA_SOURCE：TABLE_3A / TABLE_3B，与 02 共用）',
    source_row_no   INT           COMMENT '来源表行号（可追溯）',
    quota_code      VARCHAR(100)  COMMENT '编制依据',
    material_name   VARCHAR(500)  COMMENT '项目名称（材料名称）',
    unit            VARCHAR(50)   COMMENT '单位',
    quantity        DECIMAL(18,6) COMMENT '数量',
    unit_price      DECIMAL(18,4) COMMENT '工程单价（取数规则 BR-003）',
    total_price     DECIMAL(18,2) COMMENT '工程合价（取数规则 BR-004，不补算）',
    -- 匹配结果（以下为匹配结果列）
    matched_name    VARCHAR(500)  COMMENT '匹配到的库名称（大类+小类+规格型号）',
    std_unit        VARCHAR(50)   COMMENT '库中单位（用于单位一致性校验）',
    std_price       DECIMAL(18,4) COMMENT '标准单价',
    std_total_price DECIMAL(18,2) COMMENT '标准合价 = 标准单价 × 数量',
    price_diff      DECIMAL(18,2) COMMENT '价差 = 工程合价 - 标准合价',
    price_diff_pct  DECIMAL(10,4) COMMENT '价差百分比 = (工程合价-标准合价)/工程合价 × 100，保留两位小数',
    price_ref_id    VARCHAR(40)   COMMENT '匹配到的价格库记录ID',
    match_status    VARCHAR(20)   NOT NULL COMMENT '匹配状态（字典 SW_MATERIAL_MATCH_STATUS：MATCHED-已匹配 / UNMATCHED-未匹配）',
    match_level     VARCHAR(20)   COMMENT '匹配级别（字典 SW_MATCH_LEVEL：L3-三级 / L2-二级降级 / NONE-未匹配）',
    candidate_count INT           DEFAULT 0 COMMENT '候选条数（>1 标注存在多条候选）',
    data_issue      VARCHAR(300)  COMMENT '数据标注：多列有值 / 合价缺失 / 数量格式异常 / 单位不一致 / 按二级名称匹配 / 数量缺失无法计算',
    creator         VARCHAR(50)   COMMENT '创建人',
    creator_user_id VARCHAR(40)   COMMENT '创建人ID',
    create_time     DATETIME      COMMENT '创建时间',
    update_time     DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_project_id (project_id),
    INDEX idx_match_status (match_status),
    INDEX idx_material_name (material_name),
    INDEX idx_price_ref_id (price_ref_id)
) COMMENT='装置性材料明细与匹配结果';

-- ============================================================
-- LARI-17（Slice S5 作业对比分析）：作业对比明细 / 成本对比汇总两表
-- 设计依据：docs/design/LARI-5/05-作业对比分析-设计.md §4.1 / §4.5
--
-- UC-001 产出四维度差异、UC-002 打阈值标记、UC-004 维护差异原因；
-- UC-003 产出四类成本汇总（作业 / 项目 / 设备 / 资产并列）。
-- 不设业务唯一键：同一 job_match_id 在重算后重建，幂等靠
-- 「按 project_id 先删后插 + 同一事务」保证（设计 §3.3 ①/②）。
-- 本段只追加，不改写 S1~S4 段落。
-- ============================================================

-- ============================================================
-- 作业对比明细表（UC-001 + UC-002 + UC-004 产出）
-- ============================================================
CREATE TABLE t_sw_compare_detail (
    id                VARCHAR(40)   NOT NULL COMMENT '主键',
    project_id        VARCHAR(40)   NOT NULL COMMENT '所属工程ID',
    job_match_id      VARCHAR(40)   NOT NULL COMMENT '来源匹配结果ID（t_sw_job_match.id）',
    job_name          VARCHAR(500)  COMMENT '明细作业名称（标准作业条目名称）',
    device_unit       VARCHAR(50)   COMMENT '设备单位',
    quota_code        VARCHAR(100)  COMMENT '对应定额编码',
    job_labor         DECIMAL(18,6) COMMENT '作业人工',
    job_material      DECIMAL(18,6) COMMENT '作业材料',
    job_machine       DECIMAL(18,6) COMMENT '作业机械',
    job_total         DECIMAL(18,6) COMMENT '作业合计',
    quota_labor       DECIMAL(18,6) COMMENT '定额人工',
    quota_material    DECIMAL(18,6) COMMENT '定额材料',
    quota_machine     DECIMAL(18,6) COMMENT '定额机械',
    quota_total       DECIMAL(18,6) COMMENT '定额合计',
    diff_labor        DECIMAL(12,4) COMMENT '人工差异(%)',
    diff_material     DECIMAL(12,4) COMMENT '材料差异(%)',
    diff_machine      DECIMAL(12,4) COMMENT '机械差异(%)',
    diff_total        DECIMAL(12,4) COMMENT '合计差异(%)',
    threshold_flag    VARCHAR(20)   NOT NULL COMMENT '差异标记（字典 SW_DIFF_FLAG：NORMAL-正常 / OVER_THRESHOLD-超阈值 / INSUFFICIENT-数据不足）',
    hit_dimensions    VARCHAR(100)  COMMENT '命中维度（字典 SW_DIFF_DIMENSION 多值，用、分隔，如「人工、合计」）',
    threshold_value   DECIMAL(10,4) COMMENT '本次判定所用阈值（快照，便于复现）',
    diff_reason       VARCHAR(500)  COMMENT '差异原因（人工填写，允许留空）',
    reason_editor_id  VARCHAR(40)   COMMENT '差异原因最后修改人ID',
    reason_editor     VARCHAR(50)   COMMENT '差异原因最后修改人姓名',
    reason_edit_time  DATETIME      COMMENT '差异原因最后修改时间',
    data_issue        VARCHAR(300)  COMMENT '数据标注：作业值为0未计算差异 / 定额数据缺失 / 合计与分项不一致已按分项重算 / 原因仅留档',
    version           INT           DEFAULT 0 COMMENT '乐观锁版本号（并发修改差异原因用）',
    creator           VARCHAR(50)   COMMENT '创建人',
    creator_user_id   VARCHAR(40)   COMMENT '创建人ID',
    create_time       DATETIME      COMMENT '创建时间',
    update_time       DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_project_id (project_id),
    INDEX idx_job_match_id (job_match_id),
    INDEX idx_threshold_flag (threshold_flag),
    INDEX idx_quota_code (quota_code)
) COMMENT='作业对比明细';

-- ============================================================
-- 成本对比汇总表（UC-003 产出，四类并列）
-- ============================================================
CREATE TABLE t_sw_compare_summary (
    id                VARCHAR(40)   NOT NULL COMMENT '主键',
    project_id        VARCHAR(40)   NOT NULL COMMENT '所属工程ID',
    summary_type      VARCHAR(20)   NOT NULL COMMENT '汇总维度（字典 SW_COST_SUMMARY_TYPE：JOB-作业成本 / PROJECT-项目成本 / DEVICE-设备成本 / ASSET-资产成本）',
    object_key        VARCHAR(200)  COMMENT '对象标识（作业条目编码 / 项目标识 / 材料编码 / 资产分类编码）',
    object_name       VARCHAR(500)  COMMENT '对象名称',
    engineer_total    DECIMAL(18,2) COMMENT '工程侧合计',
    standard_total    DECIMAL(18,2) COMMENT '标准侧合计',
    cost_diff         DECIMAL(18,2) COMMENT '差额 = 工程侧 - 标准侧',
    diff_pct          DECIMAL(10,4) COMMENT '差额占比 = 差额/工程侧 × 100，工程侧为 0 时留空',
    item_count        INT           COMMENT '参与汇集的条目数',
    data_issue        VARCHAR(300)  COMMENT '数据标注：材料匹配未完成 / 按工程汇总 / 未分类',
    creator           VARCHAR(50)   COMMENT '创建人',
    creator_user_id   VARCHAR(40)   COMMENT '创建人ID',
    create_time       DATETIME      COMMENT '创建时间',
    update_time       DATETIME      COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_project_id (project_id),
    INDEX idx_summary_type (summary_type),
    INDEX idx_object_key (object_key)
) COMMENT='成本对比汇总（四类并列）';
