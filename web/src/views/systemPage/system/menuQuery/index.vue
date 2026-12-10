<template>
  <div class="pageContent">
    <div class="left">
      <el-tree ref="tree" :props="treeProps" :load="loadNode" lazy :expand-on-click-node="false" node-key="id" highlight-current class="sysTree" @current-change="clickNode">
        <span class="custom-tree-node" slot-scope="{ node }">
          <i class="el-icon-folder"></i>
          <el-tooltip :content="node.label" placement="top" :open-delay="200" :enterable="false">
            <span class="nodeName">{{ node.label }}</span>
          </el-tooltip>
        </span>
      </el-tree>
    </div>
    <div class="right scrollResponseContent">
      <bw-search :cols="searchList" :model="model" @search="search">
        <template #btns>
          <el-button size="small" v-permission="'sysMenu_add'" @click="addRoot" type="primary">新增菜单</el-button>
        </template>
      </bw-search>
      <bw-table :cols="tableList" ref="tableMenu" :pageSize="15" url="/sys/menu/load.do" :where="where" class="content" height="100%">
        <template #btns="val">
          <el-button size="small" type="text" v-permission="'sysMenu_btn'" @click="addBtn(val)">子按钮管理</el-button>
          <el-button size="small" type="text" v-permission="'sysMenu_edit'" @click="edit(val)">编辑</el-button>
          <el-button size="small" type="text" v-permission="'sysMenu_del'" @click="del(val)">删除</el-button>
        </template>
      </bw-table>
    </div>

    <!-- 新增及编辑弹窗 -->
    <bw-popup :show.sync="show" :model.sync="addModel" :width="50" :title="tac" :showBtn="false" @confirm="save">
      <div class="d-flex ai-center jc-end mb-12">
        <div class="d-flex ai-center jc-start" style="flex:1;" v-if="editShow">
          <el-button type="primary" size="small" @click="authAdd">新增</el-button>
          <el-button type="danger" size="small" @click="authDel">批量删除</el-button>
        </div>
        <div class="d-flex ai-center jc-end" style="width:100%">
          <el-button size="small" type="primary" @click="save">保存</el-button>
          <el-button size="small" @click="show = false">取消</el-button>
        </div>
      </div>
      <template #customize>
        <bw-form :model="addModel" :cols="formlist" :selectUpdate="selectUpdate" ref="editRig">
        </bw-form>
        <div v-if="editShow">
          <bw-table :cols="poplist" ref="table" :select="true"  :pageSize="15" url="/sys/mbAuth/load.do" :where="whereMbAuth" :height="200" @select="selectId">
          </bw-table>
        </div>
      </template>
    </bw-popup>

    <!-- 弹窗内的二次弹窗 -->
    <bw-popup :show.sync="childShow" title="附加权限" :width="30" :model.sync="childModel" :showBtn="true" @confirm="childSave">
      <bw-form :cols="childlist" :model.sync="childModel"  ref="sliceArr"></bw-form>
    </bw-popup>

    <!-- 子按钮管理的弹窗 -->
    <bw-popup  :show.sync="showLine"  :model.sync="modelBtn" :width="70"  title="子按钮管理">
      <template #customize>
        <div class="d-flex al-center jc-end mb-2">
          <el-button type="primary" size="mini" @click="btnAdd">新增</el-button>
        </div>
        <bw-table :cols="ListBtn" ref="tableListBtn" :pageSize="15" url="/sys/menuBtn/load.do" :where="whereListBtn" :height="400" @select="selectId">
          <template #btns="val">
            <el-button type="text" class="tableTdLink" :underline="false"  @click="btnEdit(val)" >编辑</el-button >
            <el-button type="text"  class="tableTdLink"  :underline="false"  @click="btnremove(val)">删除</el-button>
          </template>
        </bw-table>
      </template>
    </bw-popup>

    <!-- 子按钮新增及编辑弹窗 -->
    <bw-popup :show.sync="sliceShow" title="子按钮" :width="50" :model.sync="sliceModel">
      <div class="d-flex ai-center jc-end w-100 mb-2" >
        <div class="flex-1" v-if="sliceEdit">
          <el-button type="primary" size="mini" @click="sliceAdd">新增</el-button>
          <el-button type="danger" size="mini" @click="sliceDel">批量删除</el-button>
        </div>
        <el-button size="small" type="primary" @click="btnSave">保存</el-button>
        <el-button size="small" @click="sliceShow = false">取消</el-button>
      </div>
      <bw-form :cols="slicebtn" :model.sync="sliceModel" :selectUpdate="sliceUpdate" ref="formlist"></bw-form>
      <div v-if="sliceEdit">
          <bw-table :cols="sliceList" ref="tableMbAuth" :pageSize="15" url="/sys/mbAuth/load.do" :where="whereSliceList" :height="200" @select="sliceSelect">
          </bw-table>
      </div>
    </bw-popup>
  </div>
