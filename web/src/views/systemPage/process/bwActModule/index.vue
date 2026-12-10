<template>
  <!-- 业务流程模块 -->
  <div>
    <bw-search :cols="searchList" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'bwActModule_add'" @click="bwActModule_add" type="primary">新增</el-button>
      </template>
    </bw-search>

    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/flowable/bwActModule/loadRef.do" :where="where" :height="mainHeight - 110" @select="select">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'bwActModule_suspend'" @click="bwActModule_suspend(val)">挂起流程</el-button>
        <el-button size="small" type="text" v-permission="'bwActModule_activate'" @click="bwActModule_activate(val)">激活流程</el-button>
        <el-button size="small" type="text" v-permission="'bwActModule_deploy'" @click="bwActModule_deploy(val)">部署流程</el-button>
        <el-button size="small" type="text" v-permission="'bwActModule_flowChart'" @click="bwActModule_flowChart(val)">流程图</el-button>
        <el-button size="small" type="text" v-permission="'bwProcessDesigner'" @click="bwProcessDesigner(val)">流程图设计</el-button>
        <el-button size="small" type="text" v-permission="'bwActModule_edit'" @click="bwActModule_edit(val)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'bwActMocule_node'" @click="bwActMocule_node(val)">资源授权</el-button>
        <el-button size="small" type="text" v-permission="'bwActModule_del'" @click="bwActModule_del(val)">删除</el-button>
      </template>
    </bw-table>

    <bw-popup :show.sync="show" :title="title" :width="50" :model.sync="popModel" :showBtn="true" @confirm="save">
      <div style="height: 500px; overflow-y:auto;">
        <bw-form :cols="formList" :model.sync="popModel" :selectUpdate="selectUpdate" ref="formList"></bw-form>
      </div>
    </bw-popup>

    <bw-popup :show.sync="previewShow" title="流程图" :width="50">
      <template #customize>
        <div class="layui-form bw-pop-form" style="height:426px;overflow:auto;text-align:center;">
          <img :src="previewSrc" />
        </div>
      </template>
    </bw-popup>
  </div>
</template>

<script>

import {
  bwActModuleAdd,
  bwActModuleSave,
  bwActModuleEdit,
  bwActModuleUpdate,
  bwSuspend,
  bwDeploy,
  bwProcessInstanceImageByKey,
  bwActivate,
  bwDelete,
} from '@/api/process';
const ERR_SUCCESS = '0';
import { searchList, tableList, formList } from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      searchList, tableList, formList,
      where:{},
      filterBtn : {
        bwActModule_suspend: { suspended: '否' },
        bwActModule_del: { suspended: this.filterDel },
        bwActModule_activate: { suspended: '是' },
        bwActModule_flowChart: { deModelId: this.filterDeModelId },
      },
      show : false,
      title : '创建流程节点配置',
      previewSrc : '',
      previewShow : false,

      model : {},
      popModel : {},
      count : 0,
      selectData : [],
      selectUpdate : {},
    }
  },
  methods:{
    filterDel(val, model) { // 判断删除按钮显示隐藏规则
      if (val !== '否') { return true; } return false;
    },

    filterDeModelId(val, model) { // 判断流程图按钮显示隐藏规则
      if (val == '' || val == null || val == 'undefined') {
        return false;
      }
      return true;
    },

    search(val) { // 搜搜事件
      this.model = val.data;
      this.where = val;
      this.$refs.table.init();
    },

    select(val) { // 表格勾选事件
      this.selectData = val;
    },

    reset() { // 重置事件
      this.searchList.forEach((v) => {
        this.$set(this.model, v.prop, '');
      });
      this.$refs.table.init();
    },

    save() { // 弹窗的保存事件
      (this.$refs).formList.verify().then(() => {
        if (this.popModel.id) { // 编辑事件
          bwActModuleUpdate(this.popModel).then((res) => {
            this.$message.success(res.msg);
            this.show = false;
            this.$refs.table.init(true);
          });
        } else { // 新建事件
          bwActModuleSave(this.popModel).then((res) => {
            this.$message.success(res.msg);
            this.show = false;
            this.$refs.table.init(true);
          });
        }
      });
    },

    bwActModule_suspend(val) { // 挂起流程事件
      this.$confirm('所选内容的流程定义将被挂起，是否继续？', "提示信息").then(() => {
        bwSuspend({ id: val.data.id }).then((res) => {
          if (res.code == ERR_SUCCESS) {
            this.$refs.table.init();
            this.$message.success(res.msg);
          } else {
            this.$message.warning(res.msg);
          }
        });
      });
    },

    bwActModule_activate(val) { // 激活流程事件
      bwActivate({ id: val.data.id }).then((res) => {
        if (res.code == ERR_SUCCESS) {
          this.$refs.table.init();
          this.$message.success(res.msg);
        } else {
          this.$message.warning(res.msg);
        }
      });
    },

    bwActModule_deploy(val) { // 部署流程事件
      bwDeploy({ id: val.data.id }).then((res) => {
        if (res.code == ERR_SUCCESS) {
          this.$refs.table.init();
          this.$message.success('部署成功');
        } else {
          this.$message.warning(res.msg);
        }
      });
    },

    bwActModule_flowChart(val) { // 流程图事件
      bwProcessInstanceImageByKey({ processdefinitionKey: 'leave' }).then((res) => {
        if (res.code == ERR_SUCCESS) {
          this.previewShow = true;
          this.previewSrc = `data:image/png;base64,${res.data.item}`;
          this.$message.success(res.msg);
        } else {
          this.$message.warning(res.msg);
        }
      });
    },

    bwProcessDesigner(val) { // 流程图设计事件
      window.open(`/flowableDesiger/index.html#/editor/${val.data.actDeModelId}`);
    },

    bwActModule_edit(val) { // 编辑事件
      this.show = true;
      this.title = '编辑业务模块流程';
      bwActModuleEdit({ id: val.data.id }).then((res) => {
        res.data.dicItems.forEach((v) => {
          this.$set(this.selectUpdate, v.name, v.values);
        });
        this.popModel = res.data.item;
      });
    },

    bwActModule_del(val) { // 事件
      this.$confirm('所选内容及其相关信息将被删除，删除后无法恢复，是否继续？', "提示信息").then(() => {
        bwDelete({ id: val.data.id }).then((res) => {
          if (res.code == ERR_SUCCESS) {
            this.$refs.table.init();
            this.$message.success(res.msg);
          } else {
            this.$message.warning(res.msg);
          }
        });
      });
    },

    bwActModule_add() { // 新增事件
      
      
      this.title = '创建业务模块流程';
      bwActModuleAdd({}).then((res) => {
        this.show = true;
        res.data.dicItems.forEach((v) => {
          this.$set(this.selectUpdate, v.name, v.values);
        });
        this.popModel = res.data.item;
      });
    },

    // 进入详情页
    bwActMocule_node(val) {
      this.$router.push({
        path: '/security/flowable/bwActNode/',
        query: { flowCode: val.data.processdefinitionKey, id: val.data.id },
      });
    }
  },
  mounted(){
    this.$refs.table.init();
  }
}

</script>
