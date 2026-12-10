<template>
  <!-- 横向布局 -->
  <div
    class="vab-layout-horizontal"
    :class="{
      fixed: fixedHeader,
      'no-tabs-bar': !showTabs,
    }"
  >
    <div class="vab-layout-header" :class="{'fixed-header': fixedHeader,}">
      <bw-header></bw-header>
      <div v-show="showTabs" :class="{ 'vab-tabs-horizontal': showTabs, }">
        <div class="vab-main">
          <bw-nav/>
          <bw-tabs />
          <bw-bread />
        </div>
      </div>
    </div>
    <div :class="['vab-main', 'main-padding', mainHeightComputed()]">
      <bwMain class="bw-main-design"></bwMain>
    </div>
  </div>
</template>

<script>
  import bwHeader from "@/components/layouts/components/BwHeader/index.vue";
  import bwMain from "@/components/layouts/components/BwMain/index.vue";
  import bwTabs from "@/components/layouts/components/BwTabs/index.vue";
  import bwBread from "@/components/layouts/components/BwBread/index.vue";
  import bwNav from "@/components/layouts/components/BwNav/index.vue";
  import { mapGetters } from 'vuex'
  export default {
    components:{
      bwMain,
      bwTabs,
      bwHeader,
      bwBread,
      bwNav
    },
    computed: {
      ...mapGetters({
        theme: 'settings/theme',
      })
    },
    name: 'BwLayoutHorizontal',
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
    methods:{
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
    }
  }
</script>

<style lang="scss" scoped>
  .bw-main-design{
    height: 100%;
    padding: 10px 0px;
    position: relative !important;
    overflow-y: auto;
    overflow-x: hidden;
    box-sizing: border-box;
  }
  .vab-layout-horizontal {
    ::v-deep {
      .vab-tabs{
        padding: 0px 0px !important;
      }
      .vab-main {
        width: 93% !important;
        margin: 0px auto;
        box-sizing: border-box;
        
      }
      .noHeight{
        height: calc(100vh - 70px);
        margin-top: 8px;
      }
      .allHeight{
        height: calc(100vh - 153px);
        margin-top: 8px;
      }
      .breadHeight{
        height: calc(100vh - 115px);
        margin-top: 8px;
      }
      .tabsHeight{
        height: calc(100vh - 130px);
        margin-top: 8px;
      }
    }

    .vab-tabs-horizontal {
      background: $base-color-white;
      // box-shadow: $base-box-shadow;
    }

    .vab-nav {
      .fold-unfold {
        display: none;
      }
    }
  }
</style>
