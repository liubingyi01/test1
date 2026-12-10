<template>
  <div>
    <!-- 搜索栏 -->
    <bw-search :cols="searchList" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'msgTemplate_add'" @click="msgTemplate_add" type="primary">新增</el-button>
        <el-button size="small" v-permission="'msgTemplate_add'" @click="msgTemplate_delBatch" type="primary">删除</el-button>
      </template>
    </bw-search>

    <!-- 表格内容区域 -->
    <bw-table :cols="tableList" ref="table" @select="select" :pageSize="15" url="/sys/msgTemplate/load.do" :where="where" :height="mainHeight - 110">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'msgTemplate_edit'" @click="msgTemplate_edit(val)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'msgTemplate_del'" @click="msgTemplate_del(val)">删除</el-button>
      </template>
    </bw-table>

    <!-- 表单新增和编辑 -->
    <bw-popup :show.sync="show" :title="title" :width="40" :model.sync="popModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formList" :model.sync="popModel"  ref="formlist"></bw-form>
    </bw-popup>
  </div>
</template>

<script>
import { msgTemplateEdit, msgTemplateUpdate, msgTemplateSave, msgTemplateDelete, msgTemplateDeleteBatch,} from '@/api/message';
import { searchList, tableList, formList, popModel,} from './custom';

import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      where:{},
      searchList,
      model: {},
      searchModel: {},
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
    msgTemplate_add() {
      this.popModel = {};
      this.show = true;
      this.title = '新增模板';
    },
    // 编辑事件
    msgTemplate_edit(val) {
      this.show = true;
      this.title = '编辑模板';
      msgTemplateEdit({ id: val.data.id }).then((res) => {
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
          msgTemplateUpdate(this.popModel).then((res) => {
            if (res.code == '0') {
              this.$refs.table.init()
              this.$message.success(res.msg);
              this.show = false;
            }
          });
        } else {
          msgTemplateSave(this.popModel).then((res) => {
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
    msgTemplate_delBatch() {
      if (this.selectIds.length == 0) { return this.$message.error('请先勾选一条数据，再进行操作！'); }
      this.$confirm('所选项目及其相关信息将被删除，删除后无法恢复，是否继续？', '提示信息').then(() => {
        msgTemplateDeleteBatch({ ids: this.selectIds }).then((res) => {
          if (res.code == '0') {
            this.$message.success(res.msg);
            this.$refs.table.init(true)
          }
        });
      });
    },
    // 列表内删除事件
    msgTemplate_del(val) {
      this.$confirm('所选项目及其相关信息将被删除，删除后无法恢复，是否继续？', '提示信息').then(() => {
        msgTemplateDelete({ id: val.data.id }).then((res) => {
          if (res.code == '0') {
            this.$message.success(res.msg);
            this.$refs.table.init(true)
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