</template>

<script>
import {
  menuTree,
  menuAdd,
  menuSave,
  menuEdit,
  mbAuth,
  mbAuthSave,
  mbAuthDel,
  mbAuthUpdate,
  menuDelete,
  menuBtnadd,
  menuBtnSave,
  menuBtnEdit,
  menuBtnUpdate,
  btnRemove,
  sortBbn,
} from "@/api/systemAdmin";
import {
  searchList,
  tableList,
  formlist,
  ListBtn,
  childlist,
  sliceList,
  slicebtn,
} from "./custom";

import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      searchList,
      tableList,
      where: {
        org: 10
      },
      whereMbAuth:{},
      whereListBtn:{},
      whereSliceList:{},
      formlist,
      ListBtn,
      childlist,
      sliceList,
      slicebtn,
      tac: "新增弹窗",
      searchModel: {
        org: "",
        menuName: "",
        parentId: "",
      },
      model: {},
      // tree树形组件的配置项，指定展示名以及下级字段
      treeProps: {
        label: "name",
        children: "children",
        isLeaf: 'isLeaf'
      },
      firstNode: [],
      firstResolve: [],
      rootNode: [],
      tableData: [],
      treeData: [],
      activeId: [], // 存放树形请求的节点
      // 新增弹窗的各类参数
      editShow: false,
      show: false,
      addModel: {},
      parentName: "", // 当前用户选择的父级名称
      
      authModel: {
        // 请求参数
        fdMainId: "",
        fdType: "01",
      },
      authRequest: {
        // 弹窗分页参数
        pageSize: 10,
        pageOffset: 1,
      },
      popData: [],
      poplist: [
        { label: "描述", prop: "fdName", type: "text" },
        { label: "权限URL", prop: "fdUrl", type: "text" },
      ],
      // 子按钮管理新增配置清单
      sliceShow: false,
      sliceEdit: false, // 判断是否是编辑还是新增
      sliceModel: {},
      sliceUpdate: {},
      
      sliSelect: [], // 勾选的下属表格内容
      // 子按钮配置参数
      showLine: false,
      btnData: [],
      
      btnM: {
        menuId: "",
      },
      childBtn: "",
      modelBtn: {},
      // 弹窗内表格配置项
      childShow: false,
      childModel: {
        fdMainId: "",
        fdType: "01",
      },
      ids: [], // 存放批量删除的id
      selectUpdate: {
        status: "",
        displayFlag: "",
        org: "",
        resourceType: "",
      },
    };
  },

  methods: {
    sliceSelect(val) {
      // 获取到用户勾选的子按钮表格内的id
      this.sliSelect = val;
    },

    allBtnId(id, type) {
      // 获取所有的子按钮id
      const item = this.btnData.concat([]);
      const arr = []; // 存放排序的Id
      item.forEach((v) => {
        arr.push(v.bId);
      });

      const acc = [];
      arr.sort((a, b) => b - a);
      arr.reverse();

      const index = item.findIndex((k) => k.bId == id);
      let att = "";
      att = item[index].bId;
      if (type) {
        // 向下排序
        if (index == item.length - 1) {
          item[index].bId = item[0].bId;
          item[0].bId = att;
        } else {
          item[index].bId = item[index + 1].bId;
          item[index + 1].bId = att;
        }
      } else {
        // 向上排序
        // eslint-disable-next-line no-lonely-if
        if (index == 0) {
          item[index].bId = item[item.length - 1].bId;
          item[item.length - 1].bId = att;
        } else {
          item[index].bId = item[index - 1].bId;
          item[index - 1].bId = att;
        }
      }
      arr.forEach((v) => {
        item.forEach((j) => {
          if (v == j.bId) {
            acc.push(j.orderNum);
          }
        });
      });
      return { bids: arr, nums: acc };
    },

    sliceDel() {
      // 子按钮表格内容批量删除事件
      this.$confirm("是否确认删除？", "提示信息").then(() => {
        if (this.sliSelect.length == 0) {
          return this.$message.error("请选择删除内容");
        }
        mbAuthDel({ ids: this.sliSelect }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.tableMbAuth.init(true);
        });
      });
    },

    sliceAdd() {
      // 子按钮表格内容添加事件(调用同一组件)
      this.childModel = {}
      this.childShow = true;
      this.childModel.fdMainId = this.childBtn;
      this.childModel.fdType = "02";
    },

    btnEdit(val) {
      // 子按钮编辑事件参数
      this.sliceShow = true;
      this.sliceEdit = true;
      this.childBtn = val.data.id;
      menuBtnEdit({ bId: val.data.id }).then((res) => {
        res.data.dicItems.forEach((v) => {
          this.$set(this.sliceUpdate, v.name, v.values);
        });
        this.sliceModel = res.data.item;
        this.whereSliceList = {
          fdType: "02",
          fdMainId: this.childBtn,
        },
        this.$refs.tableMbAuth.init();
      });
    },

    btnremove(val) {
      // 删除子按钮
      this.$confirm("是否删除改按钮", "提示信息").then(() => {
          btnRemove({ bId: val.data.id }).then(() => {
            this.$message.success("删除成功");
            // this.$set(this.searchModel, 'parentId', '');
             this.$refs.tableListBtn.init(true);
            // this.restTree();
          });
        })
        .catch(() => {});
    },

    btnAdd() {
      // 子按钮的新增事件参数
      
      this.sliceEdit = false;
      menuBtnadd({ menuId: this.btnM.menuId }).then((res) => {
        this.sliceShow = true;
        res.data.dicItems.forEach((v) => {
          this.$set(this.sliceUpdate, v.name, v.values);
        });
        this.sliceModel = res.data.item;
      });
    },

    btnSave() {
      // 子按钮添加事件
      this.$refs.formlist.verify().then(() => {
        if (this.sliceModel.id) {
          // 编辑事件
          menuBtnUpdate(this.sliceModel).then((res) => {
            this.$message.success(res.msg);
            this.sliceShow = false;
             this.$refs.tableListBtn.init(true);
          });
        } else {
          // 添加事件
          menuBtnSave(this.sliceModel).then((res) => {
            this.$message.success(res.msg);
            this.sliceShow = false;
            this.$refs.tableListBtn.init(true);
          });
        }
      });
    },

    addBtn(val) {
      // 子按钮管理按钮事件
      this.btnM.menuId = val.data.id;
      this.whereListBtn = {
        menuId: val.data.id
      }
      this.showLine = true;
      this.$nextTick(()=>{
        this.$refs.tableListBtn.init();
      })
    },

    compare(key) {
      return (value1, value2) => {
        const val1 = value1.key;
        const val2 = value2.key;
        return val1 - val2;
      };
    },

    selectId(val) {
      // 弹窗内的表格勾选事件
      this.ids = val;
    },

    save() {
      // 保存事件 editRig
      this.$refs.editRig.verify().then(() => {
        if (this.editShow) {
          mbAuthUpdate(this.addModel).then((res) => {
            const node = Object.assign(this.addModel, {});
            node.name = node.menuName;
            const pnode = this.$refs.tree.getNode(node.parentId);
            if (node.parentId != "0") {
              let nodeIndex = 0;
              const PNodeslength = pnode.childNodes.length;
              if (PNodeslength > 0) {
                for (let index = 0; index < pnode.childNodes.length; index++) {
                  const element = pnode.childNodes[index];
                  if (node.id == element.data.id) {
                    nodeIndex = index;
                  }
                }
                if (nodeIndex == PNodeslength - 1) {
                  this.$refs.tree.remove(Object.assign(this.addModel, {}));
                  this.$refs.tree.append(
                    node,
                    node.parentId ? node.parentId : ""
                  );
                } else {
                  const prevID = pnode.childNodes[nodeIndex + 1].data.id;
                  this.$refs.tree.remove(Object.assign(this.addModel, {}));
                  this.$refs.tree.insertBefore(node, prevID);
                }
              }
              this.$refs.tree.$forceUpdate();
            } else {
              this.restTree();
            }

            this.$message.success(res.msg);
            //  this.$set(this.searchModel, 'parentId', '');
            this.$refs.tableMenu.init(true);
            this.show = false;
            //  this.restTree();
          });
        } else {
          this.childModel.id = this.guid();
          menuSave(this.addModel).then((res) => {
            // this.$set(this.searchModel, 'parentId', '');
            const node = Object.assign(this.addModel, {});
            node.name = node.menuName;
            if (node.parentId) {
              node.id = this.addModel.id;
              this.$refs.tree.append(node, node.parentId ? node.parentId : "");
              this.$refs.tree.$forceUpdate();
            } else {
              this.restTree();
            }
            this.$message.success(res.msg);
            this.$refs.tableMenu.init();
            this.show = false;
            //  this.restTree();
          });
        }
      });
    },

    authAdd() {
      // 弹窗内的新增事件
      this.childModel = {};
      this.childShow = true;
      this.childModel.fdMainId = this.authModel.fdMainId;
      this.childModel.fdType = "01";
    },

    authDel() {
      // 弹窗内的批量删除事件
      if (this.ids.length == 0) {
        return this.$message.error("请选择需要删除的内容");
      }
      this.$confirm("是否确认删除？", "提示信息").then(() => {
        mbAuthDel({ ids: this.ids }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true);
        });
      });
    },

    childSave() {
      // 弹窗内的弹窗中的保存事件
      this.$refs.sliceArr.verify().then(() => {
        // Object.assign(this.childModel, val.data);
        mbAuthSave(this.childModel).then((res) => {
          this.$message.success(res.msg);
          this.childShow = false;
          if (this.childModel.fdType == "01") {
            this.$refs.table.init(true);
          } else {
            this.$refs.tableMbAuth.init(true);
          }
        });
      });
    },

    del(val) {
      // 删除事件
      this.$confirm("该操作将永久删除此内容，是否继续", "提示信息").then(() => {
        menuDelete({ id: val.data.id }).then((res) => {
          this.$message.success(res.msg);
          //   this.$set(this.searchModel, 'parentId', '');
          this.$refs.tableMenu.init(true);
          this.$refs.tree.remove(val.data);
          //  this.restTree();
        });
      });
    },

    edit(val) {
      // 编辑事件
      this.tac = "编辑弹窗";
      this.show = true;
      this.editShow = true;
      this.authModel.fdMainId = val.data.id;
      menuEdit({ id: val.data.id }).then((res) => {
        if (!res.data.item.parentName) {
          res.data.item.parentName = "根目录";
        }
        this.addModel = res.data.item;
        res.data.dicItems.forEach((v) => {
          this.$set(this.selectUpdate, v.name, v.values);
        });
        this.whereMbAuth={
          fdMainId:val.data.id,
          fdType:this.childModel.fdType,
        }
        this.$refs.table.init();
      });
    },

    addRoot() {
      // 新增方法
      this.tac = "新增弹窗";
      this.editShow = false;
      menuAdd({ org: this.searchModel.org }).then((res) => {
        this.show = true;
        res.data.dicItems.forEach((v) => {
          this.$set(this.selectUpdate, v.name, v.values);
        });
        res.data.item.resourceType = "04";
        res.data.item.parentName = this.parentName || "父菜单";
        res.data.item.parentId = this.searchModel.parentId;
        this.addModel = res.data.item;
        
      });
    },

    treeFetch(val, name) {
      // 针对当前选中的id
      this.$set(this.searchModel, "parentId", val);
      this.parentName = name;
      this.$refs.tableMenu.init();
    },

    clickNode(node) {
      this.$set(this.where, 'parentId', node.id);
      // 获取当前树的节点
      if (this.activeId == node.id) {
        this.$refs.tree.setCurrentKey();
        this.$set(this.searchModel, "parentId", "");
        this.parentName = "";
        this.activeId = "";
        this.$refs.tableMenu.init();
        return;
      }
      this.parentName = node.name;
      this.activeId = node.id;
      this.$set(this.searchModel, "parentId", node.id);
      this.$refs.tableMenu.init();
    },

    restTree() {
      this.activeId = "";
      this.parentName = "";
      this.rootNode.childNodes = [];
      this.loadNode(this.firstNode, this.firstResolve); // 再次执行懒加载的方法
    },

    loadNode(node, resolve) {
      // 获取树形数据
      let model = {};
      let id = "";
      if (node.level === 0) {
        this.rootNode = node;
        this.firstNode = node;
        this.firstResolve = resolve;
        model = { org: this.searchModel.org };
      } else {
        id = node.data.id;
        model = { id, org: this.searchModel.org };
      }
      menuTree(model).then((res) => {
        resolve(res.data || []);
      });
    },

    search(val) {
      // 搜索事件
      this.searchModel.menuName = val.name;
      this.where = this.searchModel;
      this.$refs.tableMenu.init();
    },
  },

  created() {
    this.searchModel.org = this.$route.query.org || 10;
  },
  mounted() {
    this.$refs.tableMenu.init();
  },
};
</script>

<style lang="scss" scoped>
.pageContent {
  position: relative;
  width: 100%;
  height: 100%;
  justify-content: space-between;
  display: flex;
  .left {
    width: 240px;
    min-width: 240px;
    height: 98%;
    border: 1px solid #e2e2e2;
    padding: 5px;
    margin-right: 15px;
    overflow: auto;
  }
  .right {
    width: calc(100% - 255px);
    height: 100%;

    .content {
      height: calc(100% - 50px);
    }
  }
}


.icon{
  font-size: 14px;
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
