<template>
  <div>
    <!-- 搜索栏 -->
    <bw-search :cols="searchList" :selectUpdate="selectUpdate" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'msgExchange_add'" @click="msgExchange_add" type="primary">新增</el-button>
        <el-button size="small" v-permission="'msgExchange_delBatch'" @click="msgExchange_delBatch" type="primary">删除</el-button>
      </template>
    </bw-search>

    <!-- 表格内容区域 -->
    <bw-table :cols="tableList" @select="select" ref="table" :pageSize="15" url="/sys/msgExchange/load.do" :where="where" :height="mainHeight - 110">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'msgExchange_edit'" @click="msgExchange_edit(val)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'msgExchange_del'" @click="msgExchange_del(val)">删除</el-button>
      </template>
    </bw-table>

    <!-- 表单新增和编辑 -->
    <bw-popup :show.sync="show" :title="title" :width="30" :model.sync="popModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formList" :model.sync="popModel"  ref="formlist"></bw-form>
    </bw-popup>
  </div>
</template>

<script>
import {msgExchangeEdit, msgExchangeUpdate, msgExchangeSave, msgExchangeDelete, msgExchangeDeleteBatch,} from '@/api/message';
import { searchList, tableList, formList, popModel,} from './custom';
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      searchList,
      model: {},
      where:{},
      searchModel: {},
      selectUpdate: {},
      // 表格配置项
      loading: false,
      selectIds: [],
      tableList,
      // 表单配置项
      show: false,
      formList,
      title: '',
      popModel,
    };
  },
  methods: {
    // 搜索事件
    search(val) {
      this.searchModel = val;
      this.where = val;
      this.$refs.table.init()
    },
    // 表格勾选事件
    select(val) {
      this.selectIds = val;
    },
    // 新增事件
    msgExchange_add() {
      this.$set(this.formList[1], 'disabled', false);
      this.show = true;
      this.title = '新增模板';
    },
    // 编辑事件
    msgExchange_edit(val) {
      this.$set(this.formList[1], 'disabled', true);
      this.show = true;
      this.title = '编辑模板';
      msgExchangeEdit({ id: val.data.id }).then((res) => {
        if (res.code == '0') {
          this.popModel = res.data.item;
        }
      });
    },
    // 保存事件
    save() {
      // 编辑事件
      this.$refs.formlist.verify().then(() => {
        if (this.popModel.id) {
          msgExchangeUpdate(this.popModel).then((res) => {
            if (res.code == '0') {
              this.$refs.table.init()
              this.$message.success(res.msg);
              this.show = false;
            }
          });
        } else {
          msgExchangeSave(this.popModel).then((res) => {
            if (res.code == '0') {
              this.$refs.table.init()
              this.$message.success(res.msg);
              this.show = false;
            }
          });
        }
      });
    },
    // 批量删除事件
    msgExchange_delBatch() {
      if (this.selectIds.length == 0) { return this.$message.error('请先勾选一条数据，再进行操作！'); }
      this.$confirm('所选项目及其相关信息将被删除，删除后无法恢复，是否继续？', '提示信息').then(() => {
        msgExchangeDeleteBatch({ ids: this.selectIds }).then((res) => {
          if (res.code == '0') {
            this.$message.success(res.msg);
            this.$refs.table.init()
          }
        });
      });
    },
    // 列表内删除事件
    msgExchange_del(val) {
      this.$confirm('所选项目及其相关信息将被删除，删除后无法恢复，是否继续？', '提示信息').then(() => {
        msgExchangeDelete({ id: val.data.id }).then((res) => {
          if (res.code == '0') {
            this.$message.success(res.msg);
            this.$refs.table.init()
          }
        });
      });
    },
  },
  mounted(){
    this.$refs.table.init();
  }
};
</script>

<style lang="scss" scoped>
::v-deep .searchContent .content .popup {
  left: -80px;
}
</style>
