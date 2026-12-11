<template>
  <!-- 设备材料价格库查询页（设计 04 §6.1 场景 3「列表页（只读）」） -->
  <div class="material-price">
    <!-- 只读说明（BR-009：两库为只读引用，本系统不向两库写入） -->
    <el-alert
      title="设备材料价格库为只读引用，本页仅供核对"
      type="info"
      show-icon
      :closable="false"
      class="mb-2"
    />

    <!-- 查询区（设计 §6.2 场景 3：四个筛选字段均为单行文本，无字典数据源） -->
    <bw-search :cols="priceSearchCols" :model="priceModel" @search="searchPrice">
      <template #btns>
        <el-button size="small" @click="resetPrice">重置</el-button>
      </template>
    </bw-search>

    <!-- 价格库列表（设计 §5.2.7；只读，无新增/编辑/删除按钮） -->
    <bw-table
      ref="priceTable"
      :cols="priceTableCols"
      url="/material/price/load.do"
      :where="priceWhere"
      :pageSize="20"
    >
      <template #stdPrice="val">
        <span>{{ dash(val.data.stdPrice) }}</span>
      </template>
    </bw-table>
  </div>
</template>

<script>
import { priceSearchCols, priceTableCols } from './custom';
import { initSwMaterialPriceIndex } from '@/api/material';

export default {
  name: 'MaterialPrice',
  data() {
    return {
      // 查询区
      priceSearchCols,
      priceTableCols,
      priceModel: {},
      priceWhere: {}
    };
  },
  mounted() {
    this.initOptions();
  },
  methods: {
    /**
     * 初始化页面下拉数据源。
     *
     * 本页三个筛选字段均为文本输入（设计 §6.2 场景 3「取值域不固定，用文本」），
     * 无字典数据源；仍调用 index 接口以保持前后端链路一致。
     * @returns {Promise<void>}
     */
    async initOptions() {
      try {
        await initSwMaterialPriceIndex({});
      } catch (e) {
        // 该场景本无下拉选项，失败无需提示
      }
    },

    /**
     * 查询事件：写入筛选条件并刷新列表（设计 §6.1 按钮 4）。
     * @param {Object} val 搜索表单值
     */
    searchPrice(val) {
      this.priceWhere = val || {};
      this.$refs.priceTable && this.$refs.priceTable.init();
    },

    /**
     * 重置事件：清空筛选并刷新列表（设计 §6.1 按钮 4）。
     */
    resetPrice() {
      this.priceModel = {};
      this.priceWhere = {};
      this.$refs.priceTable && this.$refs.priceTable.init();
    },

    /**
     * 空值统一显示「—」。
     * @param {*} value 字段值
     * @returns {String|Number} 有值时原样返回，否为「—」
     */
    dash(value) {
      if (value === null || value === undefined || value === '') {
        return '—';
      }
      return value;
    }
  }
};
</script>

<style scoped>
.mb-2 {
  margin-bottom: 8px;
}
</style>
