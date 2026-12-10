<template>
  <div class="scrollResponseContent">
    <!-- 存放树形组件角色分配 -->
    <bw-search :cols="searchList" :model="model" @search="search">
      <template #btns>
        <el-button
          size="small"
          v-permission="'sysSys_add'"
          @click="baseSys_add"
          type="primary"
          >新增</el-button
        >
      </template>
    </bw-search>

    <bw-table
      :cols="tableList"
      ref="table"
      :pageSize="15"
      url="/sys/sys/load.do"
      :where="where"
      class="content"
      height="100%"
    >
      <template #btns="val">
        <el-button
          size="small"
          type="text"
          v-permission="'sysSys_edit'"
          @click="baseSys_edit(val)"
          >编辑</el-button
        >
        <el-button
          size="small"
          type="text"
          v-permission="'sysSys_del'"
          @click="baseSys_del(val)"
          >删除</el-button
        >
      </template>
    </bw-table>

    <bw-popup
      :show.sync="show"
      :model.sync="popModel"
      :title="title"
      :showBtn="true"
      @confirm="save"
    >
      <template #customize>
        <bw-form :cols="formlist" :model="popModel" ref="formlist"></bw-form>
      </template>
    </bw-popup>
  </div>
</template>

<script>
import { sysSave, sysUpdate, sysDel } from "@/api/systemAdmin";
import { searchList, tableList, formlist } from "./custom";

import templateVue from "@/mixins/template.vue";
export default {
  extends: templateVue,
  data() {
    return {
      searchList,
      tableList,
      formlist,
      title: "新增",
      model: {},
      where: {},
      searchModel: {
        fdName: "",
        fdDesc: "",
      },

      show: false,

      popModel: {},

      edit: false,

      data: [],
    };
  },
  methods: {
    baseSys_del(row) {
      // 删除事件
      this.$confirm(
        "所选项目及相关信息将被删除，删除后无法恢复，是否继续？",
        "提示信息"
      ).then(() => {
        sysDel({ id: row.data.id }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true);
        });
      });
    },

    baseSys_edit(row) {
      // 编辑事件
      this.title = "编辑";
      this.$set(this.formlist[0], "disabled", true);
      this.popModel = { ...row.data };
      this.edit = true;
      this.show = true;
    },

    baseSys_add() {
      // 新增事件
      this.title = "新增";
      this.$set(this.formlist[0], "disabled", false);
      this.show = true;
      this.edit = false;
    },

    save() {
      // 弹窗保存事件
      this.$refs.formlist
        .verify()
        .then(() => {
          if (this.edit) {
            // 编辑事件
            sysUpdate(this.popModel).then((res) => {
              this.$message.success(res.msg);
              this.$refs.table.init(true);
              this.show = false;
            });
          } else {
            sysSave(this.popModel).then((res) => {
              this.$message.success(res.msg);
              this.$refs.table.init();
              this.show = false;
            });
          }
        })
        .catch(() => {});
    },

    search(val) {
      // 搜索事件
      this.where = val;
      this.$refs.table.init();
    },

    backout() {
      // 重置方法
      this.model = {};
      this.searchModel = {
        fdName: "",
        fdDesc: "",
      };
      this.$refs.table.init();
    },
  },

  mounted() {
    this.$refs.table.init();
  },
};
</script>

<style lang="scss" scoped>
.department {
  width: 100%;
  height: 100%;
  justify-content: space-between;
  display: flex;
  .left {
    width: 20%;
    height: 100%;
  }
  .right {
    width: 75%;
    height: 100%;
    .content {
      width: 100%;
      height: calc(100% - 50px);
    }
  }
}
</style>
