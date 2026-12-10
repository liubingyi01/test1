<template>
  <div class="scrollResponseContent">
    <!-- 搜索栏 -->
    <bw-search :cols="searchList" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'batchBindRole'" @click="batchBindRole" type="primary">绑定角色</el-button>
        <el-button size="small" v-permission="'sysOper_add'" @click="oper_add" type="primary">新增</el-button>
        <el-button size="small" v-permission="'sysOper_deleteBatch'" @click="batchDel" type="primary">批量删除</el-button>
        <el-button size="small" v-permission="'sysOper_resetPwd'" @click="restpwd" type="primary">重置密码</el-button>
        <el-button size="small" v-permission="'sysOper_destroy'" @click="destroy" type="primary">永久注销</el-button>
        <el-button size="small" v-permission="'sysOper_frozen'" @click="lock" type="primary">冻结</el-button>
        <el-button size="small" v-permission="'sysOper_normal'" @click="thaw" type="primary">解冻</el-button>
        <el-button size="small" v-permission="'sysOper_import'" @click="removeLock" type="primary">解锁</el-button>
        <el-button size="small" v-permission="'sysOper_import'" @click="operator_toImport" type="primary">导入</el-button>
      </template>
    </bw-search>
    <!-- 表格内容展示栏目 -->

    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/operator/load.do" :where="where"
      @select="selectNode" :forMatData="forMatData" class="content" height="100%">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'sysOper_edit'" @click="edit(val.data)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'sysOper_operRole'" @click="bindRole(val.data)">绑定角色</el-button>
        <el-button size="small" type="text" v-permission="'sysOper_del'" @click="del(val.data)">删除</el-button>
      </template>
    </bw-table>

    <!-- 新增弹窗 -->
    <bw-popup :show.sync="show" :model.sync="addModel" :title="titleText" :width="50">
      <template #customize>
        <div class="d-flex w-100 ai-center jc-end mb-2">
          <el-button size="small" @click="show = false">取消</el-button>
          <el-button size="small" type="primary" @click="save">保存</el-button>
        </div>
        <bw-form :cols="changeFormList" :model.sync="addModel" ref="formlist">
          <template #dept>
            <el-cascader clearable ref="slicepar" v-model="bySlice" :show-all-levels="false" :placeholder="modalKey"
              @change="changeSelect" :props="staProps">
            </el-cascader>
          </template>
          <template #loginTimes>
            <div class="d-flex ai-center">
              <el-time-picker format='HH:mm' value-format="HH:mm" placeholder="起始时间"
                v-model="addModel['timelimLeft']"></el-time-picker>
              <span class="mx-2">-</span>
              <el-time-picker format='HH:mm' value-format="HH:mm" placeholder="结束时间"
                v-model="addModel['timelimRight']"></el-time-picker>
            </div>
          </template>
          <template #iplimit>
            <div class="d-flex ai-center">
              <el-input v-model="addModel['iplimLeft']"></el-input>
              <span class="mx-2">-</span>
              <el-input v-model="addModel['iplimRight']"></el-input>
            </div>
          </template>
        </bw-form>
      </template>
    </bw-popup>

    <!-- 导入文件的弹窗 -->
    <bw-popup :show.sync="fileShow" :width="50" title="导入文件">
      <template #customize>
        <div style="margin: 10px 0px" class="d-flex jc-end ai-center">
          <el-button size="mini" @click="fileShow = false">取消</el-button>
          <el-button type="primary" size="mini" @click="uploadFi">下载模板</el-button>
          <el-button type="primary" size="mini" @click="fileSave">保存</el-button>
        </div>
        <bw-upload v-model="files" allowFileType="xls,xlsx"></bw-upload>
      </template>
    </bw-popup>

    <!-- 绑定角色弹窗 -->
    <bw-popup :show.sync="showSecond" :model.sync="SecondModel" title="绑定角色" :width="50">
      <template #customize>
        <div class="d-flex ai-center jc-end ">
          <el-button size="small" @click="showSecond = false">取消</el-button>
          <el-button size="small" type="primary" @click="saveLine">保存</el-button>
        </div>
        <span><i style="color: red; margin: 0px 5px">*</i>所属角色:</span>
        <div class="btns">
          <el-button-group>
            <el-button :type="active == item.value ? 'primary' : 'info'" size="mini" @click="selectBtn(item)"
              v-for="(item, i) in dicItems[1].values" :key="'btns' + i">
              {{ item.text }}
            </el-button>
          </el-button-group>
        </div>
        <div class="btns">
          <el-checkbox-group v-model="roleIds" class="operChecks">
            <template v-for="(arr, i) in dicItems[0].values">
              <el-checkbox v-if="active == arr.org" :label="arr.value" :key="'arr' + i" :disabled="arr.disabled">
                {{ arr.text }}
              </el-checkbox>
            </template>
          </el-checkbox-group>
        </div>
      </template>
    </bw-popup>
  </div>
