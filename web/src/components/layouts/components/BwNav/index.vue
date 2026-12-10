<template>
  <!-- 此组件为博微顶部组件 -->
  <div class="vab-nav" v-if="theme.layout != 'Top'">
    <el-row :gutter="15">
      <el-col :lg="18" :md="18" :sm="18" :xl="18" :xs="4">
        <div class="left-panel">
          <!-- 控制切换的图标 -->
          <i :class="[ collapse ? 'el-icon-s-unfold' : 'el-icon-s-fold','iconSize']" @click="changeFold"></i>
          
          <el-tabs
            v-if="theme.layout == 'Column'"
            v-model="extra.activeName"
            tab-position="top"
            @tab-click="handleTabClick"
          >
            <template v-for="(route, index) in handleRoutes">
              <el-tab-pane :key="index + route.name" :name="route.id">
                <span slot="label">
                  <i :class="route.icon" v-if="route.icon"></i>
                  {{route.name}}
                </span>
              </el-tab-pane>
            </template>
          </el-tabs>
          <!-- <vab-breadcrumb v-else class="hidden-xs-only" /> -->
        </div>
      </el-col> 
      <el-col :lg="6" :md="6" :sm="6" :xl="6" :xs="20">
        <div class="right-panel">
          
          <!-- <vab-error-log />
          <vab-search />
          <vab-notice />
          
          <vab-language />
          <vab-theme />
           -->
          <bw-refresh />
          <bw-full-screen />
          <bw-avatar />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script>
  import bwAvatar from "@/components/layouts/components/BwAvatar/index.vue";
  import bwFullScreen from "@/components/layouts/components/BwFullScreen/index.vue";
  import bwRefresh from "@/components/layouts/components/BwRefresh/index.vue"
  import { mapGetters, mapActions } from 'vuex'
  import { findParentName, findFirstRoute } from '@/utils/routes';
  // import { openFirstMenu } from '@/config'

  export default {
    components:{
      bwAvatar,
      bwFullScreen,
      bwRefresh
    },
    name: 'bwNav',
    props: {
      layout: {
        type: String,
        default: '',
      },
    },
    data() {
      return {
        firstMenu: '',
        // 控制切换的变量
      }
    },
    computed: {
      ...mapGetters({
        extra: 'settings/extra',
        menuList: 'user/menuList',
        oldList: 'user/oldList',
        collapse: 'settings/collapse',
        theme: 'settings/theme',
      }),
      handleRoutes() {
        return this.menuList;
      },
    },
    watch: {
      $route: {
        handler(route) {
          if(route.path == '/home'){ 
            // 初始化进入home页面时
            this.extra.activeName = this.menuList[0].id;
            // 自动跳转到当前节点的第一个路由
            this.$router.push(findFirstRoute(this.menuList[0]))
          }else{ 
            // 根据子路由高亮父节点（避免重复匹配，当按住F5刷新时才进行匹配）
            let targetId = this.oldList.find(v=> v.code == route.meta.code);
            this.extra.activeName = findParentName(targetId.id, this.oldList);
          }
        },
        immediate: true,
      },
    },
    methods: {
      ...mapActions({
        foldSideBar: 'settings/foldSideBar',
        openSideBar: 'settings/openSideBar',
      }),
      // 菜单栏宽度变化回调事件
      changeFold(){
        this.collapse ? this.openSideBar() : this.foldSideBar()
      },
      handleTabClick(){
        // 点击后默认选中第一个菜单
        let model = this.menuList.find(v=> v.id == this.extra.activeName);
        model && this.$router.push(findFirstRoute(model))
      },
    },
  }
</script>

<style lang="scss" scoped>
  .vab-nav {
    position: relative;
    height: $base-nav-height;
    padding-right: $base-padding;
    padding-left: $base-padding;
    overflow: hidden;
    user-select: none;
    background: $base-color-white;
    box-shadow: $base-box-shadow;

    .iconSize{
      cursor: pointer;
      font-size: 25px;
    }

    .left-panel {
      display: flex;
      align-items: center;
      justify-items: center;
      height: $base-nav-height;

      ::v-deep {
        .fold-unfold {
          margin-right: $base-margin;
        }

        .el-tabs {
          width: 100%;
          margin-left: $base-margin;

          .el-tabs__header {
            margin: 0;

            > .el-tabs__nav-wrap {
              display: flex;
              align-items: center;

              .el-icon-arrow-left,
              .el-icon-arrow-right {
                font-weight: 600;
                color: $base-color-grey;
              }
            }
          }

          .el-tabs__item {
            text-align: center;

            > div {
              display: flex;
              align-items: center;

              i {
                margin-right: 3px;
              }
            }
          }
        }

        .el-tabs__nav-wrap::after {
          display: none;
        }
      }
    }

    .right-panel {
      display: flex;
      align-content: center;
      align-items: center;
      justify-content: flex-end;
      height: $base-nav-height;

      ::v-deep {
        [class*='ri-'] {
          margin-left: $base-margin;
          color: $base-color-grey;
          cursor: pointer;
        }

        button {
          [class*='ri-'] {
            margin-left: 0;
            color: $base-color-white;
            cursor: pointer;
          }
        }
      }
    }
  }
</style>
