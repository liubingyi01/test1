<template>
  <!-- 纵向布局 -->
  <div
    class="vab-layout-vertical"
    :class="{
      fixed: fixedHeader,
      'no-tabs-bar': !showTabs,
    }"
  >
    <bwSideBar />
    <div
      class="vab-main"
      :class="{
        'is-collapse-main': collapse,
      }"
    >
      <div
        class="vab-layout-header"
        :style="collapseStyle()"
      >
        <!-- 顶部导航栏组件 -->
        <bw-nav />
        <bw-tabs v-show="showTabs" />
        <bwBread style="margin-left: 20px" />
        <div :class="['vab-main', 'main-padding', mainHeightComputed()]">
          <!-- 存放router-view标签的区域 -->
          <bwMain style="height: 100%;position: relative;"></bwMain>
        </div>
      </div>

      
    </div>
  </div>
</template>

<script>
  import bwSideBar from "@/components/layouts/components/BwSideBar/index";
  import bwNav from "@/components/layouts/components/BwNav/index.vue";
  import bwMain from "@/components/layouts/components/BwMain/index.vue";
  import bwTabs from "@/components/layouts/components/BwTabs/index.vue";
  import bwBread from "@/components/layouts/components/BwBread/index.vue";
  import { mapGetters } from 'vuex'
  export default {
    name: 'BwLayoutVertical',
    components:{
      bwSideBar,
      bwNav,
      bwMain,
      bwTabs,
      bwBread
    },
    props: {
      collapse: {
        type: Boolean,
        default() {
          return false
        },
      },
      fixedHeader: {
        type: Boolean,
        default() {
          return true
        },
      },
      showTabs: {
        type: Boolean,
        default() {
          return true
        },
      },
      device: {
        type: String,
        default() {
          return 'desktop'
        },
      },
    },
    computed: {
      ...mapGetters({
        theme: 'settings/theme',
      })
    },
    methods: {
      // 计算宽度变化值
      collapseStyle(){
        if(this.collapse){
          return{
            left: '4rem',
            width: 'calc(100% - 4rem)'
          }
        }else{
          return{
            left: '16.625rem',
            width: 'calc(100% - 16.625rem)'
          }
          
        }
      },
      mainHeightComputed(){
        if(this.theme.bread && this.theme.showTabs){
          return 'allHeight'
        }
        if(this.theme.bread){
          return 'breadHeight'
        }
        if(this.theme.showTabs){
          return 'tabsHeight'
        }
        return 'noHeight'
      }
    },
  }
</script>

<style lang="scss" scoped>
  .vab-layout-vertical {
    .vab-layout-header{
      position: absolute;
      top: 0px;
      transition: all 0.25s;
    }
    ::v-deep {
      .vab-main {
        box-sizing: border-box;
        padding: 10px 20px;
        overflow-y: auto;
      }
      .noHeight{
        height: calc(100vh - 60px);
      }
      .allHeight{
        height: calc(100vh - 145px);
      }
      .breadHeight{
        height: calc(100vh - 105px);
      }
      .tabsHeight{
        height: calc(100vh - 115px);
      }
    }
  }
</style>