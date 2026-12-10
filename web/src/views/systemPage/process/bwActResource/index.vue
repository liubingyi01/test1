<template>
  <div>
    <div class="content">
      <div class="container">
        <bw-search :cols="searchList"  :model="searchModel" @search="search">
          <template #btns>
            <el-button size="small" v-permission="'bwActResource_add'" @click="bwActResource_add" type="primary">新增</el-button>
            <el-button size="small" v-permission="'bwActResource_delBatch'" @click="bwActResource_delBatch" type="primary">删除</el-button>
            <el-button v-if="$route.query.id" type="primary" size="small" @click="$router.back()">返回</el-button>
          </template>
        </bw-search>

        <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/flowable/bwActResource/load.do" :where="where" :height="mainHeight - 110"  @select="select">
          <template #btns="val">
            <el-button size="small" type="text" v-permission="'toDetail'" @click="toDetail(val)">查看子资源</el-button>
            <el-button size="small" type="text" v-permission="'bwActResource_edit'" @click="bwActResource_edit(val)">编辑</el-button>
            <el-button size="small" type="text" v-permission="'bwActResource_del'" @click="bwActResource_del(val)">删除</el-button>
          </template>
        </bw-table>
      </div>

      <!-- 弹窗内的二次弹窗 -->
      <bw-popup :show.sync="childShow" title="附加资源" :width="20" :model.sync="childModel" :showBtn="true" @confirm="fieldSave">
        <bw-form :cols="childlist" :model.sync="childModel" ref="sliceArr"></bw-form>
      </bw-popup>

      <div class="container">
        <!-- 编辑模块 -->
        <bw-popup :show.sync="showEdit" title="编辑弹窗" :width="60" :model.sync="modelPopEdit">
          <template #customize>
            <div class="d-flex ai-center jc-between mb-2">
              <div>
                <el-button type="primary" size="small" @click="fieldAdd">新增</el-button>
                <el-button type="danger" size="small" @click="fieldDel">批量删除</el-button>
              </div>
              <div>
                <el-button size="small" type="primary" @click="saveEdit">确定</el-button>
                <el-button size="small" type="primary" @click="showEdit = false">取消</el-button>
              </div>
            </div>
            <bw-form :cols="formListEdit" :model.sync="modelPopEdit" :selectUpdate="selectUpdateEdit" ref="formlistEdit"></bw-form>
            <div>
              <bw-table :cols="poplist" ref="tablePoplist" :pageSize="15" url="/sys/flowable/bwActResourceAdditionalFields/load.do" :where="wherePoplist" :height="300" @select="selectFieldId">
              </bw-table>
            </div>
          </template>
        </bw-popup>
      </div>

      <div class="container">
        <!-- 新增模块 -->
        <bw-popup :show.sync="show" title="新增弹窗" :width="60" :model.sync="modelPop" :showBtn="true" @confirm="save">
          <bw-form :cols="formList" :model.sync="modelPop" :selectUpdate="selectUpdate" ref="formlist"></bw-form>
        </bw-popup>
      </div>
    </div>
  </div>
</template>
<script>
import {searchList, tableList, editList, addList, childlist, poplist} from './custom';

