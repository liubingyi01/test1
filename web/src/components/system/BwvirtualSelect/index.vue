<template>
  <!-- 无限下拉组件（携带查询） -->
  <div class="virtualSelect" v-clickOutSide:[show]="clickOutSide">
    <!-- 选则展示区域 -->
    <div class="el-input showNoText" @click="scrollShowList ">
      <div :class="['el-input','el-input--suffix' ,show ? 'is-focus': '', disabled ? 'is-disabled': ''] ">
        <div class="el-input__inner" v-if="multiple"></div>
        <div class="el-input__inner showTip" v-else>{{ value | valFindName}}</div>
        <span class="placeHolder" v-if="!noDataFn()">请选择</span>
      </div>
    </div>

    <!-- 下拉选择图标 -->
    <i v-if="showIconType" :class="[show ? 'el-icon-arrow-up' : 'el-icon-arrow-down', 'showIcon']" 
    @mouseenter="showIconType = false" @mouseout="showIconType = true"></i>

    <!-- 清空图标 -->
    <i v-else class="el-icon-circle-close showIcon" @mouseout="showIconType = true" @click="clearAble"></i>

    <!-- 多选时的盒子提示tips -->
    <div class="multiple" v-if="multiple && value.length" @click="scrollShowList">
      <el-tag type="info" class="mx-2" size="small" closable :key="value[0]" @close="handleClose">{{value[0] | valFindName}}</el-tag>
      <el-tag type="info" class="num" size="small" v-if="value.length > 1">+ {{value.length}}</el-tag>
    </div>

    <transition-group name="fade">
      <!-- 搜索事件 -->
      <el-input key="search" v-if="show" class="searchPop" @keyup.enter.native="search" v-model.trim="searchValue" 
      placeholder="请搜索（回车搜索）" suffix-icon="el-icon-search" autofocus></el-input>

      <!-- 无数据节点 -->
      <div key="noData" class="noData animation el-select-dropdown" v-if="(list.length == 0 && show) || showNoData">无数据</div>

      <div key="virtual" v-loading="fuzzyLoading" class="scrollList animation el-select-dropdown"  v-if="list.length && show && !showNoData"
       ref="scrollList" @scroll="scrollChange">
        <!-- 计算虚拟高度 -->
        <div ref="scrollBar"></div>
        <!-- 显示dom元素 -->
        <div class="scrollBar" ref="showList">
          <div class="line d-flex ai-center jc-between" v-for="(item,i) in list" :key="'item_' + i" @click="selectChild(item,i)">
            <span :class="['ecli', activeFunc(item.value) ? 'active' : '']" :title="item.label || item.text">
              {{item.label || item.text}}
            </span>
          </div>
        </div>
      </div>
    </transition-group>
  </div>
</template>

