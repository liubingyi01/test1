<template>
  <!--上左右布局（综合） -->
  <div
    class="vab-layout-comprehensive"
    :class="{
      fixed: fixedHeader,
      'no-tabs-bar': !showTabs,
    }"
  >
    <bw-side-bar layout="comprehensive"></bw-side-bar>
    <div
      class="vab-main"
      :class="{
        'is-collapse-main': collapse,
      }"
    >
      <div
        class="vab-layout-header"
        :class="{
          'fixed-header': fixedHeader,
        }"
        :style="collapseStyle()"
      >
        <bw-nav layout="comprehensive" />
        <bw-tabs v-show="showTabs" />
        <bwBread style="margin-left: 20px" />
      </div>
      <bw-main :class="['bwMain', mainHeightComputed() ]" :style="collapseStyle()"></bw-main>
    </div>
  </div>
</template>

<script>
  import { mapGetters } from 'vuex'
  import bwSideBar from '@/components/layouts/components/BwSideBar/index.vue';
  import bwNav from "@/components/layouts/components/BwNav/index.vue";
  import bwMain from "@/components/layouts/components/BwMain/index.vue";
  import bwTabs from "@/components/layouts/components/BwTabs/index.vue";
  import bwBread from "@/components/layouts/components/BwBread/index.vue";
  export default {
    components:{
      bwSideBar,
      bwNav,
      bwMain,
      bwTabs,
      bwBread
    },
    name: 'BwLayoutColumn',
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
          return{ left: '4rem', width: 'calc(100% - 4rem)'}
        }else{
          return{ left: '16.625rem', width: 'calc(100% - 16.625rem)'}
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
        return 'mainHeight'
      }
    },
  }
</script>

<style lang="scss" scoped>
  @mixin tabs {
    position: absolute;
    bottom: 0px;
    padding: 8px 10px 0px 10px;
    box-sizing: border-box;
    transition: all 0.25s;
  }
  .vab-layout-comprehensive {
    .fixed-header {
      position: absolute;
      top: 0px;
      transition: all 0.25s;
    }
  }
  ::v-deep {
    .allHeight{
      height: calc(100vh - 150px);
    }
    .breadHeight{
      height: calc(100vh - 105px);
    }
    .tabsHeight{
      height: calc(100vh - 115px);
    }
    .mainHeight{
      height: calc(100vh - 70px);
    }
  }
  .bwMain{
    @include tabs;
    overflow-y: auto;
  }
</style>
