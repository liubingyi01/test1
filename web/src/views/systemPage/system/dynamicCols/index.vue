<template>
  <div>
    <!-- 存放树形组件角色分配 -->
    <bw-search :cols="searchList"  :model="model" @search="search">
        <template #btns>
          <el-button size="small" v-permission="'dyncTbHead_add'" @click="addCols" type="primary">新增</el-button>
          <el-button size="small" v-permission="'dyncTbHead_batchDel'" @click="batchDelCols" type="primary">删除</el-button>
          <el-button size="small" v-permission="'dyncTbHead_import'" @click="uploader" type="primary">导入</el-button>
          <el-button size="small" v-permission="'dyncTbHead_export'" @click="exportCols" type="primary">导出</el-button>
        </template>
    </bw-search>

    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/dyncTbHead/load.do" :where="where" :height="mainHeight - 110" @select="selectAll">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'dyncTbHead_edit'" @click="editCols(val)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'dyncTbHead_del'" @click="delCols(val)">删除</el-button>
      </template>
    </bw-table>

    <bw-popup :show.sync="show" :title="title" :width="60" :model.sync="formModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formlist" :model.sync="formModel" :selectUpdate="updateRadio" ref="formlist"></bw-form>
    </bw-popup>


      <!-- 导入文件的弹窗 -->
    <bw-popup :show.sync="fileShow" :width="50" title="导入文件">
      <template #customize>
        <div style="margin:10px 0px;" class="d-flex jc-end ai-center">
          <el-button size="mini" @click="fileShow = false">取消</el-button>
          <el-button type="primary" size="mini" @click="uploadFi">下载模板</el-button>
          <el-button type="primary" size="mini" @click="fileSave">保存</el-button>
        </div>
        <bw-upload v-model="files"  allowFileType="xls,xlsx"></bw-upload>
      </template>
    </bw-popup>
  </div>
</template>

<script>
import { dyncTbHead, HeadSave, HeadDelAll, HeadExp, HeadDel, HeadUpdate, saveRoleImport, downDyncTbHeadTemp,} from '@/api/systemAdmin';
import { searchList, tableList, formlist } from "./custom"
import { asyncExport } from "@/utils/auth"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      files:[],
      fileShow : false,
      fileId : '', // 上传文件id
      searchList, tableList, formlist,
      where:{},
      searchModel : {
        fdTbCode: '',
        fdField: '',
        fdName: '',
      },
      updateRadio : { // 需要动态绑定到弹窗中的值
        fdIsPri: '',
        fdIsFixed: '',
        fdIsMust: '',
        fdIsDef: '',
      },
      formModel : {},
      model : {},
      title : '',
      show : false,
      selectDel : [],
    }
  },
  methods:{
    uploader(e) {
      this.fileShow = true
    },

    uploadFi() {
      // 下载模板事件
      const loading = loadingPop('文件正在下载中...');
      downDyncTbHeadTemp().then((res) => {
        asyncExport(res, loading);
      }).catch(() => loading.close());
    },

    fileSave() {
      // 保存上传文件事件
      if (this.files.length) {
        saveRoleImport({ attId: this.files[0].attId }).then((res) => {
          if (res.code == 0) {
            this.$message.success(res.msg);
            this.fileShow = false;
          }
        });
      } else {
        this.$message.error('请先上传数据');
      }
    },

    selectAll(val) {
      // 获取到用户勾选的值
      this.selectDel = val;
      // val.forEach((v) => {
      //   this.selectDel.push(v.id);
      // });
    },

    search(val) {
      // 搜索事件
      this.searchModel = val;
      this.where = val;
      this.$refs.table.init();
    },

    save() {
      // 保存事件及其编辑事件
      (this.$refs).formlist.verify().then(() => {
        if (this.formModel.id) {
          HeadUpdate(this.formModel).then((res) => {
            this.$message.success(res.msg);
            this.$refs.table.init(true);
            this.show = false;
          });
        } else {
          HeadSave(this.formModel).then((res) => {
            this.$message.success(res.msg);
            this.$refs.table.init(true);
            this.show = false;
          });
        }
      }).catch(() => {});
    },

    addCols() {
      // 新增事件
      this.title = '新增';
      dyncTbHead({}).then((res) => {
        res.data.dicItems.forEach((v) => {
          Object.keys(this.updateRadio).forEach((j) => {
            if (v.name == j) {
              this.$set(this.updateRadio, j, v.values);
            }
          });
          this.formModel = res.data.item;
          this.show = true;
        });
      });
    },

    batchDelCols() {
      // 删除事件
      if (this.selectDel.length == 0) {
        return this.$message.error('请选择您要删除的记录');
      }
      this.$confirm('确定删除吗？', "提示信息").then(() => {
        HeadDelAll({ ids: this.selectDel }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true);
        });
      }).catch(() => {});
    },

    exportCols() {
      // 导出事件
      this.$confirm('是否确认导出？', "提示信息").then(() => {
        const loading = loadingPop('文件正在下载中...');
        HeadExp({}).then((res) => {
          asyncExport(res, loading);
          this.$message.success('导出成功');
        }).catch(() => { loading.close(); });
      }).catch(() => {});
    },

    async editCols(val) {
      const res = await dyncTbHead({});
      res.data.dicItems.forEach(v=> { this.$set(this.updateRadio, v.name, v.values) })
      // 编辑事件
      this.show = true;
      this.title = '编辑';
      const temp = { ...val.data };
      temp.fdOrder = temp.fdOrder ? temp.fdOrder : '';
      this.formModel = temp;
    },

    delCols(val) {
      // 表格内删除事件
      this.$confirm('确定删除吗？', "提示信息").then(() => {
        HeadDel({ id: val.data.id }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true);
        });
      });
    },

    importCols() {
      // 导入事件
      this.fileShow = true;
    },
  },
  mounted(){
    this.$refs.table.init();
  }
}
</script>

<style lang="scss" scoped>
.department{
  width: 100%;
  height: 100%;
  justify-content: space-between;
  display: flex;
  .left{
    width: 20%;
    height: 100%;
  }
  .right{
    width: 75%;
    height: 100%;
  }
}
</style>
