<template>
  <div>
    <bw-search :cols="searchList" :model="model" @search="search">
    </bw-search>
    
    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/flowable/bwActBusiness/load.do" :where="where" :height="mainHeight - 110">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'bwActBusiness_flowChart'" @click="bwActBusiness_flowChart(val)">流程图</el-button>
      </template>
    </bw-table>

    <bw-popup :show.sync="show" :title="title" :width="40" :model.sync="popModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formList" :model.sync="popModel" ref="formList"></bw-form>
    </bw-popup>
  </div>
</template>

<script>
import { searchList, tableList, formList } from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      show : false,
      searchList, tableList, formList,
      where:{},
      title : '创建流程节点配置',

      model : {},
      popModel : {},
      selectData : [],
    }
  },
  methods:{
    search(val) { // 搜索事件
      this.model = val.data;
      this.where = val;
      this.$refs.table.init()
    },

    select(val) { // 表格勾选事件
      this.selectData = val;
    },

    reset() { // 重置事件
      this.searchList.forEach((v) => {
        this.$set(this.model, v.prop, '');
      });
      this.$refs.table.init()
    },

    save() { // 弹窗的保存事件
      (this.$refs).formList.verify().then(() => {
      });
    },

    bwActBusiness_flowChart(val) { // 表格内流程图事件
      this.$message.info('该方法还未集成框架中');
    },

    dispatchEvent(fnName, value) { // 分发方法进行映射，实现子组件调用父组件方法
      fnName && (this)[fnName](value);
    },
  },

  mounted(){
    this.$refs.table.init()
  }
}

</script>