<script>
let that;
export default {
  props:{
    model : { // 绑定对象
      type: [Array, String],
    },
    item: { // 配置项
      type: Object,
      default(){ return {} }
    },
    select: { // 下拉选择更新
      type: Array,
      default(){ return [] }
    },
  },
  watch:{
    model:{
      handler(n){
        this.value = n;
        setTimeout(()=>{
          if(this.item.multiple && !Array.isArray(n)){
            this.value = [];
            this.value.push(n);
          }
        },100)
      },
      immediate: true
    },
    item:{
      handler(n){
        this.disabled = n.disabled;
        this.multiple = n.multiple
      },
      immediate: true
    },
    select:{
      handler(n){
        this.showNoData = false;
        this.allList = Object.freeze(n);
      },
      immediate: true
    }
  },
  data(){
    return {
      // 组件绑定字段
      value: '',
      // 是否禁用
      disabled: false,
      // 是否多选
      multiple: false,
      // 下拉枚举值
      allList: [], 
      // 控制图标
      showIconType: true,
      show: false,
      // 起始索引
      start: 0,
      // 结束索引
      end: 15,
      // 显示行高
      itemHeight: 34,
      // 滚动累加值
      showCount: 15,
      // 查询字段
      searchValue: '',
      // 控制是否查询到数据
      showNoData: false,
      // 模糊匹配loading
      fuzzyLoading: false,
    }
  },
  // 过滤器显示数据
  filters:{
    valFindName(val){
      let model = that.select.find(v=> v.value == val)
      if(model){ return model.label || model.text }
      return val
    },
  },
  // 动态计算显示数据
  computed:{
    list(){
      return this.allList.slice(this.start, this.end)
    }
  },
  methods:{
    search(){
      // 当值为空的时候，返回最初状态
      if(!this.searchValue){
        this.showNoData = false
        this.$nextTick(()=>{ 
          this.allList = this.select
          this.reload()
          this.reloadChangeScroll(0)
        })
      }else{
        if(!this.item.fuzzy){
          // 精准匹配
          let numIndex = this.allList.findIndex(v=> v.label == this.searchValue);
          this.showNoData = false;
          this.$nextTick(()=>{
            this.reload()
            numIndex > -1 ? this.reloadChangeScroll(numIndex) : this.showNoData = true
          })
        }else{
          // 模糊匹配
          this.fuzzyLoading = true
          this.item.fuzzyFunc && this.item.fuzzyFunc(this.searchValue, this.fuzzyArrAdd)
        } 
      }
      
    },
    // 异步回调
    fuzzyArrAdd(val){
      if(!this.show) return
      this.fuzzyLoading = false;
      if(Array.isArray(val) && val.length != 0){ 
        this.allList = Object.freeze(val);
        this.reload();
        this.reloadChangeScroll(0);
      }else{ 
        this.allList = [];
        this.reload();
        this.reloadChangeScroll(0);
      }
    },
    // 判断无数据的情况
    noDataFn(){
      if(Array.isArray(this.value)){ return this.value.length }
      return this.value
    },
    // 清空事件
    clearAble(){
      this.multiple ? this.value = [] : this.value = "";
      this.$emit('update:model', this.value);
      this.$emit('change', this.value)
    },
    // 高亮节点
    activeFunc(value){
      if(this.multiple){
        return this.value.includes(value);
      }else{
        return this.value == value;
      }
    },
    // 关闭事件
    handleClose(){
      this.value.splice(0,1);
    },
    // 点击其他区域的回调事件
    clickOutSide(){
      this.show = false;
      this.searchValue = "";
      this.showNoData = false;
    },
    // 回显及其初始化下拉事件
    scrollShowList(){
      if(this.disabled) return
      // 保证下拉框重新打开时都是完整的数据，而不是中途断请求后查询到的数据
      this.allList = Object.freeze(this.select);
      this.fuzzyLoading = false;
      this.show = !this.show;
      this.$nextTick(()=>{
        this.show && this.reload();
        if(this.value){
          let numIndex = -1;
          if(this.item.multiple){
            numIndex = this.allList.findIndex(v=> v.value == this.value[0]);
          }else{
            numIndex = this.allList.findIndex(v=> v.value == this.value);
          }
          
          if(numIndex > -1){
            this.reloadChangeScroll(numIndex)
          }
        }
      })
      
    },
    reloadChangeScroll(numIndex){
      this.start = numIndex;
      this.end = this.start + this.showCount;
      this.$refs.scrollList ? this.$refs.scrollList.scrollTop = numIndex * this.itemHeight || 0: '';
      this.$refs.showList ? this.$refs.showList.style.top = numIndex * this.itemHeight + 'px': '0px';
    },
    // 虚拟滚动事件
    scrollChange(){
      // 获取滚动高度
      let scrollTop = this.$refs.scrollList ? this.$refs.scrollList.scrollTop: 0;
      // 开始索引
      this.start = Math.floor( scrollTop / this.itemHeight);
      // 结束索引
      this.end = this.start + this.showCount;
      // 绝对定位对相对相对的偏移量
      this.$refs.showList ? this.$refs.showList.style.top = this.start * this.itemHeight + 'px': '0px';
    },
    selectChild(item){
      // 区分多选和单选
      if(this.multiple){
        if(!this.model){ this.value = [] }
        let index = this.value.findIndex(v => v == item.value);
        index > -1 ? this.value.splice(index,1) : this.value.push(item.value);
      }else{
        if(!this.model){ this.value = '' }
        this.value = item.value;
        this.show = false;
      }
      // 将选择值传递给父组件进行值更新
      this.$emit('update:model', this.value);
      this.$emit('change', this.value)

    },
    reload(){
      this.$refs.scrollList ? this.$refs.scrollList.style.height = this.itemHeight * this.showCount + 'px': '';
      this.$refs.scrollBar ? this.$refs.scrollBar.style.height = this.itemHeight * this.allList.length + 'px' : '';
    },
  },
  beforeCreate(){
    that = this;
  }
}
</script>

