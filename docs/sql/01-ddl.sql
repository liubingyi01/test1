-- =====================================================================
-- 建表 / 改表 DDL（项目级固定槽位，追加型：只追加自己负责的段落）
-- 设计依据：docs/design/LARI-5/01-送审资料导入-设计.md §4.1 / §4.5
-- =====================================================================

-- ===== 变更记录 =====
-- v1 | 2026-12-10 | LARI-13 | 新增 t_sw_import_batch / t_sw_project / t_sw_project_file 三表（Slice S1）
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
