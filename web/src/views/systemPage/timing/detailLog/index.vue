<template>
  <div>
    <bw-search :cols="searchList" :model="model" @search="search">
      <!-- <template #btns>
        <el-button size="small" v-permission="'sysRole_add'" @click="role_add" type="primary">新增</el-button>
      </template> -->
      <template #btns>
        <div class="d-flex ai-center jc-end w-100">
          <el-button size="small" type="primary" @click="$router.back()">返回</el-button>
        </div>
      </template>
    </bw-search>
    
    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/quartzJobLog/load.do" :where="where" :height="mainHeight - 110">
    </bw-table>
  </div>
</template>

<script>
import {searchList, tableList} from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  props:{
    id:{
      type: String
    }
  },
  data(){
    return{
      searchList, tableList,
      count : 0,
      tableData : [],
      model : {},
      where:{
        fdJobId: this.id
      },
      selectUpdate : {},
      searchModel : {},
    }
  },
  methods:{
    search(val) {
      this.searchModel = val;
      this.where = {
        ...val,
        fdJobId: this.id
      };
      this.$refs.table.init()
    },
  },
  mounted(){
    this.$refs.table.init()
  }
}

</script>
