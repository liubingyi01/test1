<template>
  <!-- 当前组件为包装后的router-view标签 -->
  <transition mode="out-in" name="fade-transform">
    <div>
      <keep-alive :max="keepAliveMaxNum">
        <router-view :key="$route.path" v-if="isRefresh && $route.meta.keepAlive" />
      </keep-alive>
      <router-view :key="$route.path" v-if="isRefresh && !$route.meta.keepAlive" />
    </div>
  </transition>
</template>

<script>
import { keepAliveMaxNum } from "@/config/index"
export default {
  name: 'BwMain',
  data(){
    return {
      // 路由最大缓存数
      keepAliveMaxNum,
      // 需要被缓存的路由
      keepAliveNameList: [],
      // 控制自刷新的变量
      isRefresh: true
    }
  },
  methods:{
    // 刷新方法
    reload(){
      this.isRefresh = false;
      this.$nextTick(()=>{
        this.isRefresh = true;
      })
    }
  },
  created(){
    this.$baseEventBus.$on("refresh", () => {
      this.reload();
    });
  }
}
</script>

<style lang="scss" scoped>
/**
 * @description vue过渡动画
 */

.fade-transform-leave-active,
.fade-transform-enter-active {
  transition: $base-transition;
}

.fade-transform-enter {
  opacity: 0;
}

.fade-transform-leave-to {
  opacity: 0;
}
</style>