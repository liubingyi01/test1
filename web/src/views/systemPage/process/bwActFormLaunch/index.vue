<template>
  <!-- 我发起表单流程 -->
  <div>
    <bw-search :cols="searchList" :model="model" @search="search">
    </bw-search>
    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/flowable/bwActModule/loadLaunchForm.do"
      :where="where" :height="mainHeight - 110">
    </bw-table>
  </div>
</template>

<script >
import { searchList, tableList, } from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      searchList, tableList,
      where: {},
      model: {},
    }
  },
  methods: {
    search(val) { // 搜索事件
      this.model = val.data;
      this.fetch(1, 10);
    },
    reset() { // 重置事件
      this.model = { moduleName: '', moduleCode: '' };
    }
  },
  mounted() {
    this.$refs.table.init()
  }
}
</script>
