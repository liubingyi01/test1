package com.bw.test.extract.support;

import java.util.List;

/**
 * 定额表解析器扩展点（设计 02 §7.1「解析器（支撑）」/ §3.3「已预留的扩展点」）。
 *
 * <p><b>作用</b>：把「从造价文件里定位表三甲 / 表三乙并逐行取数」这一动作抽象为接口。
 * 本期只提供 {@code XlsxQuotaTableResolver} 一个实现（处理 xlsx / xls）；后续若要接
 * PDF / Word / BT1，只需新增实现，业务层 {@code SwExtractAppService} 零改动。</p>
 *
 * <p><b>输入输出语义</b>：输入为磁盘文件；输出为「解析出的行分组」（按来源表分组）
 * 与「文件级失败原因」两类结果，由 {@link ResolveResult} 承载。
 * <b>不抛异常</b>——文件不可读、加密、结构不识别都表达为 {@code failReason}，
 * 由调用方决定置工程失败还是部分成功。</p>
 *
 * <p><b>扩展约定</b>：新增实现必须遵守「按 {@code sourceTable} 分组返回」以及
 * 「未取到编码的行也要返回、由 {@code rowReason} 标注原因」两条约定，
 * 否则上层「未取到定额编码清单」与 50% 阈值警示会失去数据来源。</p>
 *
 * @author 开发工程师
 */
public interface QuotaTableResolver {

    /**
     * 解析一个造价文件，取出全部表三甲 / 表三乙的数据行。
     *
     * @param file 造价文件（xlsx / xls），非空且应存在
     * @return 解析结果；文件不可用或结构不识别时 {@link ResolveResult#getFailReason()} 非空
     */
    ResolveResult resolve(java.io.File file);

    /**
     * 解析结果：成功取到的行 + 失败原因。
     *
     * <p>成功与失败<b>互斥</b>：{@code failReason} 非空时 {@code rows} 为空；
     * {@code rows} 非空时 {@code failReason} 为 {@code null}。</p>
     *
     * @author 开发工程师
     */
    class ResolveResult {

        /** 解析出的数据行（按出现顺序），可能为空。 */
        private final List<QuotaRow> rows;

        /** 文件级失败原因（未识别到表三甲/表三乙、文件无法打开等），成功时为 {@code null}。 */
        private final String failReason;

        /**
         * 构造成功结果。
         *
         * @param rows 数据行列表，非空（可为空集合）
         */
        public ResolveResult(List<QuotaRow> rows) {
            this.rows = rows;
            this.failReason = null;
        }

        /**
         * 构造失败结果。
         *
         * @param failReason 失败原因，非空
         */
        public ResolveResult(String failReason) {
            this.rows = java.util.Collections.emptyList();
            this.failReason = failReason;
        }

        public List<QuotaRow> getRows() {
            return rows;
        }

        public String getFailReason() {
            return failReason;
        }

        /**
         * 判定本次解析是否成功。
         *
         * @return {@code true} 表示未发生文件级失败
         */
        public boolean isSuccess() {
            return failReason == null;
        }
    }

    /**
     * 解析出的一行定额数据（表三甲 / 表三乙的原始取值，尚未落库）。
     *
     * <p>本对象只承载「从表格里取到了什么」，不含 {@code projectId} / 审计字段——
     * 那些由 {@code SwExtractAppService} 落库时补齐。</p>
     *
     * @author 开发工程师
     */
    class QuotaRow {

        /** 来源表：{@code TABLE_3A} / {@code TABLE_3B}。 */
        private String sourceTable;

        /** 原表行号（Excel 行号，从 1 开始）。 */
        private Integer rowNo;

        /** 定额编码；未取到为 {@code null}。 */
        private String quotaCode;

        /** 项目名称。 */
        private String itemName;

        /** 单位。 */
        private String unit;

        /** 数量（原值），未取到或非数值为 {@code null}。 */
        private String quantity;

        /** 合价-费用金额（原值），未取到或非数值为 {@code null}。 */
        private String repairFee;

        /** 人工（原值）。 */
        private String laborFee;

        /** 材料（原值）。 */
        private String materialFee;

        /** 机械（原值）。 */
        private String machineFee;

        /** 合计（原值）。 */
        private String totalFee;

        /** 修缮单价（原值，仅表三乙）。 */
        private String repairUnitPrice;

        /**
         * 配件单价（原值）。设计 04 §7.2 要求 02 在解析时产出，供 04 做 BR-002 四列判定。
         *
         * <p><b>表三甲</b>的「配件单价」列；表三乙无此列时保持 {@code null}。</p>
         */
        private String partsPrice;

        /**
         * 单价-未计价材料（原值）。设计 04 §7.2 要求 02 在解析时产出，供 04 做 BR-002 四列判定。
         *
         * <p>表三甲与表三乙都可能存在该列。</p>
         */
        private String unvaluedMatPrice;

