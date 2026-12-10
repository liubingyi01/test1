<template>
  <!-- 此组件为系统表格组件 -->
  <div class="bwTable">
    <el-table
      v-bind="$attrs" 
      ref="plTable" :data="computedData" :height="height" :max-height="height" :row-class-name="tableRowClassName"
      :row-key="rowId" :expand-row-keys="expandRowkeys" :load="load" :tree-props="treeProps" size="small"
      tooltip-effect="dark" border :lazy="lazy" :highlight-current-row="highlightCurrentrow"
      @header-dragend="headerDragend"
      @row-click="rowclick"
      @cell-click="cellClick"
      @select-all="selectAll"
      @select="selectOne"
      @sort-change="sortChange"
      @current-change="handleCurrentChange"
    >
      <template v-if="reload">
        <!-- 勾选列 -->
        <el-table-column :key="'selection'" align="center" header-align="center" type="selection" width="55" fixed v-if="select"/>
        <!-- 序号列 -->
        <el-table-column :key="'index'" align="center"  header-align="center" type="index" show-overflow-tooltip width="100" fixed :index="indexMethod" v-if="serial" >
          <template slot="header">
            <span style="white-space: nowrap;">序号</span>
            <i class="el-icon-s-tools indexIcon" id="indexIcon" @click="dragShow"></i>
          </template>
        </el-table-column>

        <!-- 自定义生成列 -->
        <el-table-column v-for="(item , i) in computedColumns" :key="item.prop + i" show-overflow-tooltip :prop="item.prop" 
        :label="item.label" :fixed="item.fixed" :min-width="item.width" :align="item.align || 'center'"  header-align="center"
        :sortable="item.sortable" 
        >
          <!-- 自定义表头 -->
          <template v-slot:header="scope" v-if="item.headerSlot">
            <slot :name="item.headerSlot" :data="scope.row" :row="scope.row" :index="scope.$index" :column="item"></slot>
          </template>
          
          <template v-slot:default="scope" v-if="item.type != 'merge'">
            <!-- 自定义列 -->
            <template v-if="item.type == 'custom'" >
              <slot :name="item.prop" :data="scope.row" :row="scope.row" :index="scope.$index" :column="item"></slot>
            </template>

            <!-- 文字展示列 -->
            <template v-if="item.type == 'text'">
              <span>{{scope.row[item.prop]}}</span>
            </template>
          </template>

          <!-- 多级表头 -->
          <template v-if="item.type == 'merge'" >
            <bw-table-item :item="item" v-for="(item, index) in item.merge" :key="'merge' + index"></bw-table-item>
          </template>
        </el-table-column>
      </template>
    </el-table>

    <!-- 分页器 -->
    <el-pagination
      class="jc-end d-flex ai-center mt-10" v-if="counts" @size-change="SizeChange" @current-change="pageOffsetChange"
      :current-page.sync="offset" background :page-sizes="limit" :page-size="size" layout="total, sizes, prev, pager, next, jumper" :total="counts"
    ></el-pagination>

    <!-- 表头拖拽 -->
    <bw-popup :show.sync="show" title="表头字段排序" :width="60" @confirm="confirm" :showBtn="true">
      <dragCols ref="dragCols" :dragList="columns" @option="colsOption" :selectActive="selectActive"></dragCols>
    </bw-popup>
    
  </div>
</template>

