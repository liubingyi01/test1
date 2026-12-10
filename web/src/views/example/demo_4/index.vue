<template>
  <!-- 虚拟滚动组件 -->
  <div>
    <el-button @click="reloadChangeScroll(0)" size="small" type="primary">回到顶部</el-button>
    <el-button @click="reloadChangeScroll(500)" size="small" type="primary">滚动到第500条</el-button>
    <bw-virtual :itemHeight="100" :showCount="5" :data="data" @scrollBottom="scrollBottom" style="width: 60%" ref="virtual">
      <template #custom="val">
        <div class="d-flex ai-center jc-between mb-2 box">
          <div>
            <div>序号: {{val.data.first}}</div>
            <div>性能: {{val.data.first1}}</div>
            <div>测试: {{val.data.first2}}</div>
            <div>方法: {{val.data.first3}}</div>
            <div>更多: {{val.data.first4}}</div>
          </div>
          <img src="https://shadow.elemecdn.com/app/element/hamburger.9cf7b091-55e9-11e9-a976-7f4d0b07eef6.png" class="image">
        </div>
      </template>
    </bw-virtual>
  </div>
</template>

<script>
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      data: [],
    }
  },
  methods:{
    scrollBottom(){
      this.$message.success('已滚动到底部');
    },
    reloadChangeScroll(num){
      this.$refs.virtual.reloadChangeScroll(num)
    }
  },
  created(){
    this.data = Array.from({ length: 5000 }, (_, idx) => ({
        first: `${idx + 1}`,
        first1: "性能" + 1,
        first2: "测试" + 1,
        first3: "方法" + 1,
        first4: "性能" + 1,
        first5: "测试" + 1,
        first6: "方法" + 1,
        first7: "性能" + 1,
        first8: "测试" + 1,
        first9: "方法" + 1,
        first10: "性能" + 1,
        first11: "测试" + 1,
        id: String(idx + 1)
      }));
  }
}
</script>

<style lang="scss" scoped>
.box{
  box-shadow: 0 8px 8px rgba(10,16,20,.24),0 0 8px rgba(10,16,20,.12);
  padding: 0px 10px;
  box-sizing: border-box;
}
div{
  font-size: 12px;
}
img{
  width: 85px;
  height: 85px;
  border-radius: 3px;
}
</style>