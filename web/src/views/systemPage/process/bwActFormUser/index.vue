<template>
  <!-- 表单流程权限 -->
  <div>
    <bw-search :cols="searchList" :selectUpdate="selectUpdate" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'bwActFormUser_add'" @click="bwActFormUser_add" type="primary">新增</el-button>
        <el-button size="small" v-permission="'bwActFormUser_delBatch'" @click="bwActFormUser_delBatch" type="primary">删除</el-button>
      </template>
    </bw-search>

    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/flowable/bwActFormUser/loadBwActFormUserDto.do" :where="where" :height="mainHeight - 110" @select="select">
      <template #btn="val">
        <el-button size="small" type="text" v-permission="'bwActFormUser_edit'" @click="bwActFormUser_edit(val)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'bwActFormUser_del'" @click="bwActFormUser_del(val)">删除</el-button>
      </template>
    </bw-table>

    <bw-popup :show.sync="show" :title="title" :width="40" :model.sync="popModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formList" :model.sync="popModel" :selectUpdate="selectUpdate" ref="formList"></bw-form>
    </bw-popup>
  </div>
</template>

<script>
import { bwActFormUserload,bwActFormUserEdit, bwActFormUserUpdate, bwActFormUserSave, deleteBatch, bwActFormUserDelete,} from '@/api/process';
import { searchList, tableList, formList } from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      searchList, tableList, formList,
      where:{},
      count : 0,
      model : {},
      show : false,
      selectUpdate : {},
      title : '编辑项目',
      popModel : {},
      selectData : [],
    }
  },
  methods:{

    select(val) { // 表格勾选事件
      this.selectData = val;
    },

    save() { // 弹窗保存事件
      if (this.popModel.id) { // 编辑事件
        bwActFormUserUpdate(this.popModel).then((res) => {
          this.$message.success(res.msg);
          this.show = false;
          this.$refs.table.init(true);
        });
      } else { // 新增事件
        bwActFormUserSave(this.popModel).then((res) => {
          this.$message.success(res.msg);
          this.show = false;
          this.$refs.table.init(true);
        });
      }
    },

    bwActFormUser_del(val) { // 表格删除事件
      this.$confirm('所选项目及其相关信息将被删除，删除后无法恢复，是否继续？', "提示信息").then(() => {
        bwActFormUserDelete({ id: val.data.id }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true);
        });
      }).catch(() => {});
    },

    bwActFormUser_edit(val) { // 表格编辑事件
      this.show = true;
      this.title = '编辑项目';
      bwActFormUserEdit({ id: val.data.id }).then((res) => {
        this.selectUpdate = {
          type: res.data.dicItems[0].values,
        };
        this.popModel = res.data.item;
      });
    },

    bwActFormUser_add() { // 顶部新增事件
      this.title = '新增项目';
      this.show = true;
      this.selectUp();
    },

    bwActFormUser_delBatch() { // 顶部删除事件
      if (this.selectData.length == 0) {
        return this.$message.error('请先选择一条数据');
      }
      this.$confirm('所选项目及其相关信息将被删除，删除后无法恢复，是否继续？', "提示信息").then(() => {
        const model = this.selectData.map((v) => v);
        deleteBatch({ ids: model }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true);
        });
      });
    },

    search(val) { // 搜索事件
      this.model = val.data;
      this.where = val;
      this.$refs.table.init();
    },

    reset() { // 重置事件
      Object.keys(this.model).forEach((v) => {
        this.$set(this.model, v, '');
      });
      this.$refs.table.init();
    },

    selectUp() {
      bwActFormUserload({}).then((res) => {
        this.selectUpdate = {
          type: res.data.dicItems[0].values,
        };
      });
    },
  },

  created() {
    this.selectUp();
  },

  mounted(){
    this.$refs.table.init();
  }
}
</script>
