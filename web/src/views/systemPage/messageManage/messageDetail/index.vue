<template>
  <div>
    <!-- 搜索栏 -->
    <bw-search :cols="searchList" :selectUpdate="selectUpdate" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'msgInfo_delBatch'" @click="msgInfo_delBatch" type="primary">删除</el-button>
      </template>
    </bw-search>

    <!-- 表格内容区域 -->
    <bw-table :cols="tableList" @select="select" ref="table" :pageSize="15" url="/sys/msgInfo/load.do" :where="where" :height="mainHeight - 110">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'msgInfo_del'" @click="msgInfo_del(val)">删除</el-button>
      </template>
    </bw-table>

  </div>
</template>

<script>
import { msgInfoDelete, msgInfoDeleteBatch,} from '@/api/message';
import { searchList, tableList, } from './custom';

import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      where:{},
      searchList,
      model: {},
      searchModel: {},
      selectUpdate: {},
      // 表格配置项
      loading: false,
      selectIds: [],
      tableList,
    };
  },
  methods: {
    // 搜索事件
    search(val, model) {
      this.searchModel = val;
      this.where = model;
      this.$refs.table.init()
    },
    // 表格勾选事件
    select(val) {
      this.selectIds = val;
    },
    // 批量删除事件
    msgInfo_delBatch() {
      if (this.selectIds.length == 0) { return this.$message.error('请先勾选一条数据，再进行操作！'); }
      this.$confirm('所选项目及其相关信息将被删除，删除后无法恢复，是否继续？', '提示信息').then(() => {
        msgInfoDeleteBatch({ ids: this.selectIds }).then((res) => {
          if (res.code == '0') {
            this.$message.success(res.msg);
            this.$refs.table.init()
          }
        });
      });
    },
    // 列表内删除事件
    msgInfo_del(val) {
      this.$confirm('所选项目及其相关信息将被删除，删除后无法恢复，是否继续？', '提示信息').then(() => {
        msgInfoDelete({ id: val.data.id }).then((res) => {
          if (res.code == '0') {
            this.$message.success(res.msg);
            this.$refs.table.init()
          }
        });
      });
    },
  },
  mounted(){
    this.$refs.table.init()
  }
};
</script>

<style lang="scss" scoped>
</style>