<style lang="scss" scoped>
/* 效果过程 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity .5s
}
/* 进场的瞬间与离场的效果添加 */
.fade-enter,
.fade-leave-to {
  opacity: 0;
}
@mixin ellipsis{ 
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
::-webkit-scrollbar {
  width: 3px;
  height: 5px;
  cursor: pointer;
}
::-webkit-scrollbar-thumb {
  border-radius: 6px;
  box-shadow: inset 0 0 3px rgba(0, 0, 0, 0.2);
  background: rgba(0, 0, 0, 0.2);
}
::-webkit-scrollbar-track {
  box-shadow: inset 0 0 3px rgba(0, 0, 0, 0.2);
  border-radius: 0;
  background: rgba(0, 0, 0, 0.1);
}
::-webkit-scrollbar {
  width: 5px;
  height: 8px;
}
::-webkit-scrollbar-thumb {
  background-color: #a1a3a9;
  border-radius: 3px;
}
.virtualSelect{
  position: relative;
  width: 220px;
  height: 40px !important;
  .multiple{
    position: absolute;
    top: 50%;
    left: 0px;
    width: 100%;
    transform: translateY(-50%);
    height: 25px !important;
    line-height: 25px;
    .mx-2{
      display: inline-block;
      margin: 0px 5px;
      max-width: 50%;
      @include ellipsis;
    }
    .num{
      @include ellipsis;
      max-width: 20%;
    }
  }
  .placeHolder{
    position: absolute;
    left: 15px;
    top: 38%;
    transform: translateY(-50%);
    z-index: 999;
  }
  .showIcon{
    position: absolute;
    right: 10px;
    top: 50%;
    transform: translateY(-50%);
    z-index: 999;
    color: #C0C4CC;
    font-size: 14px;
    cursor: pointer;
  }
  .searchPop{
    position: absolute;
    z-index: 999;
    top: 50px;
    left: 0;
  }
  .showNoText{
    width: 217px;
    color: #C0C4CC;
    .showTip{
      @include ellipsis;
    }
  }
  .animation{
    transition: all 0.3s;
    z-index: 2003;
  }
  .noData{
    position: absolute;
    top: 86px;
    width: 100%;
    height: auto;
    padding: 15px 0px;
    box-sizing: border-box;
    font-size: 14px;
    border: 1px solid #eee;
    border-radius: 4px;
    cursor: pointer;
    color: #999;
    text-align: center;
  }
}
.scrollList{
  position: absolute;
  overflow-y: auto;
  top: 86px;
  width: 100%;
  max-height: 255px;
  box-sizing: border-box;
  .scrollBar{
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    .line{
      width: 100%;
      max-width: 217px;
      height: 34px;
      line-height: 34px;
      padding: 0px 10px;
      box-sizing: border-box;
      @include ellipsis;
      cursor: pointer;
      font-size: 14px;
      color: #606266;
      .active{
        color: rgb(64, 158, 255);
        font-weight: bold;
      }
    }
  }
}

.ecli{
  word-break: break-all;
  text-overflow: ellipsis;
  overflow: hidden;
  white-space: nowrap;
}
</style>