<template>
  <div class="department">
    <!-- 存放树形组件角色分配 -->
    <div class="left">
      <el-tree ref="tree" :props="treeProps" :load="loadNode" lazy :expand-on-click-node="false" node-key="id"
        highlight-current class="sysTree" @current-change="clickNode" @node-collapse="nodeCollapse"
        @node-expand="nodeExpand" :default-expanded-keys="defaultExpandedKeys" :auto-expand-parent="false">
        <span class="custom-tree-node" slot-scope="{ node }">
          <i class="icon el-icon-folder"></i>
          <el-tooltip :content="node.label" placement="top" :open-delay="200" :enterable="false">
            <span class="nodeName">{{ node.label }}</span>
          </el-tooltip>
        </span>
      </el-tree>
    </div>

    <!-- 存放角色内容 -->
    <div class="right scrollResponseContent">
      <bw-search :cols="searchList" :model="model" @search="search">
        <template #btns>
          <el-button size="small" v-permission="'sysDept_add'" @click="baseDept_add" type="primary">新增</el-button>
        </template>
      </bw-search>

      <div class="content">
        <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/dept/load.do" :select="false" :where="where" height="100%">
          <template #btns="val">
            <el-button size="small" type="text" v-permission="'sysDept_edit'" @click="baseDept_edit(val)">编辑</el-button>
            <el-button size="small" type="text" v-permission="'sysDept_del'" @click="baseDept_del(val)">删除</el-button>
          </template>
        </bw-table>
      </div>

      <bw-popup :show.sync="show" :width="50" :model.sync="modelForm" :title="tac" :showBtn="true" @confirm="save">
        <template #customize>
          <bw-form :cols="form" :labelWidth="100" :model.sync="modelForm" ref="formlist"></bw-form>
        </template>
      </bw-popup>
    </div>
  </div>
</template>

<script>
import { treeData, deptDel, deptSave, deptUpdate, systemEdit, } from "@/api/systemAdmin";
import { searchList, tableList, form, formList } from "./custom";

import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      searchList,
      tableList,
      form,
      formList,
      where: {},
      treeProps: {
        label: "name",
        children: "children",
        isLeaf: 'isLeaf'
      },
      tac: "新增弹窗",
      show: false,
      bySlice: [], // 次级选择器选择的值
      modalKey: "请选择",
      // 存放格式化好的tree数据
      delayerData: [],
      // 存放点击节点的ID
      activeId: "",
      // 绑定的模型
      selectmodel: {},
      searchModel: {
        // 搜索参数
        fdCode: "",
        fdName: "",
        parentCode: "",
      },
      model: {},
      firstNode: [],
      firstResolve: [],
      rootNode: [],
      activeNode: {},
      modelForm: {},
      treeData: [],
      defaultExpandedKeys: []
    };
  },

  methods: {
    nodeExpand(data) {
      if (!this.defaultExpandedKeys.includes(data.id)) {
        this.defaultExpandedKeys.push(data.id)
      }
    },
    // 收起
    nodeCollapse(data) {
      const index = this.defaultExpandedKeys.findIndex((v) => v == data.id)
      index > -1 && this.defaultExpandedKeys.splice(index, 1)
    },
    loadNode(node, resolve) {
      // 获取树形数据
      let model = {};
      let id = "";
      if (node.level === 0) {
        this.rootNode = node;
        this.firstNode = node;
        this.firstResolve = resolve;
        model = {};
      } else {
        id = node.data.id;
        model = { id };
      }
      treeData(model).then((res) => {
        resolve(res.data || []);
        // 此处做选择节点的回显方法
        this.$nextTick(()=> {
          this.activeId && this.$refs.tree.setCurrentKey(this.activeId);
        })
      });
    },

    clickNode(node) {
      // 获取当前树的节点
      if (this.activeId == node.id) {
        this.$refs.tree.setCurrentKey();
        this.$set(this.searchModel, "parentCode", "");
        this.activeId = "";
        this.activeNode = {};
        this.where = this.searchModel;
        this.$refs.table.init();
        return;
      }
      this.activeNode = node;
      this.activeId = node.id;
      this.$set(this.searchModel, "parentCode", node.id);
      this.where = this.searchModel;
      this.$refs.table.init();
    },

    restTree() {
      this.rootNode.childNodes = [];
      this.loadNode(this.firstNode, this.firstResolve); // 再次执行懒加载的方法
    },

    save() {
      // 保存方法及其更新事件
      const fn = (res) => {
        if (res && res.code == "0") {
          this.restTree();
          this.$message.success(res.msg);
          this.$refs.table.init();
          this.show = false;
          this.selectmodel = {};
          this.bySlice = [];
        }
      }
      this.$refs.formlist.verify().then(() => {
        Object.assign(this.selectmodel, this.modelForm);
        if (this.activeId) {
          this.selectmodel.parentCode = this.activeId;
        }
        if (this.modelForm.id) {
          deptUpdate(this.selectmodel).then((res) => {
            fn(res)
          });
        } else {
          this.selectmodel.id = this.guid();
          deptSave(this.selectmodel).then((res) => {
            fn(res)
          });
        }
      })
        .catch(() => { });
    },

    search(val) {
      // 搜索事件
      this.where = {
        ...val,
        parentCode: this.activeId
      };
      this.searchModel.parentCode = this.activeId;
      this.$refs.table.init();
    },

    baseDept_add() {
      // 新增事件
      this.bySlice = [];
      this.tac = "新增";
      this.show = true;
      this.modalKey = "请选择";
      this.searchModel.parentCode = this.activeId;
      this.$set(this.modelForm, "parentName", this.activeNode.name);
      this.$set(this.modelForm, "fdStatus", "1");
    },

    baseDept_edit(val) {
      // 编辑事件
      this.bySlice = [];
      this.tac = "编辑";
      this.show = true;
      systemEdit({ id: val.data.id }).then((res) => {
        this.modelForm = res.data.item;
      });
    },

    baseDept_del(val) {
      // 删除事件
      this.$confirm("确认删除该条记录吗？", "提示信息").then(() => {
        deptDel({ id: val.data.id }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true);
          this.$refs.tree.remove(val.data);
          this.restTree()
        });
      });
    },
  },
  mounted() {
    this.$refs.table.init();
  },
};
</script>

<style lang="scss" scoped>
.btns {
  margin-top: 20px;
  margin-right: 90px;
}

::v-deep .el-select {
  width: 100%;
}

.department {
  position: relative;
  justify-content: space-between;
  display: flex;
  height: 100%;

  .left {
    width: 240px;
    min-width: 240px;
    border: 1px solid #e2e2e2;
    padding: 5px;
    margin-right: 15px;
    overflow: auto;
    height: 98%;
  }

  .right {
    flex: 1;
    max-width: calc(100% - 260px);
  }
}

.icon {
  font-size: 14px;
}

.content {
  width: 100%;
  height: calc(100% - 50px);
}

span.nodeName {
  font-size: 12px;
  margin-left: 3px;
}

span.custom-tree-node {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

</style>
