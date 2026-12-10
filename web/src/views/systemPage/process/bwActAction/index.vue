<template>
  <!-- 表单流程权限 -->
  <div>
    <bw-search :cols="searchList" :selectUpdate="selectUpdate" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'bwActFormUser_add'" @click="role_add" type="primary">新增</el-button>
        <el-button size="small" v-permission="'bwActFormUser_delBatch'" @click="role_add" type="primary">删除</el-button>
      </template>
    </bw-search>

    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/flowable/bwActAction/load.do" @select="select" :where="where" :height="mainHeight - 110">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'bwActFormUser_edit'" @click="update(val.data)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'bwActFormUser_del'" @click="del(val.data)">删除</el-button>
      </template>
    </bw-table>

    <bw-popup :show.sync="show" :title="title" :width="40" :model.sync="popModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formList" :model.sync="popModel" :selectUpdate="selectPop" ref="formList"></bw-form>
    </bw-popup>
  </div>
</template>

<script>
import { bwActActionIndex, bwActActionEdit, bwActActionAdd, bwActActionSave, bwActActionUpdate, bwActActionDel, bwActActionDeleteBatch,} from '@/api/process';
import { searchList, tableList, formList } from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      searchList, tableList, formList,
      where:{},
      model : {},
      selectUpdate : {},
      selectPop : {},
      show : false,
      popModel : {},
      title : '编辑弹窗',
      selectData : [],
    }
  },
  methods:{
    dispatchEvent(fnName, value) { // 分发方法进行映射，实现子组件调用父组件方法
      fnName && (this)[fnName](value);
    },

    select(val) { // 表格勾选事件
      this.selectData = val;
    },

    bwActAction_edit(val) { // 表格内的编辑事件
      this.show = true;
      this.title = '编辑流程操作按钮';
      bwActActionEdit({ id: val.data.id }).then((res) => {
        this.popModel = res.data.item;
        res.data.dicItems.forEach((v) => {
          this.$set(this.selectPop, v.name, v.values);
        });
      });
    },

    bwActAction_del(val) { // 表格内的删除事件
      this.$confirm('所选内容及其相关信息将被删除，删除后无法恢复，是否继续？', "提示信息").then(() => {
        bwActActionDel({ id: val.data.id }).then((res) => {
          this.$message.success(res.msg);
          this.fetch(this.reqPar.pageSize, this.reqPar.pageOffset);
        });
      }).catch(() => {});
    },

    bwActAction_delBatch() { // 顶部删除事件
      if (this.selectData.length == 0) {
        return this.$message.error('请先选择一条数据');
      }
      this.$confirm('所选内容及其相关信息将被删除，删除后无法恢复，是否继续？', "提示信息").then(() => {
        const model = this.selectData.map((v) => v.id);
        bwActActionDeleteBatch({ ids: model }).then((res) => {
          this.$message.success(res.msg);
          this.fetch(this.reqPar.pageSize, this.reqPar.pageOffset);
        });
      });
    },

    bwActAction_add() { // 顶部新增事件
      this.show = true;
      this.title = '新增流程操作按钮';
      bwActActionAdd({}).then((res) => {
        res.data.dicItems.forEach((v) => {
          this.$set(this.selectPop, v.name, v.values);
        });
      });
    },

    save() { // 弹窗内的保存事件
      if (this.popModel.id) { // 编辑事件
        bwActActionUpdate(this.popModel).then((res) => {
          this.$message.success(res.msg);
          this.show = false;
          this.fetch(this.reqPar.pageSize, this.reqPar.pageOffset);
        });
      } else { // 新增事件
        bwActActionSave(this.popModel).then((res) => {
          this.$message.success(res.msg);
          this.show = false;
          this.fetch(this.reqPar.pageSize, this.reqPar.pageOffset);
        });
      }
    },

    search(val) { // 搜索事件
      this.model = val.data;
      this.where = val;
      this.$refs.table.init();
    },

    selectUp() {
      bwActActionIndex({}).then((res) => {
        res.data.dicItems.forEach((v) => {
          this.$set(this.selectUpdate, v.name, v.values);
        });
      });
    },

    reset() { // 重置事件
      this.searchList.forEach((v) => {
        this.$set(this.model, v.prop, '');
      });
      this.$refs.table.init();
    }
  },

  created() {
    this.selectUp();
  },
  mounted(){
    this.$refs.table.init()
  }
}
</script>
