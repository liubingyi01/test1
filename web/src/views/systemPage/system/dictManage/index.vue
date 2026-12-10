<template>
  <div class="scrollResponseContent">
    <!-- 顶部搜索栏 -->
    <bw-search :cols="searchList" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'dictInfo_add'" @click="addDict" type="primary">新增字典</el-button>
      </template>
    </bw-search>

    <!-- 表格展示区域 -->
    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/dictinfo/load.do" :where="where" class="content" height="100%">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'dictCode_load'" @click="loadDict(val)">查看字典数据</el-button>
        <el-button size="small" type="text" v-permission="'dictInfo_edit'" @click="editDict(val)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'dictInfo_delete'" @click="deleteDict(val)">删除</el-button>
      </template>
    </bw-table>

    <bw-popup :title="tac" :show.sync="show" :width="30" :model.sync="popupForm" :showBtn="true" @confirm="save">
      <template #customize>
        <bw-form :model.sync="popupForm" :cols="form" ref="formlist"></bw-form>
      </template>
    </bw-popup>
  </div>
</template>

<script>
import { dictinfoSave, dictinfoDel, dictinfoUpdate,} from '@/api/systemAdmin';
import { searchList, tableList, form } from "./custom"

import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      tac : '新增字典',
      searchList, tableList, form,
      where:{},
      popupForm : {},
      show : false,
      model : {},
      dictEng : '',
    }
  },
  
  methods:{
    addDict() {
      // 新增字典
      this.tac = '新增字典';
      this.show = true;
    },
    
    save() {
      // 保存事件和编辑保存事件
      (this.$refs).formlist
        .verify()
        .then(() => {
          if (this.popupForm.id) {
            // 编辑事件
            const model = {
              id: this.popupForm.id,
              dictEng: this.popupForm.dictEng,
              remark: this.popupForm.remark,
              dictChn: this.popupForm.dictChn,
            };
            dictinfoUpdate(model).then((res) => {
              this.$message.success(res.msg);
              this.$refs.table.init(true);
              this.show = false;
            });
          } else {
            dictinfoSave(this.popupForm)
              .then((res) => {
                // 保存事件
                this.$message.success(res.msg);
                this.$refs.table.init(true);
                this.show = false;
              })
              .catch(() => {});
          }
        })
        .catch(() => {});
    },

    deleteDict(val) {
      // 删除事件
      this.$confirm('是否确认删除当前项?', "提示信息").then(() => {
          dictinfoDel({ id: val.data.id }).then((res) => {
              this.$message.success(res.msg);
              this.$refs.table.init(true);
            })
            .catch(() => {});
        })
        .catch(() => {});
    },

    editDict(val) {
      // 编辑事件
      this.tac = '编辑字典';
      this.popupForm = { ...val.data };
      this.show = true;
    },

    loadDict(val) {
      // 查看字典数据
      this.$router.push(`/security/dictManage/${val.data.id}`);
    },

    // 搜索事件
    search(val) {
      this.dictEng = val.name;
      this.where = { dictEng: val.name };

      this.$refs.table.init()
    },
  },
  mounted(){
    this.$refs.table.init()
  }
}
</script>

<style lang="scss" scoped>
.content {
  width: 100%;
  height: calc(100% - 50px);
}
</style>
