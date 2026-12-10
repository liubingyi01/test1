export const props = {
  cols:{ // 自定义配置项
    type: Array,
    default(){ return [] }
  },
  tableData:{ // 表格数据
    type: Array,
    default(){ return [] }
  },
  url:{ // 请求的url地址
    type: [String, Function],
    default: ''
  },
  where:{ // 绑定的搜索条件
    type: Object,
    default(){ return {} }
  },
  forMatData:{ // 格式化数据
    type: Function,
    default: null
  },
  height: { // 设置表格的高度
    type: [Number , String],
  },
  expandRowkeys:{ // 可以通过该属性设置 Table 目前的展开行，需要设置 row-key 属性才能使用，该属性为展开行的 keys 数组。
    type: Array,
    default(){ return [] }
  },
  load:{ // 懒加载的函数回调
    type: Function,
    default: ()=> {}
  },
  treeProps:{ // 渲染嵌套数据的配置选项
    type: Object,
    default(){ return { hasChildren: 'hasChildren', children: 'children' } }
  },
  rowclick:{ // 行点击事件
    type: Function,
    default: ()=>{}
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
  },
  selectEcho:{ // 是否开启翻页记住勾选
    type: Boolean,
    default : false
  },
  sortChange:{ // 排序方法
    type: Function,
    default: ()=> {}
  },
  highlightCurrentrow: { // 是否开启单选高亮
    type: Boolean,
    default: false
  },
  handleCurrentChange:{ // 点击当前行的点击事件
    type: Function,
    default: ()=> {}
  },
  lazy: {
    type: Boolean,
    default: false
  },
  cascadeTick: { // 仅当为树表时，全选和单选需要触发级联选择，此属性不支持跨页勾选
    type: Boolean,
    default: false
  },
  hidden: {
    type: Boolean,
    default: false
  },
  disabledIds: {
    type: Array,
    default(){ return [] }
  },
  mergeProps: {
    type: Array,
    default: () => []
  },
  filterCols: { // 是否显示表格筛选表头功能
    type: Boolean,
    default: false
  },
  cellClick: { // 单元格点击事件
    type: Function,
    default: () => {}
  },
  // 表头资源code
  resourceCode: {
    type: String,
    default: ""
  }
}

// 去重勾选数据
export const filterSelectRow = (arr) =>{
  return Array.from(new Set(arr))
}

// 从中移除勾选数据
export const removeSelectRow = (arr, filter, key) => {
  let ars = filter.map(v=> v[key]);
  let targetArr = [];
  arr.forEach(v=>{
    if(!ars.includes(v)){ targetArr.push(v) }
  })
  return targetArr
}

// 单个取消勾选的时候
export const removeSelectRowOne = (arr, filter, row, key) => {
  let ars = filter.map(v=> v[key]);
  let index = arr.findIndex(v=> v == row[key]);
  if(!ars.find(v=> v == row[key])){ 
    if(index > -1){
      arr.splice(index, 1)
    }
  }
  return arr
}

// 格式化数据全量
export const forMatAsyncAllTbHeadCols = (cols) => {
  return cols.map(v=> {
    return {
      id: v.id,
      label: v.fdName,
      prop: v.fdField,
      type: 'text',
      fixed: v.fdIsFixed == '1' ? 'left' : '',
    }
  })
}

// 格式化数据
export const forMatAsyncTbHeadCols = (cols) => {
  return cols.map(v=> {
    return {
      id: v.id,
      label: v.fdName,
      prop: v.fdField,
      type: 'text',
      fixed: v.fdIsFixed == '1' ? 'left' : '',
      hidden: v.checked != '1' ? true : false,
      // 不允许去除显隐
      isMust: v.fdIsMust == '1'
    }
  })
}