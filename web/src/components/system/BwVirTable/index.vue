<template>
  <!-- 此组件为虚拟表格组件，只是用于一次性展示大量数据 -->
  <div>
    <u-table
      v-bind="$attrs"
      ref="plTable"
      class="plTable"
      :height="height"
      :max-height="height"
      :stripe="true"
      use-virtual
      :row-key="rowId"
      fixed-columns-roll
      showHeaderOverflow="title"
      :row-height="rowHeight"
      :big-data-checkbox="true"
      :merge-cells="mergeCells"
      :treeConfig="{
        children: 'children',
        hasChildren: 'hasChildren',
        expandAll: false,
        lazy: true,
        load: load,
      }"
      size="small"
      :row-class-name="tableRowClassName"
      @selection-change="selectionChange"
      @table-body-scroll="scroll"
      border
      widthResize
    >
      <!-- 勾选列 -->
      <u-table-column align="center" type="selection" width="55" fixed v-if="select"/>
      <!-- 序号列 -->
      <u-table-column align="center" label="序号" type="index" show-overflow-tooltip width="100" fixed :index="indexMethod" v-if="serial" />

      <!-- 自定义生成列 -->
      <u-table-column v-for="(item , i) in columns" :key="item.prop + i" :resizable="true" show-overflow-tooltip :prop="item.prop" 
      :tree-node="treeIconProp == item.prop" :label="item.label" :fixed="item.fixed" :width="item.width" :align="item.align || 'center'" 
      header-align="center"
      >
        <template slot-scope="scope">
          <!-- 自定义列 -->
          <template v-if="item.type == 'custom'" >
            <slot :name="item.prop" :data="scope.row" :column="item"></slot>
          </template>

          <!-- 文字展示列 -->
          <template v-if="item.type == 'text'">
            <span>{{scope.row[item.prop]}}</span>
          </template>
        </template>

        <!-- 多级表头 -->
        <template v-if="item.type == 'merge'">
          <vir-table-item :item="item" v-for="(item, index) in item.merge" :key="'merge' + index"></vir-table-item>
        </template>

      </u-table-column>

      <!-- 操作列 -->
      <u-table-column align="center" fixed="right" label="操作" width="150" v-if="changeEdit">
        <template slot-scope="scope">
            <div class="d-flex ai-center jc-center">
              <slot name="btns" :data="scope.row"></slot>
            </div>
        </template>
      </u-table-column>

    </u-table>

    <!-- 分页器 -->
    <el-pagination
      class="jc-end d-flex ai-center mt-10"
      v-if="count" @size-change="SizeChange" @current-change="pageOffsetChange" @prev-click="pageOffsetChange" @next-click="pageOffsetChange"
      :current-page.sync="offset" background :page-sizes="limit" :page-size="size" layout="total, sizes, prev, pager, next, jumper" :total="count"
    ></el-pagination>
  </div>
  
</template>

<script>
import virTableItem from "./virTableItem/index.vue";
import { copy } from '@/utils/auth';
export default {
  components:{
    virTableItem
  },
  props:{
    cols:{ // 自定义配置项
      type: Array,
      default(){ return [] }
    },
    tableData:{ // 表格数据
      type: Array,
      default(){ return [] }
    },
    height: { // 设置表格的高度
      type: [Number , String],
    },
    load:{ // 懒加载的函数回调
      type: Function,
      default: ()=> {}
    },
    mergeCells: { // 需要合并的行和列 {row第几行，col第几列，rowspan  行合并几行，colspan列合并几列}
      type: Array,
      default(){ return [] }
    },
    limit: { // 分页器页码展示数组
      type: Array,
      default(){ return [10, 15 ,20, 30, 50] },
    },
    count: { // 分页器总数
      type: Number,
      default: 0,
    },
    fetch:{ // 分页器回调函数
      type: Function,
      default: ()=> {}
    },
    tableRowClassName:{ // 设置单行状态栏的颜色
      type: Function,
      default: ()=> {}
    },
    getAttributeKey:{ // 勾选框获取的key值集合
      type: String,
      default: 'id'
    },
    select: { // 是否显示勾选框
      type: Boolean,
      default: true
    },
    rowId: { // 懒加载的唯一标识符
      type: String,
      default: 'id'
    },
    treeIconProp: { // 指定树节点的icon展示在哪个节点上
      type: String,
      default: ''
    },
    pageSize: { // 页码
      type: Number,
      default: 10
    },
    changeEdit:{ // 控制操作栏的显示和隐藏
      type: Boolean,
      default: true
    },
    serial:{ // 控制序号列的显示隐藏
      type: Boolean,
      default: true
    }
  },
  watch:{
    // 监听配置项的变化，同时冻结属性，减少属性的双向绑定
    cols:{ 
      handler(n){
        this.columns = Object.freeze(n);
      },
      deep: true,
      immediate: true
    },
    tableData:{
      handler(n){
        this.data = copy(Object.freeze(n));
        this.$nextTick(()=>{
          // 插入数据的方式
          this.$refs.plTable.reloadData(this.data);
          this.fixedToScrollTop();
        })
      },
      immediate: true
    }
  },
  data() {
    return {
      rowHeight: 50,
      columns: [],

      // 记录滚动位置
      scrollTop: 0,

      // 分页器参数
      size: this.pageSize,
      offset: 1,

    };
  },
  methods: {
    // 懒加载的回调事件
    loadChildrenMethod({ row }){
      return this.load(row)
    },
    // 清空表格的勾选事件
    clearSelection(){
      this.$refs.plTable.clearSelection();
    },
    // 获取编辑后的值
    bwVirTableData(){
      return this.$refs.plTable.newTableStore.states.data
    },
    // 数据发生更新的时候不要变更当前位置
    fixedToScrollTop(){
      this.$refs.plTable.pagingScrollTopLeft(this.scrollTop)
    },
    // 虚拟列表滚动事件
    scroll ({scrollTop}) {
      this.scrollTop = scrollTop
    },
    // 选中的数据
    selectionChange(row){
      let arr = row.map(v=> { return v[this.getAttributeKey] })
      this.$emit('select', arr)
    },
    // 指定当前滚动到表格的哪一条数据(参数为当前那一行的数据)
    findscrollToRow(data){
      this.$refs.plTable.scrollToRow(data)
    },
    // 适用于多量的数据选中
    partRowSelections (callBack, state) {
      if(callBack instanceof Function){
        // callBack是判断函数返回需要默认勾选的集合数组，state是选中还是取消选中
        this.$nextTick(()=>{
          this.$refs.plTable.partRowSelections(callBack(this.data), state)
        })
      }
    },
    // 排序的计算函数
    indexMethod(index){
      if (this.count) {
        const numCount = Math.ceil(this.count / this.size);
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
      if (this.size * this.offset > this.count) {
        const offset = Math.floor(this.count / this.size);
        this.fetch(this.size, offset == 0 ? 1 : offset);
      } else {
        this.fetch(this.size, this.offset);
      }
    },

    // 页码分页变化时触发
    pageOffsetChange(e) { 
      this.offset = e;  
      this.fetch(this.size, this.offset)
    },

    // 刷新当前页面
    refresh(pageSize,pageOffset){
      if(pageSize){ this.size = pageSize }
      setTimeout(()=>{
        if(pageOffset){ this.offset = pageOffset }
        this.fetch(this.size, this.offset);
      },40)
      
    },
  },
  // 组件销毁钱清空变量，利用垃圾回收机制
  beforeDestroy(){
    this.data = null;
    this.columns = null;
  },
};
</script>

<style lang="scss" scoped>
@import url('./public/bwVirTable.scss');
</style>