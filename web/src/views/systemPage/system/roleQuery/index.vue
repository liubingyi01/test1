<template>
  <!-- 系统管理-角色管理页面 -->
  <div class="scrollResponseContent">
    <!-- 搜索栏区域 -->
    <bw-search :cols="searchList" :selectUpdate="selectUpdates" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'sysRole_add'" @click="role_add" type="primary">新增</el-button>
      </template>
    </bw-search>

    <!-- 表格展示区域 -->
    <bw-table class="content" :cols="tableList" ref="table" :pageSize="15" url="/sys/role/load.do" :where="where" height="100%">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'sysRole_auth'" @click="auth(val.data)">授权</el-button>
        <el-button size="small" type="text" v-permission="'sysRole_edit'" @click="update(val.data)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'sysRole_del'" @click="del(val.data)">删除</el-button>
      </template>
    </bw-table>

    <!-- 弹窗事件(新增-编辑) -->
    <bw-popup :show.sync="show" :title="nowTitle" :width="60" :model.sync="formModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formList" :model.sync="formModel" :selectUpdate="uploadSelect" ref="formList"></bw-form>
    </bw-popup>

    <!-- 授权弹窗 -->
    <bw-popup :show.sync="admin" title="角色权限" :width="50" class="popup">
      <div class="line mb-12">
          <span>角色名称:</span>
          <el-tooltip class="item" effect="dark" :open-delay="500" :content="editName" placement="top-start">
            <div style="width:300px;overflow: hidden;text-overflow: ellipsis;white-space: nowrap;">{{editName}}</div>
          </el-tooltip>
          <div class="rightBtns">
            <el-button size="mini" @click="admin = false">取消</el-button>
            <el-button @click="nowSave" type="primary" size="mini">立即绑定</el-button>
          </div>
        </div>
        <div class="line active">
          <span style="width:70px;">功能列表</span>
          <div style="margin-left:10px;width:calc(100% - 70px);height: 400px;overflow: auto;">
            <el-tree ref="tree" :default-expand-all="true" :data="adminData" show-checkbox node-key="id"
              :default-checked-keys="active" :props="{children: 'nodes', label: 'name'}"
            ></el-tree>
          </div>
        </div>
    </bw-popup>

  </div>
</template>

<script>
import {
  roleAdd, roleSave, roleDel, roleUpdate, menuBtn, roleBind, roleEdit, menuAdd } from '@/api/systemAdmin';
