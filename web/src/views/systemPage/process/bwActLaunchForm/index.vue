<template>
  <!-- 可发起表单流程 -->
  <div>
    <bw-search :cols="searchList" :model="model" @search="search"></bw-search>

    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/flowable/bwActModule/loadLaunchForm.do" :where="where" :height="mainHeight - 110">
      <template >
        <el-button size="small" type="text" v-permission="'bwActLaunchForm_Launch'">发起</el-button>
        <el-button size="small" type="text" v-permission="'bwActLaunchForm_flowChart'" >流程图</el-button>
      </template>
    </bw-table>
  </div>
</template>

<script>
import {searchList, tableList} from './custom';
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      searchList, tableList,
      where:{},
      model : {},
    }
  },
  methods:{
    search(val) { // 搜索事件
      this.model = val.data;
      this.where = val;
      this.$refs.table.init()
    },
  },
  mounted(){
    this.$refs.table.init()
  }
}
</script>