import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      childlist,
      poplist,
      count : 0,
      // 表格配置项
      where:{},
      wherePoplist:{},
      tableList : tableList,

      fieldCount : 0, // 弹窗内的总条数
      // 弹窗内表格配置项
      childShow : false,
      childModel : {
        resourceId: '',
      },
      // 控制列表显隐
      // 获取勾选数据
      selectIds : [],
      ids : [], // 存放批量删除的id
      popData : [],
      fieldModel : {
        // 请求参数
      },
      // 定义选中的id
      selectId : '',
      // 搜索模块配置项
      searchList : searchList,
      searchModel : {},
      // 按钮弹窗展示
      customShow : false,
      formListEdit : addList,
      // 新增及其编辑模块配置项
      showEdit : false,
      selectUpdateEdit : {},
      modelPopEdit : {},
      formList : addList,
      // 新增及其编辑模块配置项
      show : false,
      selectUpdate : {},
      modelPop : {},
      selectUpdateOld : [],
    }
  },
  methods:{
    // 统一返回方法
    backToRouter() {
      this.$router.back();
    },
    
    select(val) {
      this.selectIds = val;
    },

    selectFieldId(val) {
      // 弹窗内的表格勾选事件
      this.ids = val;
      // this.ids = [];
      // val.forEach((v) => {
      //   this.ids.push(v.id);
      // });
    },

    fieldAdd() {
      // 弹窗内的新增事件
      this.childModel = { resourceId: this.modelPopEdit.id }
      this.childShow = true;
    },

    fieldSave() {
      // 弹窗内的弹窗中的保存事件
      this.$refs.sliceArr.verify().then(() => {
        let model = Object.assign({}, this.childModel);
        this.$Post(
          '/sys/flowable/bwActResourceAdditionalFields/save.do',
          model,
        ).then((res) => {
          this.$message.success(res.msg);
          this.childShow = false;
          this.$refs.tablePoplist.init(true);
        });
      });
    },

    fieldDel() {
      // 弹窗内的批量删除事件
      if (this.ids.length == 0) {
        return this.$message.error('请选择需要删除的内容');
      }
      this.$confirm('是否确认删除？', "提示信息").then(() => {
        this.$Post(
          '/sys/flowable/bwActResourceAdditionalFields/deleteBatch.do',
          { ids: this.ids },
        ).then((res) => {
          this.$message.success(res.msg);
          this.$refs.tablePoplist.init(true);
        });
      });
    },

    // 顶部批量删除事件
    bwActResource_delBatch() {
      if (this.selectIds.length == 0) {
        return this.$message.error('请先选择一条数据');
      }
      this.$confirm(
        '所选项目及相关信息将被删除，删除后无法恢复，是否继续？',
        '提示信息',
      ).then(() => {
        this.$Post('/sys/flowable/bwActResource/deleteBatch.do', {
          ids: this.selectIds,
        }).then((res) => {
          if (res.code == '0') {
            this.$refs.table.init(true);
          }
        });
      });
    },

    // 表格内删除事件
    bwActResource_del(row) {
      this.$confirm(
        '所选项目及相关信息将被删除，删除后无法恢复，是否继续？',
        '提示信息',
      ).then(() => {
        this.$Post('/sys/flowable/bwActResource/delete.do', {
          id: row.data.id,
        }).then((res) => {
          if (res.code == '0') {
            this.$message.success(res.msg);
            this.$refs.table.init(true);
          }
        });
      });
    },

    search(val) {
      this.searchModel = val;
      this.where = val;
      this.where.parentId = this.$route.query.id || '0';
      this.$refs.table.init();
    },

    selectChangeEdit(val) {
      if (val == 'btn') {
        this.$set(this.formListEdit[1], 'type', 'select');
        this.$set(this.selectUpdateEdit, 'resourceCode', this.selectUpdateOld);
      } else {
        this.$set(this.formListEdit[1], 'type', 'text');
        this.$set(this.selectUpdateEdit, 'resourceCode', []);
        this.$nextTick(() => {
          this.$set(this.modelPopEdit, 'resourceCode', '');
        });
      }
    },

    // 编辑事件
    bwActResource_edit(row) {
      this.formListEdit = JSON.parse(JSON.stringify(editList));
      this.$set(this.formListEdit[0], 'fn', this.selectChangeEdit);
      this.childModel.resourceId = row.data.id;
      this.fieldModel.resourceId = row.data.id;
      this.$Post('/sys/flowable/bwActResource/edit.do', {
        id: row.data.id,
      }).then((res) => {
        if (res.code == '0') {
          this.modelPopEdit = res.data.item;
          this.showEdit = true;
          this.$nextTick(() => {
            res.data.dicItems.forEach((v) => {
              if (v.name != 'resourceCode') {
                this.$set(this.selectUpdateEdit, v.name, v.values);
              } else {
                this.selectUpdateOld = v.values;
              }
            });
            if (this.modelPopEdit.type == 'btn') {
              this.selectChangeEdit('btn');
            }
            this.wherePoplist = {
              resourceId: row.data.id
            };
            this.$refs.tablePoplist.init();
          });
        }
      });
      
    },

    saveEdit() {
      // 编辑事件更新操作
      (this.$refs).formlistEdit.verify().then(() => {
        if (this.modelPopEdit.id) {
          this.$Post('/sys/flowable/bwActResource/update.do', this.modelPopEdit).then(
            (res) => {
              if (res.code == '0') {
                this.showEdit = false;
                this.$message.success(res.msg);
                this.wherePoplist = {};
                this.$refs.table.init(true);
              }
            },
          );
        }
      });
    },

    // 进入详情页
    toDetail(val) {
      this.$router.push({
        path: '/security/flowable/bwActResource/',
        query: { id: val.data.id },
      });
    },

    save() {
      // 新增事件保存操作
      (this.$refs).formlist.verify().then(() => {
        this.modelPop.parentId = this.$route.query.id || '0';
        this.$Post('/sys/flowable/bwActResource/save.do', this.modelPop).then(
          (res) => {
            if (res.code == '0') {
              this.show = false;
              this.$message.success(res.msg);
              this.$refs.table.init(true);
            }
          },
        );
      });
    },


    selectChange(val) {
      if (val == 'btn') {
        this.$set(this.formList[1], 'type', 'select');
        this.$set(this.selectUpdate, 'resourceCode', this.selectUpdateOld);
      } else {
        this.$set(this.formList[1], 'type', 'text');
        this.$set(this.selectUpdate, 'resourceCode', []);
        this.$nextTick(() => {
          this.$set(this.modelPop, 'resourceCode', '');
        });
      }
    },

    // 新增事件
    bwActResource_add() {
      this.formList = JSON.parse(JSON.stringify(addList));
      this.$set(this.formList[0], 'fn', this.selectChange);
      this.$Post('/sys/flowable/bwActResource/add.do', {}).then(
        (res) => {
          if (res.code == '0') {
            this.modelPop = res.data.item;
            this.show = true;
            this.$nextTick(() => {
              res.data.dicItems.forEach((v) => {
                if (v.name != 'resourceCode') {
                  this.$set(this.selectUpdate, v.name, v.values);
                } else {
                  this.selectUpdateOld = v.values;
                }
              });
            });
          }
        },
      );
    },

    // 预览按钮事件
    bwActResource_showFile(val) {
      this.$Post(
        '/bwCostAnalyse/bwCostAnalyseController/getCostFileInfo.do',
        { businessIdZjservice: val.data.id },
      ).then((res) => {
        if (res.data) {
          this.$router.push({
            path: '/business/sys/flowable/bwActResource/zjwjReview',
            query: {
              id: res.data.attrIdZjservice,
            },
          });
        }
      });
    }
  },
  watch:{
    $route:{
      handler(){
        this.where = {parentId: this.$route.query.id || '0'}
        this.$refs.table.init();
      }
    }
  },
  mounted(){
    this.where = {parentId: "0"}
    this.$refs.table.init();
  }
}
</script>