        /**
         * 建筑配件单价（原值）。设计 04 §7.2 要求 02 在解析时产出，供 04 做 BR-002 四列判定。
         *
         * <p><b>表三乙</b>的「建筑配件单价」列；表三甲无此列时保持 {@code null}。</p>
         */
        private String buildPartsPrice;

        /**
         * 未计价材料单价（原值）。设计 04 §7.2 要求 02 在解析时产出，供 04 做 BR-002 四列判定。
         *
         * <p>与 {@link #unvaluedMatPrice} 是<b>不同的列</b>：前者对应表头「单价-未计价材料」，
         * 本字段对应表头「未计价材料单价」，两者在部分客户模板中并存。</p>
         */
        private String unvaluedMatPrice2;

        /**
         * 该行被排除的原因：{@code 汇总行} / {@code 无定额编码}；正常行为 {@code null}。
         *
         * <p>非空表示该行<b>不进入</b>正常条目列表，而是进入「未取到定额编码清单」。</p>
         */
        private String rowReason;

        public String getSourceTable() {
            return sourceTable;
        }

        public void setSourceTable(String sourceTable) {
            this.sourceTable = sourceTable;
        }

        public Integer getRowNo() {
            return rowNo;
        }

        public void setRowNo(Integer rowNo) {
            this.rowNo = rowNo;
        }

        public String getQuotaCode() {
            return quotaCode;
        }

        public void setQuotaCode(String quotaCode) {
            this.quotaCode = quotaCode;
        }

        public String getItemName() {
            return itemName;
        }

        public void setItemName(String itemName) {
            this.itemName = itemName;
        }

        public String getUnit() {
            return unit;
        }

        public void setUnit(String unit) {
            this.unit = unit;
        }

        public String getQuantity() {
            return quantity;
        }

        public void setQuantity(String quantity) {
            this.quantity = quantity;
        }

        public String getRepairFee() {
            return repairFee;
        }

        public void setRepairFee(String repairFee) {
            this.repairFee = repairFee;
        }

        public String getLaborFee() {
            return laborFee;
        }

        public void setLaborFee(String laborFee) {
            this.laborFee = laborFee;
        }

        public String getMaterialFee() {
            return materialFee;
        }

        public void setMaterialFee(String materialFee) {
            this.materialFee = materialFee;
        }

        public String getMachineFee() {
            return machineFee;
        }

        public void setMachineFee(String machineFee) {
            this.machineFee = machineFee;
        }

        public String getTotalFee() {
            return totalFee;
        }

        public void setTotalFee(String totalFee) {
            this.totalFee = totalFee;
        }

        public String getRepairUnitPrice() {
            return repairUnitPrice;
        }

        public void setRepairUnitPrice(String repairUnitPrice) {
            this.repairUnitPrice = repairUnitPrice;
        }

        /**
         * 返回配件单价（原值，表三甲）。
         *
         * @return 配件单价；该表无此列或未取到为 {@code null}
         */
        public String getPartsPrice() {
            return partsPrice;
        }

        /**
         * 设置配件单价（原值，表三甲）。
         *
         * @param partsPrice 配件单价
         */
        public void setPartsPrice(String partsPrice) {
            this.partsPrice = partsPrice;
        }

        /**
         * 返回单价-未计价材料（原值）。
         *
         * @return 单价-未计价材料；该表无此列或未取到为 {@code null}
         */
        public String getUnvaluedMatPrice() {
            return unvaluedMatPrice;
        }

        /**
         * 设置单价-未计价材料（原值）。
         *
         * @param unvaluedMatPrice 单价-未计价材料
         */
        public void setUnvaluedMatPrice(String unvaluedMatPrice) {
            this.unvaluedMatPrice = unvaluedMatPrice;
        }

        /**
         * 返回建筑配件单价（原值，表三乙）。
         *
         * @return 建筑配件单价；该表无此列或未取到为 {@code null}
         */
        public String getBuildPartsPrice() {
            return buildPartsPrice;
        }

        /**
         * 设置建筑配件单价（原值，表三乙）。
         *
         * @param buildPartsPrice 建筑配件单价
         */
        public void setBuildPartsPrice(String buildPartsPrice) {
            this.buildPartsPrice = buildPartsPrice;
        }

        /**
         * 返回未计价材料单价（原值）。
         *
         * @return 未计价材料单价；该表无此列或未取到为 {@code null}
         */
        public String getUnvaluedMatPrice2() {
            return unvaluedMatPrice2;
        }

        /**
         * 设置未计价材料单价（原值）。
         *
         * @param unvaluedMatPrice2 未计价材料单价
         */
        public void setUnvaluedMatPrice2(String unvaluedMatPrice2) {
            this.unvaluedMatPrice2 = unvaluedMatPrice2;
        }

        public String getRowReason() {
            return rowReason;
        }

        public void setRowReason(String rowReason) {
            this.rowReason = rowReason;
        }
    }
}