import { searchList, tableList, formList } from "./custom"
import { getParamsIds } from "@/utils/auth"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return {
      // 搜索栏配置项
      searchList,
      selectUpdates: {},
      model: {},

      // 表格配置项
      tableList,
      where: { org: 10 },

      // 表单配置项
      show: false,
      nowTitle: '',
      formList,
      formModel: {},
      uploadSelect: {},

      // 授权配置项
      admin: false,
      // 当前授权的用户姓名
      editName : '', 
      nowActiveId: '',
      adminData: [],
      dela: [],
      // 存放当前用户所拥有的权限节点id
      active: [],
      delaAll: [],
      // 存放目录
      nowList: [],
      finallyItem: [],

    }
  },
  methods:{
    // 搜索事件
    search(val){
      if(!val.org){ val.org = 10 }
      this.where = val;
      this.$refs.table.init();
    },
    // 顶部新增事件
    role_add(){
      this.nowTitle = '新增角色';
      roleAdd({ org: 10 }).then((res) => {
        this.show = true;
        res.data.dicItems.forEach(v=>{
          this.$set(this.uploadSelect, v.name, v.values)
        })
        this.formModel = res.data.item;
      });
    },
    // 扁平化数据(排除所有的父级目录，因为不能默认全部选中)
    delayering(data) { 
      if (!Array.isArray(data)) { return }
      data.forEach((v) => {
        if (v.nodes && v.nodes.length > 0) {
          this.delayering(v.nodes);
        } else {
          this.dela.push(v);
        }
      });
    },
    // 筛选出符合后端的值
    filterBack(val) {
      val.forEach((v) => {
        const model = [];
        const active = this.delaAll.find((j) => j.id == v);
        if (active) {
          model.push(active);
          active && active.parentId && this.filterBack([active.parentId]);
        } else {
          v != '0' && model.push(v);
        }
        model.reverse();
        this.nowList.push(...model);
      });
    },
    // 对数据进行去重切割（拿到最终数据）
    cutting(val) {
      const object = {};
      const objres = val.reduce((item, next) => {
        object[next.id] ? '' : (object[next.id] = true && item.push(next));
        return item;
      }, []);
      this.finallyItem = getParamsIds(objres);
    },
    // 筛选出当前用户拥有的权限节点
    filterAdmin() {
      this.dela.forEach((v) => {
        if (v.checked) {
          this.active.push(v.id);
        }
      });
    },
    // 拿到所有的目录，包括父级目录，因为要来做查询
    delayerAll(data) {
      if (!Array.isArray(data)) { return }
      data.forEach((v) => {
        this.delaAll.push(v);
        if (v.nodes && v.nodes.length > 0) {
          this.delayerAll(v.nodes);
        }
      });
    },
    // 授权事件
    auth(val){
      // 弹窗打开前清空上一次的选择
      this.active = [];
      this.dela = [];
      this.delaAll = [];
      this.nowList = [];
      this.nowActiveId = '';
      this.finallyItem = [];

      this.editName = val.roleName.toString();
      this.nowActiveId = val.id;
      this.admin = true;
      menuBtn({ roleId: val.id }).then((res) => {
        if (res.data) {
          this.adminData = res.data.roleMenuTree;
          this.delayering(res.data.roleMenuTree);
          this.delayerAll(res.data.roleMenuTree);
          this.filterAdmin();
        }
      });
    },
    nowSave(){
      // 立即绑定事件(提交)
      const selectNode = this.$refs.tree.getCheckedKeys();
      // 格式化成为符合后端的参数
      this.nowList = [];
      this.filterBack(selectNode);
      this.cutting(this.nowList);
      const model = {
        menuIds: this.finallyItem,
        org: '10',
        roleId: this.nowActiveId,
      };
      roleBind(model).then((res) => {
        this.$message.success(res.msg);
        this.$refs.table.init(true)
        this.admin = false;
      });
    },
    // 编辑事件
    update(val){
      this.nowTitle = '角色编辑';
      roleEdit({ roleId: val.id }).then(res=>{
        this.show = true;
        res.data.dicItems.forEach(v=>{
          this.$set(this.uploadSelect, v.name, v.values)
        })
        this.formModel = res.data.item;
      })
    },
    // 新增编辑保存事件
    save(){
      this.$refs.formList.verify().then(()=>{
        if(this.formModel.id){
          roleUpdate(this.formModel).then((res) => {
            this.$message.success(res.msg);
            this.$refs.table.init(true);
            this.show = false;
          });
        }else{
          roleSave(this.formModel).then((res) => {
            this.$message.success(res.msg);
            this.$refs.table.init();
            this.show = false;
          });
        }
      })
    },
    // 删除事件
    del(val){
      this.$confirm('是否要删除这条记录？', "提示信息").then(()=>{
        roleDel({ id: val.id }).then((res) => {
          if(res.code == '0'){
            this.$message.success(res.msg);
            this.$refs.table.init(true);
          }
        })
      })
    },
    // 获取搜索栏的下拉选择数据
    initSearchSelect(){
      menuAdd({ org: 10 }).then((res) => {
        let model = res.data.dicItems.find(v=> v.name == 'org');
        if(model){
          this.$set(this.selectUpdates, 'org', model.values);
          let item = model.values.find(v=> v.value == 10)
          this.$set(this.model, 'org', item.value);
        }
      });
    }
  },
  created(){
    this.initSearchSelect()
  },
  mounted(){
    this.$refs.table.init()
  }
}
</script>

<style lang="scss" scoped>
.active {
  width: 100%;
  height: 400px;
  overflow: auto;
}
.line {
  width: 100%;
  display: flex;
  .rightBtns {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: flex-end;
  }
}
.part {
  width: 100%;
  height: 100%;
  .title {
    width: 100%;
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}

.content {
  height: calc(100% - 50px);
}
</style>