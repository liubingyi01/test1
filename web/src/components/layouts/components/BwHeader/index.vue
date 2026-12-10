<template>
  <div class="vab-header">
    <div class="vab-main" style="overflow-y: inherit !important;">
      <el-row :gutter="0">
        <el-col :span="4">
          <!-- 系统展示logo -->
          <div :class="[logo,'designFontFamily']">
            <img :src="computedLogoImgUrl" alt="">
          </div>
        </el-col>
        <el-col :span="20">
          <div class="right-panel">
            <el-menu
              v-if="'horizontal' === layout"
              :active-text-color="variables['menu-color-active']"
              :background-color="variables['menu-background']"
              :default-active="activeMenu"
              menu-trigger="hover"
              mode="horizontal"
              :text-color="variables['menu-color']"
              class="menuContent"
            >
              <template v-for="(route, index) in handleRoutes">
                <bwMenu
                  :key="index + route.name"
                  :item="route"
                  :layout="layout"
                ></bwMenu>
              </template>
            </el-menu>
            <!-- <vab-error-log />
            <vab-search />
            <vab-notice />
            <vab-full-screen />
            <vab-language />
            <vab-theme />
            <vab-refresh />
            <vab-avatar /> -->
            <div class="right-content">
              <bw-refresh />
              <bw-full-screen />
              <bw-avatar />
            </div>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script>
  import bwMenu from '@/components/layouts/components/BwMenu/index.vue'
  import bwAvatar from "@/components/layouts/components/BwAvatar/index.vue";
  import bwFullScreen from "@/components/layouts/components/BwFullScreen/index.vue";
  import bwRefresh from "@/components/layouts/components/BwRefresh/index.vue";

  import variables from '@/assets/systemcss/config.scss'
  import { mapGetters } from 'vuex'
  import { findActiveMenu } from "@/utils/routes"
  // import { handleActivePath, handleMatched } from '@/utils/routes'
  // 为了防止图片渲染出现闪烁，优先将图片加载出来
  const bwLogoGreen = require("@/assets/systemImg/bwLogoGreen.png");
  const bwLogoBlue = require("@/assets/systemImg/bwLogoBlue.png");
  const bwLogo = require("@/assets/systemImg/bwLogo.png");

  export default {
    components:{
      bwAvatar,
      bwFullScreen,
      bwRefresh,
      bwMenu,
    },
    name: 'BwHeader',
    props: {
      layout: {
        type: String,
        default: 'horizontal',
      },
    },
    data() {
      return {
        activeMenu: '',
        menuTrigger: 'hover',
      }
    },
    computed: {
      ...mapGetters({
        routes: 'user/menuList',
        theme: 'settings/theme',
      }),
      // 动态返回logo图片地址
      computedLogoImgUrl(){
        if(this.theme.themeName == 'green-white'){ return bwLogoGreen };
        if(this.theme.themeName == 'blue-white'){ return bwLogoBlue };
        return bwLogo
      },
      logo(){
        if(this.theme.themeName == 'green-white'){ return 'logoGreen' };
        if(this.theme.themeName == 'blue-white'){ return 'logoBlue' };
        return 'logo'
      },
      variables() {
        return variables
      },
      handleRoutes() {
        return this.routes;
        // return this.routes.flatMap((route) => {
        //   return route.meta && route.meta.levelHidden === true && route.children
        //     ? route.children
        //     : route
        // })
      },
    },
    watch: {
      $route: {
        handler(route) {
          this.$nextTick(()=>{
            this.activeMenu = findActiveMenu(route)
            // if(route.meta.activeMenu){
            //   this.activeMenu = route.meta.activeMenu
            // }else{
            //   this.activeMenu = route.fullPath
            // }
          })
        },
        immediate: true,
      },
      // activeName: {
      //   handler(val) {
      //     console.log(val)
      //     // const matched = handleMatched(this.routes, val)
      //     // this.activeMenu = matched[matched.length - 1].path
      //   },
      // },
    },
  }
