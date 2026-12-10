<template>
  <!-- 里程碑页面-2 -->
  <div>
    <el-tabs v-model="activeName" @tab-click="handleClick">
      <el-tab-pane label="开启跨页勾选" name="first"></el-tab-pane>
      <el-tab-pane label="多级表头自定义" name="second"></el-tab-pane>
      <el-tab-pane label="树表懒加载" name="third"></el-tab-pane>
    </el-tabs>
    <!-- 搜索栏区域 -->
    <bw-search :cols="searchCols" :model="model" @search="search" :foldNum="foldNum"></bw-search>

    <!-- 表格展示区域 -->
    <bw-table :key="activeName" ref="table" :cols="tableCols" url="/sessionData" :where="where" :pageSize="10" :selectEcho="activeName == 'first'" :load="load"
    :forMatData="forMatData" @select="select">
      <template #btns="val">
        <el-button type="text" size="small" @click="remove(val.data)">删除</el-button>
        <el-button type="text" size="small" @click="edit(val.data)">编辑</el-button>
      </template>
      <template #first="val">
        <span style="color: red">{{val.data.first}}</span>
      </template>
    </bw-table>

    <!-- 弹窗展示区域 -->
    <bw-popup :show.sync="show" :title="title" :width="60" :model.sync="modelPop">
      <div class="d-flex ai-center jc-end mb-2">
        <el-button size="small" @click="show = false">取消</el-button>
        <el-button size="small" type="primary" @click="save">确认提交</el-button>
      </div>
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
import { searchCols, tableCols, formCols, tableMergeCols, tableLoadCols } from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      // tabs页签的切换属性
      activeName: 'first',

      // 搜索栏的绑定字段
      searchCols,
      model: {},

      // 表格绑定字段
      tableCols: [],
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
  computed: {
    foldNum(){
      if(this.activeName == 'second'){ return searchCols.length }
      if(this.activeName == 'third'){ return 1 }
      return 3
    }
  },
  methods:{
    // tabs页签切换事件
    handleClick(){
      if(this.activeName == 'first'){ this.tableCols = tableCols }
      if(this.activeName == 'second'){ this.tableCols = tableMergeCols }
      if(this.activeName == 'third'){ this.tableCols = tableLoadCols }
      this.$nextTick(()=>{
        this.$refs.table.init()
      })
    },
    // 格式化数据
    forMatData(res){
      res.data.items.forEach((v,i)=>{
        v.index = i + 1
      })
      return res.data.items
    },
    // 树表懒加载方法
    load(row, treeNode, resolve){
      resolve([
        { first: 'change-load-tree' ,id: `${row.index}-1`, index: `${row.index}-1`, hasChildren: true},
        { first: 'change1-load-tree',id: `${row.index}-2`, index: `${row.index}-2` }
      ])
    },
    // 获取勾选数值
    select(val, rows, tar, all){
      console.log(val, rows, tar, all)
    },
    // 搜索事件
    search(val){
      this.where = val;
      this.$refs.table.init()
    },
    // 表格-删除-方法
    remove(){
      this.$confirm('是否删除当前数据?', "提示信息").then(()=>{
        this.$message.success('删除成功');
        this.$refs.table.init(true)
      })
    },
    // 表格-编辑-事件
    edit(val){
      this.$Post('/edit', { id: val.id }).then(res=>{
        this.show = true;
        this.modelPop = res.data.item;
        this.selectUpdate = res.data.selectUpdate
      })
    },
    // 表单-保存-事件
    save(){
      this.$refs.form.verify().then(()=>{
        this.show = false;
        this.$message.success('提交成功');
        this.$refs.table.init(true);
      })
    }
  },
  mounted(){
    this.handleClick();
  }
}
</script>