<script>
import { props, filterSelectRow, removeSelectRow, removeSelectRowOne, forMatAsyncAllTbHeadCols } from "./public/index";
import { asyncTbHeadUrl } from "@/config"
import { copy } from '@/utils/auth';
import request from "@/utils/request";
import bwTableItem from "./bwTableItem/index.vue";
import dragCols from "./dragCols/index.vue"
export default {
  components:{
    bwTableItem,
    dragCols
  },
  props: props,
  // 计算属性
  computed:{
    counts(){ return this.count || this.countUrl },
    computedColumns(){ return (this.columns || []).filter(v=> !v.hidden) },
    computedData(){ return this.data.length ? this.data : this.tableData || [] }
  },
  watch:{
    // 监听配置项的变化，同时冻结属性，减少属性的双向绑定
    cols:{ 
      handler(n){
        this.columns = copy(n);
      },
      deep: true,
      immediate: true
    },
    resourceCode: {
      handler(n){
        this.initResourceCode()
      },
      immediate: true
    }
  },
  data() {
    return {
      data: [],
      columns: [],
      // 记录滚动位置
      scrollTop: 0,
      // 分页器参数
      size: this.pageSize,
      offset: 1,
      // 本地url地址请求分页数据
      countUrl: 0,
      // 控制拖拽表头的弹窗
      show: false,
      // 表头默认勾选的数据
      selectActive: [],
      // 存储当前表格所有勾选的数据
      selectEchoArr: [],
      // 重新渲染插槽占位
      reload: true,
    };
  },
  methods: {
    // 打开拖拽弹窗
    async dragShow(){
      this.show = true;
      await this.$nextTick();
      this.$refs.dragCols.init(this.resourceCode)
    },
    // 加载表头资源code
    async initResourceCode(){
      if(!this.resourceCode){ return }
      const res = await request({ url: asyncTbHeadUrl, method: 'post', data: { tbCode: this.resourceCode }})
      this.columns = forMatAsyncAllTbHeadCols(res.data)
    },
    confirm(){
      this.$refs.dragCols.confirm(this.resourceCode);
      this.show = false;
    },
    // 重新排序的表头数据
    colsOption(val){
      if (val.length > 0) {
        this.columns = Object.freeze(val);
      } else {
        this.columns = Object.freeze(this.cols);
      }
      this.selectActive = val;
      this.changeTableDrag(true);
      this.$emit('dragCols', this.columns);
    },
    headerDragend(value){
      this.$emit('headerDragend', value)
    },
    // 当切换表头的时候防止出现错位问题
    changeTableDrag(type = false) {
      console.log(type,"----")
      if (type) {
        this.reload = false
        this.$nextTick(() => {
          this.reload = true;
          this.$nextTick(() => {
            this.$refs.plTable && this.$refs.plTable.doLayout();
          })
        });
      } else {
        this.$nextTick(() => {
          this.$refs.plTable && this.$refs.plTable.doLayout();
        });
      }
    },
    // 清空表格的勾选事件
    clearSelection(){
      this.$refs.plTable.clearSelection();
    },
    // 获取编辑后的值
    bwVirTableData(){ return this.data },
    // 全选事件
    selectAll(row){
      // 当前方法解决当表格数据为0时，表格全选还能勾选的问题
      if(this.data.length == 0){ this.$refs.plTable.clearSelection(); return }
      let arr = row.map(v=> { return v[this.getAttributeKey] });
      if(this.selectEcho){
        if(row.length == 0){
          this.selectEchoArr = removeSelectRow(this.selectEchoArr, this.data, this.getAttributeKey)
        }else{
          this.selectEchoArr.push(...arr);
          this.selectEchoArr = filterSelectRow(this.selectEchoArr);
        } 
      }
      this.$emit('select', arr, row, '', this.selectEchoArr)
    },
    // 勾选单行事件
    selectOne(row, tar){
      let arr = row.map(v=> { return v[this.getAttributeKey] })
      // 存储所有的勾选节点
      if(this.selectEcho){
        this.selectEchoArr.push(...arr);
        this.selectEchoArr = filterSelectRow(this.selectEchoArr);
        this.selectEchoArr = removeSelectRowOne(this.selectEchoArr, row, tar ,this.getAttributeKey);
      }
      this.$emit('select', arr, row, tar, this.selectEchoArr)
    },
    // 适用于多量的数据选中
    partRowSelections (callBack, state) {
      // callBack是判断函数返回需要默认勾选的集合数组，state是选中还是取消选中
      if(callBack instanceof Function){
        this.$refs.plTable.clearSelection();
        this.echoActiveShow(callBack(this.data, state, true))
      }
    },
    // 手动触发表格勾选事件
    echoActiveShow(data, state, type = false){
      this.$nextTick(()=>{
        if(this.selectEcho && this.selectEchoArr){
          data.forEach(v=>{
            if(this.selectEchoArr.find(j => v[this.getAttributeKey] == j)){
              this.$refs.plTable.toggleRowSelection(v, true)
            }
          })
        }else{
          type && data.forEach(row=>{
            this.$refs.plTable.toggleRowSelection(row, state)
          })
        }
      })
    },

    // 排序的计算函数
    indexMethod(index){
      let count = this.count || this.countUrl
      if (count) {
        const numCount = Math.ceil(count / this.size);
        let num = 0;
        if (numCount < this.offset) {
          num = (this.offset - 1 - (this.offset - numCount)) * this.size + index + 1;
          this.offset -= 1;
        } else {
          num = (this.offset - 1) * this.size + index + 1;
        }
        return num;
      }
      return index + 1;
    },

    // 分页器组件函数事件
    SizeChange(e){
      this.size = e;
      let count = this.count || this.countUrl
      if (this.size * this.offset > count) {
        const offset = Math.floor(count / this.size);
        if (offset == 0) { this.offset = 1 }
      }
      // 获取最大页数
      let pageMax = Math.ceil(count / e)
      // 判断跳转页数是否大于最大页数，如果大于，跳转页数就等于最大页数
      if(this.offset <= pageMax){ this.init(true) }
    },

    // 页码分页变化时触发
    pageOffsetChange(e) { 
      this.offset = e;
      this.init(true);
    },

    // 刷新当前页面
    init(bool){
      if(!bool){
        this.offset = 1;
        this.selectEchoArr = [];
      }
      if(this.url){
        this.urlFetch()
      }else{
        this.$nextTick(()=> {
          this.fetch(this.size, this.offset)
        })
      }
    },

    // 当传递url时则通过url刷新表格,请求当前表格数据
    urlFetch(){
      this.$refs.plTable.clearSelection();
      this.$nextTick(()=>{
        let data = Object.assign({ pageSize: this.size, pageOffset: this.offset }, this.where)
        const computedRequest = typeof this.url == 'string' ? request({ url: this.url, method: 'post', data: data}) : this.url(data)
        computedRequest.then(res=>{
          if(res.code == '0'){
            let forMatData;
            // 以下情况就是为了解决返回数据格式不规范的问题
            if(this.forMatData){
              forMatData = this.forMatData(res, data) || []
              if(Array.isArray(forMatData)){
                this.data = forMatData;
                this.countUrl = Number(res.data.count);
              }else{
                this.data = forMatData.data;
                this.countUrl = forMatData.count ? Number(forMatData.count) : 0;
              }
            }else{
              this.data = res.data.items || [];
              this.countUrl = Number(res.data.count);
            }
            
            this.$forceUpdate();

            this.selectEcho && this.echoActiveShow(this.data)
          }
        })
      })
    }
  },
  // 组件销毁钱清空变量，利用垃圾回收机制
  destroyed(){
    this.data = null;
    this.columns = null;
    this.selectActive = null;
    this.selectEchoArr = null;
    // 在组件销毁前解绑watch监听器
  },
};
</script>

<style lang="scss" scoped>
@import url('./public/bwTable.scss');
</style>