<template>
  <!-- 里程碑页面 -->
  <div>
    <!-- 搜索栏区域 -->
    <bw-search :cols="searchCols" :model="model" @search="search">
      <template #btns>
        <el-button type="primary" size="small" @click="add">新增</el-button>
      </template>
    </bw-search>

    <!-- 表格展示区域 -->
    <bw-table ref="table" :cols="tableCols" url="/sessionData" :where="where" :pageSize="10" :sortChange="sortChange" :handleCurrentChange="handleCurrentChange">
      <template #btns="val">
        <el-button type="text" size="small" @click="remove(val.data)">删除</el-button>
        <el-button type="text" size="small" @click="edit(val.data)">编辑</el-button>
      </template>
      <template #first="val">
        <span style="color: red">{{val.data.first}}</span>
      </template>
    </bw-table>

    <!-- 弹窗展示区域 -->
    <bw-popup :show.sync="show" :title="title" :width="60" :model.sync="modelPop" showBtn @confirm="save">
      <bw-form :cols="formCols" :model.sync="modelPop" ref="form" :selectUpdate="selectUpdate">
        <template #first12>
          <div class="d-flex ai-center mt-2">
            <el-rate v-model="modelPop['first12']" show-score></el-rate>
          </div>
        </template>
      </bw-form>
    </bw-popup>
  </div>
</template>

<script>
import { searchCols, tableCols, formCols } from "./custom"
import { add, deleteItem, update, detail } from "@/api/business/demo"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      // 搜索栏的绑定字段
      searchCols,
      model: {},

      // 表格绑定字段
      tableCols: tableCols,
      where: {},

      // 表单绑定字段
      formCols,
      modelPop: {},
      selectUpdate: {},

      // 弹窗绑定字段
      show: false,
      title: '新增弹窗',
    }
  },
  methods:{
    handleCurrentChange(val){
      console.log(val)
    },
    sortChange(val){
      console.log(val)
    },
    // 搜索事件
    search(val){
      this.where = val;
      this.$refs.table.init()
    },
    // 新增事件
    add(){
      this.title = '新增弹窗';
      this.show = true;
      this.modelPop = {};
    },
    // 表格-删除-方法
    async remove(val){
      await this.$confirm('是否删除当前数据?', "提示信息")
      await deleteItem({ id: val.id })
      this.$message.success('删除成功');
      this.$refs.table.init(true)
    },
    // 表格-编辑-事件
    async edit(val){
      this.title = '编辑弹窗';
      const res = await detail({ id: val.id })
      this.show = true;
      this.modelPop = res.data;
    },
    // 表单-保存-事件
    async save(){
      // 校验表单
      await this.$refs.form.verify();
       // 提交表单
      if(this.modelPop.id){
        // 更新接口
        await update(this.modelPop)
      }else {
        // 新增接口
        await add(this.modelPop)
      }
      this.show = false;
      this.$message.success('提交成功');
      this.$refs.table.init(true);
    }
  },
  mounted(){
    this.$refs.table.init()
  }
}
</script>