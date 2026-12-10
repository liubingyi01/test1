<template>
  <div :class="[ isQiankun ? 'isQiankunMain' : 'main']">
    <!-- 该文件为主要layout布局模块，主题也是在这里切换的 -->
    <component
      v-if="!isQiankun"
      :is="'layout-' + theme.layout"
      :collapse="collapse"
    />

    <bwMain v-if="isQiankun"></bwMain>

    <!-- 引入主题选择器 -->
    <VabThemeSetting />
    <!-- 引入主题选择模板页 -->
    <VabThemeDrawer />
  </div>
</template>

<script>
// 引入布局文件
import layoutColumn from "./layoutColumn/index.vue";
import layoutLeft from "./layoutLeft/index.vue";
import layoutTop from "./layoutTop/index.vue";

import bwMain from "@/components/layouts/components/BwMain/index.vue";
import { showQiankunLayout } from "@/config"

// 引入主题选择器
import VabThemeSetting from "./setting/VabThemeSetting.vue"
import VabThemeDrawer from "./setting/VabThemeDrawer.vue"

// 引入vuex进行布局控制
import { mapActions, mapGetters } from 'vuex'
export default {
  name: 'Layouts',
  components:{
    layoutColumn,
    layoutLeft,
    layoutTop,
    VabThemeSetting,
    VabThemeDrawer,
    bwMain
  },
  computed: {
    ...mapGetters({
      theme: 'settings/theme',
      collapse: 'settings/collapse',
    }),
    isQiankun(){
      return window.__POWERED_BY_QIANKUN__ && showQiankunLayout
    }
  },
  data(){
    return{

    }
  },
  methods:{
    ...mapActions({
      updateTheme: 'settings/updateTheme',
    }),
    themeUpdate(val){
      this.theme.layout = val;
    }
  },
  beforeMount(){
    this.updateTheme();
  }
}
</script>

<style lang="scss" scoped>
.main{
  width: 100vw;
  height: 100vh;
}

.isQiankunMain{
  width: 100%;
  height: 100%;
}
</style>