<template>
  <!-- 虚拟列表组件 -->
  <div class="publicVirtual" ref="publicVirtual" @scroll="scroll">
    <!-- 生成虚拟滚动高度 -->
    <div ref="virtual"></div>
    <div class="virtual" ref="showList">
      <div class="line" v-for="(item,i) in virtualList" :key="'item' + i">
        <slot name="custom" :data="item"></slot>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  props:{
    showCount: { // 当前列表显示个数，同时用来显示高度
      type: Number,
      default: 10
    },
    itemHeight: { // 由于虚拟高度需要动态计算，所以需要设置子类的高度
      type: Number,
      default: 50
    },
    data: { // 显示数据
      type: Array,
      default(){ return [] }
    },
  },
  watch:{
    data: {
      handler(n){
        // 针对当前数据进行属性冻结
        this.$nextTick(()=>{
          Array.isArray(n) && (this.list = Object.freeze(n))
          this.reload()
        })
      },
      immediate: true
    }
  },
  computed:{
    virtualList(){
      return this.list.slice(this.start, this.end)
    }
  },
  data(){
    return {
      list: [],
      start: 0,
      end: 10,
    }
  },
  methods:{
    // 滚动到特定区域
    reloadChangeScroll(numIndex){
      
      if(numIndex == '-1'){ return }
      
      this.start = (numIndex - 1);
      this.end = this.start + this.showCount;
      this.$refs.publicVirtual ? this.$refs.publicVirtual.scrollTop = (numIndex - 1) * this.itemHeight || 0: '';
      this.$refs.showList ? this.$refs.showList.style.top = (numIndex - 1) * this.itemHeight + 'px': '0px';
    },
    // 滚动事件
    scroll(){
      // 获取滚动高度
      let scrollTop = this.$refs.publicVirtual ? this.$refs.publicVirtual.scrollTop: 0;
      // 开始索引
      this.start = Math.floor( scrollTop / this.itemHeight);
      // 结束索引
      this.end = this.start + this.showCount;
      // 绝对定位对相对相对的偏移量
      this.$refs.showList ? this.$refs.showList.style.top = this.start * this.itemHeight + 'px': '0px';
      if(scrollTop + this.$refs.publicVirtual.clientHeight == this.$refs.publicVirtual.scrollHeight){
        this.$emit('scrollBottom')
      }
    },
    // 动态渲染高度
    reload(){
      // 设置虚拟滚动条的高度
      this.$refs.virtual.style.height = this.list.length * this.itemHeight + 'px';
      // 设置可视化的区域
      this.$refs.publicVirtual.style.height = this.showCount * this.itemHeight + 'px';
    },
  },
  destroyed(){
    this.list = null;
  }
}
</script>

<style lang="scss" scoped>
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
.publicVirtual{
  position: relative;
  width: 100%;
  overflow-y: auto;
  box-sizing: border-box;
  .virtual{
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    .line{
      width: 100%;
    }
  }
}
</style>