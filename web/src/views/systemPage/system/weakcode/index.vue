<template>
  <div class="scrollResponseContent">
    <bw-search :cols="searchList" :model="searchModel" @search="search" :labelWidth="140">
      <template #btns>
        <el-button size="small" v-permission="'bwWeakpwd_add'" @click="bwWeakpwd_add" type="primary">添加</el-button>
        <el-button size="small" v-permission="'bwWeakpwd_delBatch'" @click="bwWeakpwd_delBatch" type="primary">批量删除</el-button>
      </template>
    </bw-search>

    <bw-table :cols="tableList" ref="table" :select="true" :border="true" @select="select" :pageSize="15"
      url="/sys/bwWeakpwd/load.do" :where="where" class="content" height="100%">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'bwWeakpwd_edit'" @click="bwWeakpwd_edit(val)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'bwWeakpwd_del'" @click="bwWeakpwd_del(val)">删除</el-button>
      </template>
    </bw-table>

    <!-- 新增模块 -->
    <bw-popup :show.sync="show" title="新增弹窗" :width="30" :model.sync="modelPop" :showBtn="true" @confirm="save">
      <bw-form :cols="formList" :model.sync="modelPop" :selectUpdate="selectUpdate" ref="formlist"></bw-form>
    </bw-popup>

    <!-- 编辑模块 -->
    <bw-popup :show.sync="showEdit" title="编辑弹窗" :width="30" :model.sync="modelPopEdit" :showBtn="true" @confirm="saveEdit">
      <bw-form :cols="formListEdit" :model.sync="modelPopEdit" :selectUpdate="selectUpdateEdit" ref="formListEdit"></bw-form>
    </bw-popup>
  </div>
</template>
<script>
import { editList, addList, searchList, tableList } from "./custom";

import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      editList,
      addList,
      count: 0,
      formListEdit: editList,
      // 新增及其编辑模块配置项
      showEdit: false,
      selectUpdateEdit: {},
      modelPopEdit: {},
      formList: addList,
      // 新增及其编辑模块配置项
      show: false,
      selectUpdate: {},
      modelPop: {},
      // 表格配置项
      tableList: tableList,
      tableData: [],
      // 获取勾选数据
      selectIds: [],
      // 搜索模块配置项
      searchList: searchList,
      searchModel: {},
      customShow: false,
      where: {},
    };
  },
  methods: {
    search(val) {
      this.searchModel = val;
      this.where = val;
      this.$refs.table.init();
    },

    // 统一返回方法
    backToRouter() {
      this.$router.back();
    },

    // 编辑事件
    bwWeakpwd_edit(row) {
      this.formListEdit = editList;
      this.$Post("/sys/bwWeakpwd/edit.do", { id: row.data.id }).then((res) => {
        if (res.code == "0") {
          this.modelPopEdit = res.data.item;
          this.showEdit = true;
          this.$nextTick(() => {
            res.data.dicItems.forEach((v) => {
              this.$set(this.selectUpdateEdit, v.name, v.values);
            });
          });
        }
      });
    },

    saveEdit() {
      // 编辑事件更新操作
      this.$refs.formListEdit.verify().then(() => {
        if (this.modelPopEdit.id) {
          this.$Post("/sys/bwWeakpwd/update.do", this.modelPopEdit).then((res) => {
            if (res.code == "0") {
              this.showEdit = false;
              this.$message.success(res.msg);
              this.$refs.table.init(true);
            }
          });
        }
      });
    },

    save() {
      // 新增事件保存操作
      this.$refs.formlist.verify().then(() => {
        this.$Post("/sys/bwWeakpwd/save.do", this.modelPop).then((res) => {
          if (res.code == "0") {
            this.show = false;
            this.$message.success(res.msg);
            this.$refs.table.init(true);
          }
        });
      });
    },

    // 新增事件
    bwWeakpwd_add() {
      this.formList = addList;
      this.$Post("/sys/bwWeakpwd/add.do", {}).then((res) => {
        if (res.code == "0") {
          this.modelPop = res.data.item;
          this.show = true;
          this.$nextTick(() => {
            res.data.dicItems.forEach((v) => {
              this.$set(this.selectUpdate, v.name, v.values);
            });
          });
        }
      });
    },

    select(val) {
      this.selectIds = val;
    },

    // 顶部批量删除事件
    bwWeakpwd_delBatch() {
      if (this.selectIds.length == 0) {
        return this.$message.error("请先选择一条数据");
      }
      this.$confirm(
        "所选项目及相关信息将被删除，删除后无法恢复，是否继续？",
        "提示信息"
      ).then(() => {
        this.$Post("/sys/bwWeakpwd/deleteBatch.do", { ids: this.selectIds }).then((res) => {
          if (res.code == "0") {
            this.$refs.table.init(true);
            this.$message.success('操作成功')
          }
        });
      });
    },

    // 表格内删除事件
    bwWeakpwd_del(row) {
      this.$confirm("所选项目及相关信息将被删除，删除后无法恢复，是否继续？","提示信息").then(() => {
        this.$Post("/sys/bwWeakpwd/delete.do", { id: row.data.id }).then((res) => {
            if (res.code == "0") {
              this.$message.success(res.msg);
              this.$refs.table.init(true);
            }
          }
        );
      });
    },
  },

  mounted() {
    this.$refs.table.init();
  },
};
</script>

<style lang="scss" scoped>
.content {
  width: 100%;
  height: calc(100% - 50px);
}
</style>