</template>

<script>
import {
  operatorSave,
  operatorUpdate,
  removeLock,
  operatorOperRoleBatch,
  operatorDeleteBatch,
  operatorResetPwd,
  operatorDestroy,
  operatorFrozen,
  operatorNormal,
  operatorDelete,
  operatorOperRole,
  operatorBindRole,
  saveFile,
  operatorEdit,
  downRoleImpTemp,
  bindRoleBatch,
  treeData,
} from "@/api/systemAdmin";
import { safetyEvaluation } from "@/config";
import { searchList, tableList, formlist, formlistEdit } from "./custom";
import { asyncExport } from "@/utils/auth"

import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      tableList,
      searchList,
      where: {},
      formlist,
      formlistEdit,
      fileShow: false,
      fileId: "", // 上传文件id
      titleText: "添加用户",
      addModel: {},
      SecondModel: {},
      show: false,
      showSecond: false,
      editTitle: "",
      count: 0,
      files: [],
      searchModel: {
        loginName: "",
        operatorName: "",
      },
      dicItems: [],
      roleIds: [],
      active: "",
      // 当前选择的用户
      operatorId: "",
      // 用户勾选的数据
      operatorIds: [],
      model: {},
      changeFormList: [],
      staProps: {
        // 树形下拉选择框的配置项
        checkStrictly: true,
        label: "name",
        value: "id",
        lazy: true, // 设置lazyLoad，必须配合lazy：true
        lazyLoad: this.getSta,
        emitPath: true,
      },
      bySlice: [], // 次级选择器选择的值
      selectmodel: {},
      formlistSecond: [{ lable: "所属角色" }],
      // 顶部绑定角色
      allChange: false,
    };
  },
  methods: {
    // 格式化数据
    forMatData(res) {
      if (res.data.items) {
        this.operatorIds = [];
        let roleName = [];
        res.data.items.forEach((v) => {
          if (v.roleList) {
            v.roleList.forEach((j) => {
              roleName.push(j.roleName);
            });
          }
          v.roleList = roleName.join();
          roleName = [];
        });
        return res.data.items
      } else {
        return []
      }
    },
    getSta(node, resolve) {
      // 懒加载的添加方法
      const { value } = node;
      treeData({ id: value }).then((res) => {
        resolve(res.data);
      });
    },

    changeSelect(v) {
      // 获取到选择节点的全部路径，以便于拼接参数
      v.forEach((j) => {
        this.$set(this.selectmodel, `layuiTreeCheck_${j}`, j);
        this.$set(this.selectmodel, "parentId", j);
      });
      this.$set(
        this.selectmodel,
        "dept",
        this.$refs.slicepar.getCheckedNodes()[0].label
      );
    },

    sign(val, data) {
      // console.log(val, data);
    },

    batchBindRole() {
      this.allChange = false;
      if (this.operatorIds.length == 0) {
        return this.$message.error("请选择您要绑定的角色");
      }
      if (safetyEvaluation) {
        popPrompt("密码校验", "确认密码:", "", "请输入密码").then((res) => { });
      } else {
        operatorOperRoleBatch({}).then((res) => {
          if (res.code == "0") {
            this.allChange = true;
            this.showSecond = true;
            this.dicItems = res.data.dicItems;
            this.roleIds = res.data.item.roleIds || [];
            this.active = 10;
          }
        });
      }
    },

    uploader(e) {
      // 导入事件
      this.fileId = e;
    },

    uploadFi() {
      downRoleImpTemp({}).then((res) => {
        this.$message.success("下载成功");
        asyncExport(res)
      });
    },

    fileSave() {
      // 保存上传文件事件
      if (this.files.length > 0) {
        saveFile({ attId: this.files[0].attId }).then((res) => {
          if (res.code == 0) {
            this.fileShow = false;
            this.$message.success(res.msg);
            this.$refs.table.init(true);
          }
        });
      } else {
        this.$message.error('请先上传数据');
      }
    },

    search(val) {
      // 搜索事件
      this.where = val;
      this.$refs.table.init();
    },

    save() {
      // 保存事件
      Object.assign(this.selectmodel, this.addModel);
      this.selectmodel.deptId = this.bySlice.pop() || this.addModel.deptId;
      delete this.selectmodel.loginTimes;
      delete this.selectmodel.iplimit;
      this.$refs.formlist
        .verify()
        .then(() => {
          if (this.addModel.id) {
            operatorUpdate(this.selectmodel).then((res) => {
              this.$message.success(res.msg);
              this.$refs.table.init(true);
              this.show = false;
              this.selectmodel = {};
              this.bySlice = [];
            });
          } else {
            let encryptPassword = this.selectmodel.passWord;
            operatorSave({
              ...this.selectmodel,
             passWord: encryptPassword,
             confirmPwd: encryptPassword,
            }).then((res) => {
              this.$message.success(res.msg);
              this.$refs.table.init();
              this.selectmodel = {};
              this.show = false;
              this.bySlice = [];
            });
          }
        })
        .catch(() => { });
    },

    selectNode(val) {
      // 勾选事件
      this.operatorIds = val;
    },

    oper_add() {
      // 新增事件
      this.addModel = {};
      this.bySlice = [];
      this.modalKey = "请选择";
      this.titleText = "添加用户";
      this.changeFormList = this.formlist;
      this.$set(this.formlist[0], "disabled", false);
      this.show = true;
    },

    moreUse(res) {
      // 封装重复用到的提示
      this.$message.success(res.msg);
      this.$refs.table.init(true);
    },

    removeLock() {
      // 解锁事件
      if (this.operatorIds.length == 0) {
        return this.$message.error("请选择您要解锁的用户");
      }
      this.$confirm("是否解除当前选中用户的登录限制？", "提示信息").then(() => {
        removeLock({ operatorIds: this.operatorIds }).then((res) => { });
      });
    },

    batchDel() {
      // 批量删除事件
      if (this.operatorIds.length == 0) {
        return this.$message.error("请选择您要删除的用户");
      }
      this.$confirm("是否删除当前选中用户？", "提示信息").then(() => {
        operatorDeleteBatch({ ids: this.operatorIds }).then((res) => {
          this.moreUse(res);
        });
      });
    },

    restpwd() {
      // 重置密码事件
      if (this.operatorIds.length == 0) {
        return this.$message.error("请选择您要重置的用户");
      }
      this.$confirm("是否重置当前选中用户密码？", "提示信息").then(() => {
        operatorResetPwd({ operatorIds: this.operatorIds }).then((res) => {
          this.moreUse(res);
        });
      });
    },

    destroy() {
      // 永久注销事件
      if (this.operatorIds.length == 0) {
        return this.$message.error("请选择您要注销的用户");
      }
      this.$confirm("是否注销当前选中用户？", "提示信息").then(() => {
        operatorDestroy({ operatorIds: this.operatorIds }).then((res) => {
          this.moreUse(res);
        });
      });
    },

    lock() {
      // 冻结事件 operatorIds
      if (this.operatorIds.length == 0) {
        return this.$message.error("请选择您要冻结的用户");
      }
      this.$confirm("是否冻结当前选中用户？", "提示信息").then(() => {
        operatorFrozen({ operatorIds: this.operatorIds }).then((res) => {
          this.moreUse(res);
        });
      });
    },

    thaw() {
      // 解冻事件
      if (this.operatorIds.length == 0) {
        return this.$message.error("请选择您要解冻的用户");
      }
      this.$confirm("是否解冻当前选中用户？", "提示信息").then(() => {
        operatorNormal({ operatorIds: this.operatorIds }).then((res) => {
          this.moreUse(res);
        });
      });
    },

    edit(val) {
      // 编辑事件
      this.bySlice = [];
      this.titleText = "编辑用户";
      this.changeFormList = this.formlistEdit;
      this.$set(this.formlist[0], "disabled", true);
      this.show = true;
      operatorEdit({ id: val.id }).then((res) => {
        this.addModel = res.data.item;
      });
      this.modalKey = val.dept;
    },

    operator_toImport() {
      // 导入事件
      this.files = [];
      this.fileShow = true;
    },

    selectBtn(val) {
      // 切换身份
      this.active = val.value;
    },

    saveLine() {
      // 绑定身份保存事件
      if (!this.allChange) {
        operatorBindRole({
          operatorId: this.operatorId,
          roleCodes: this.roleIds,
        }).then((res) => {
          this.moreUse(res);
          this.showSecond = false;
        });
      } else {
        bindRoleBatch({
          operatorIds: this.operatorIds,
          roleIds: this.roleIds,
        }).then((res) => {
          this.moreUse(res);
          this.showSecond = false;
        });
      }
    },

    bindRole(val) {
      // 绑定角色事件
      this.allChange = false;
      this.operatorId = val.id;
      operatorOperRole({ operatorId: val.id }).then((res) => {
        this.dicItems = res.data.dicItems;
        this.roleIds = res.data.item.roleIds || [];
        this.active = 10;
        this.showSecond = true;
      });
    },

    del(val) {
      // 删除事件
      this.$confirm("是否删除该用户", "提示信息").then(() => {
        operatorDelete({ id: val.id }).then((res) => {
          this.moreUse(res);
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
  margin: 25px 0px;
}

.content {
  height: calc(100% - 50px);
}

@media (min-width: 1367px) and (max-width: 1600px) {
  .part .searchContent .content .childLine {
    width: 200px !important;
  }
}

.operChecks .el-checkbox {
  width: 260px;
  margin-top: 5px;
}</style>
