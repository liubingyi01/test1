<template>
  <!-- 定时任务 -->
  <div class="scrollResponseContent">
    <!-- 搜索栏 -->
    <bw-search :cols="searchList" :model="model" @search="search">
      <template #btns>
        <el-button
          size="small"
          v-permission="'quartzLog_clean'"
          @click="taskLogClean"
          type="primary"
          >清除</el-button
        >
      </template>
    </bw-search>

    <!-- 表格数据 -->
    <div class="content">
      <bw-table
        :cols="tableList"
        ref="table"
        :pageSize="15"
        url="/sys/quartzJobLog/load.do"
        :where="where"
        height="100%"
      >
      </bw-table>
    </div>
  </div>
</template>

<script>
import { quartzJobLogclean } from "@/api/timing";
import { searchList, tableList } from "./custom";

import templateVue from "@/mixins/template.vue";
export default {
  extends: templateVue,
  data() {
    return {
      searchList,
      tableList,
      where: {},
      model: {}, // 存放搜索字段
      fdStatus: "",
      count: 0,
      tableData: [],
    };
  },
  methods: {
    search(val) {
      // 搜索事件
      this.fdStatus = val.name;
      this.where = val;
      this.$refs.table.init();
    },

    taskLogClean() {
      this.$confirm("是否确认清除？", "提示信息")
        .then(() => {
          quartzJobLogclean({}).then((res) => {
            this.$message.success(res.msg);
            this.$refs.table.init();
          });
        })
        .catch(() => {});
    },
  },

  mounted() {
    this.$refs.table.init();
  },
};
</script>

<style lang="scss" scoped>
.content {
  width: 100%;
  height: calc(100% - 50px);
}
</style>