</script>

<style lang="scss" scoped>
  .vab-theme-blue-black .vab-header .vab-main{
    background: none !important;
  }
  .vab-theme-green-black .vab-header .vab-main{
    background: none !important;
  }
  @mixin logoCss {
    height: $base-logo-height;
  }
  .vab-header {
    display: flex;
    align-items: center;
    justify-items: flex-end;
    height: $base-top-bar-height;
    background: $base-menu-background;

    .designFontFamily {
      display: flex;
      align-items: center;
      justify-content: center;
      img {
        width: 202px;
        height: 38px
      }
    }

    .logo{
      @include logoCss;
      width: $base-left-menu-width;
    }

    .logoGreen{
      @include logoCss;
      width: $base-left-menu-width;
    }
    .logoBlue{
      @include logoCss;
      width: $base-left-menu-width;
    }

    .vab-main {
      padding: 0;
      // padding: 0 $base-padding 0 $base-padding;
      height: $base-logo-height;

      .right-panel {
        display: flex;
        align-items: center;
        justify-content: space-between;
        height: $base-top-bar-height;

        .menuContent {
          flex: 1;
        }

        .right-content{
          display: flex;
          align-items: center;
          justify-content: flex-end;
        }

        ::v-deep {
          > .el-menu--horizontal.el-menu
            > .el-submenu
            > .el-submenu__title
            > .el-submenu__icon-arrow {
            float: right;
            // margin-top: calc((#{$base-top-bar-height} -11)/2) !important;
          }

          > .el-menu--horizontal.el-menu > .el-menu-item {
            .el-tag {
              margin-top: calc(#{$base-top-bar-height}/2 - 7.5) !important;
              margin-left: 5px;
            }
 
            .vab-dot {
              float: right;
              margin-top: calc((#{$base-top-bar-height} -6)/2);
            }

            @media only screen and (max-width: 1199px) {
              .el-tag {
                display: none;
              }
            }
          }

          .el-menu {
            &.el-menu--horizontal {
              // display: flex;
              // align-items: center;
              // justify-content: flex-end;
              height: $base-top-bar-height;
              border-bottom: 0 solid transparent !important;

              .el-menu-item,
              .el-submenu__title {
                height: calc((#{$base-top-bar-height}/1.3));
                padding: 0 $base-padding;
                line-height: calc((#{$base-top-bar-height}/1.3));
              }

              > .el-menu-item,
              > .el-submenu {
                height: $base-top-bar-height;
                line-height: $base-top-bar-height;

                .el-submenu__icon-arrow {
                  float: right;
                  margin-top: 26px;
                  // margin-top: calc((#{$base-menu-item-height} -16)/2);
                }

                > .el-submenu__title {
                  // display: flex;
                  // align-items: flex-start;
                  height: $base-top-bar-height;
                  line-height: $base-top-bar-height;
                }
              }
            }

            [class*='ri-'] {
              margin-left: 0;
              color: rgba($base-color-white, 0.9);
              cursor: pointer;
            }

            .el-submenu,
            .el-menu-item {
              i {
                color: inherit;
              }

              &.is-active {
                border-bottom: 0 solid transparent;

                .el-submenu__title {
                  border-bottom: 0 solid transparent;
                }
              }
            }

            .el-menu-item {
              &.is-active {
                background: $base-color-blue !important;
              }
            }
          }

          .user-name {
            color: rgba($base-color-white, 0.9);
          }

          .user-name + i {
            color: rgba($base-color-white, 0.9);
          }

          [class*='ri-'] {
            margin-left: $base-margin;
            color: rgba($base-color-white, 0.9);
            cursor: pointer;
          }

          button {
            svg {
              margin-right: 0;
              color: rgba($base-color-white, 0.9);
              cursor: pointer;
              fill: rgba($base-color-white, 0.9);
            }
          }
        }
      }
    }
  }
</style>
