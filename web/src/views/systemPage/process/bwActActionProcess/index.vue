<template>
  <!-- 流程节点配置 -->
  <div>
    <bw-search :cols="searchList" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'bwActActionProcess_add'" @click="role_add" type="primary">新增</el-button>
        <el-button size="small" v-permission="'bwActActionProcess_delBatch'" @click="role_add" type="primary">删除</el-button>
      </template>
    </bw-search>

    <bw-table :cols="tableList" ref="table" @select="select" :pageSize="15" url="/sys/flowable/bwActActionProcess/load.do" :where="where" :height="mainHeight - 110">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'bwActActionProcess_edit'" @click="bwActActionProcess_edit(val)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'bwActActionProcess_del'" @click="bwActActionProcess_del(val)">删除</el-button>
      </template>
    </bw-table>

    <bw-popup :show.sync="show" :title="title" :width="40" :model.sync="popModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formList" :model.sync="popModel" ref="formList"></bw-form>
    </bw-popup>
  </div>
</template>

<script>

import { bwActActionProcessUpdate, bwActActionProcessSave, bwActActionProcessEdit, bwActActionProcessDel, bwActActionProcessDelBatch,} from '@/api/process';
import { searchList, tableList, formList } from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      show : false,
      where:{},
      searchList, tableList, formList,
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
        if (this.popModel.id) { // 编辑事件
          bwActActionProcessUpdate(this.popModel).then((res) => {
            this.$message.success(res.msg);
            this.$refs.table.init(true)
            this.show = false;
          });
        } else { // 新增事件
          bwActActionProcessSave(this.popModel).then((res) => {
            this.$message.success(res.msg);
            this.$refs.table.init(true)
            this.show = false;
          });
        }
      });
    },

    bwActActionProcess_edit(val) { // 表格内编辑事件
      this.show = true;
      this.title = '编辑流程节点配置';
      bwActActionProcessEdit({ id: val.data.id }).then((res) => {
        this.popModel = res.data.item;
      });
    },

    bwActActionProcess_add() { // 顶部新增事件
      this.show = true;
      this.title = '创建流程节点配置';
    },

    bwActActionProcess_del(val) { // 表格内删除事件
      confirm('所选内容及其相关信息将被删除，删除后无法恢复，是否继续？').then(() => {
        bwActActionProcessDel({ id: val.data.id }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true)
        });
      });
    },

    bwActActionProcess_delBatch() { // 顶部的批量删除
      if (this.selectData.length == 0) {
        return this.$message.error('请先选择一条数据');
      }
      confirm('所选内容及其相关信息将被删除，删除后无法恢复，是否继续？').then(() => {
        const model = this.selectData.map((v) => v.id);
        bwActActionProcessDelBatch({ ids: model }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true)
        });
      });
    },

    dispatchEvent(fnName, value) { // 分发方法进行映射，实现子组件调用父组件方法
      fnName && (this)[fnName](value);
    },
  },

  mounted(){
    this.$refs.table.init();
  }

}

</script>
