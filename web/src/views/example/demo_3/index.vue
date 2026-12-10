<template>
  <!-- 开启虚拟滚动数据 -->
  <div>
    <bw-virtual-table ref="table" :height="800" :cols="tableCols" @select="select" :tableData="tableData" treeIconProp="first1">
      <template #first3="val">
        <el-input size="small" v-model="val.data.first3"></el-input>
      </template>
      <template #first4="val">
        <el-input size="small" v-model="val.data.first4"></el-input>
      </template>
      <template #first5="val">
        <el-select size="small" v-model="val.data.first5">
          <el-option label="测试1" :value="1"></el-option>
          <el-option label="测试2" :value="2"></el-option>
        </el-select>
      </template>
      <template #btns>
        <el-button size="small">测试</el-button>
      </template>
    </bw-virtual-table>
  </div>
</template>

<script>
import { tableCols } from "./custom";
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      tableCols,
      tableData: []
    };
  },
  methods: {
    init() {
      this.tableData = Array.from({ length: 5000 }, (_, idx) => ({
        first: `${idx + 1}`,
        first1: "性能" + 1,
        first2: "测试" + 1,
        first3: "方法" + 1,
        first4: "性能" + 1,
        first5: "测试" + 1,
        first6: "方法" + 1,
        first7: "性能" + 1,
        first8: "测试" + 1,
        first9: "方法" + 1,
        first10: "性能" + 1,
        first11: "测试" + 1,
        id: String(idx + 1)
      }));
    },
    select(val){
      console.log(val)
    }
  },
  created(){
    this.init();
  }
};
</script>