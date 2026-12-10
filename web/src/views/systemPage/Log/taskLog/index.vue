<template>
  <div class="scrollResponseContent">
    <!-- 顶部搜索栏 -->
    <bw-search :cols="searclist" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'logBack_clean'" @click="cleanBackup" type="primary">清除</el-button>
      </template>
    </bw-search>
    <!-- 表格展示数据 -->
    <div class="content">
      <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/logBack/load.do" :where="where" height="100%" />
    </div>
  </div>
</template>

<script>
import {backClean,} from '@/api/log';
import { searclist, tableList} from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      count : 0,
      searclist, tableList,
      where:{},
      model : {},
      operatorId : {},
      tableData : [],
    }
  },
  methods:{
    // 搜索事件
    search(val, model) {
      this.operatorId = val;
      this.where = model;
       this.$refs.table.init()
    },

    cleanBackup() {
      // 清除事件
      this.$confirm('确定要清除吗？', "提示信息").then(() => {
        backClean({}).then((res) => {
          this.$message.success(res.msg);
           this.$refs.table.init()
        });
      }).catch(() => {});
    },
  },
  
  mounted(){
    this.$refs.table.init()
  }
}
</script>

<style lang="scss" scoped>
.content {
  width: 100%;
  height: calc(100% - 50px);
}
</style>
