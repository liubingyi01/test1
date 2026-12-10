<template>
  <el-drawer
    append-to-body
    custom-class="vab-drawer"
    direction="rtl"
    size="21.25rem"
    :title="'主题配置'"
    :visible.sync="drawerVisible"
  >
    <el-scrollbar>
      <el-form ref="form" label-position="left" :model="theme">
        <el-form-item>
          <template slot="label">
            {{ '布局' }}
            <el-tooltip :content="'布局配置仅在电脑视窗下生效，手机视窗时将默认锁定为纵向布局'" effect="dark" placement="top">
              <i class="el-icon-location"></i>
            </el-tooltip>
          </template>
          <el-select v-model="theme.layout">
            <el-option key="Column" :label="'综合布局'" value="Column" />
            <el-option key="Left" :label="'左右布局'" value="Left" />
            <el-option key="Top" :label="'上下布局'" value="Top" />
          </el-select>
        </el-form-item>
        <el-form-item :label="('主题')">
          <el-select v-model="theme.themeName" @change="updateTheme">
            <el-option key="blue-black" :label="'蓝黑'" value="blue-black" />
            <el-option key="blue-white" :label="'蓝白'" value="blue-white" />
            <el-option key="green-black" :label="'绿黑'" value="green-black" />
            <el-option key="green-white" :label="'绿白'" value="green-white" />
            <el-option key="gw-greenWhite" :label="'国网绿'" value="gw-greenWhite" />
            <el-option key="ocean" :label="'渐变'" value="ocean" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <template slot="label">
            {{ '标签风格' }}
            <el-tooltip :content="'标签开启时生效'" effect="dark" placement="top">
              <i class="el-icon-location"></i>
            </el-tooltip>
          </template>
          <el-select v-model="theme.tabsBarStyle" :disabled="!theme.showTabs">
            <el-option key="card" :label="'卡片'" value="card" />
            <el-option key="smart" :label="'灵动'" value="smart" />
            <el-option key="smooth" :label="'圆滑'" value="smooth" />
          </el-select>
        </el-form-item>
        <!-- <el-form-item class="vab-item-custom">
          <template slot="label">
            {{ ('菜单背景') }}
            <el-tooltip
              :content="'支持纵向布局、分栏布局、综合布局、常规布局，不支持横向布局、浮动布局'"
              effect="dark"
              placement="top"
            >
              <i class="el-icon-location"></i>
            </el-tooltip>
          </template>
          <el-radio-group
            v-model="theme.background"
            :disabled="
              theme.layout === 'float' || theme.layout === 'horizontal'
            "
            @change="updateTheme"
          >
            <el-radio-button class="none" label="none" />
            <el-radio-button class="vab-background" label="vab-background" />
          </el-radio-group>
        </el-form-item> -->
        <el-form-item :label="'全屏'">
          <el-switch v-model="theme.showFullScreen" />
        </el-form-item>
        <el-form-item :label="'刷新'">
          <el-switch v-model="theme.showRefresh" />
        </el-form-item>
        <el-form-item :label="('标签')">
          <el-switch v-model="theme.showTabs" />
        </el-form-item>
        <el-form-item :label="'面包屑'">
          <el-switch v-model="theme.bread" />
        </el-form-item>
        <!-- <el-form-item>
          <template slot="label">
            {{ '标签图标' }}
            <el-tooltip :content="'标签开启时生效'" effect="dark" placement="top">
              <i class="el-icon-location"></i>
            </el-tooltip>
          </template>
          <el-switch v-model="theme.showTabsIcon" :disabled="!theme.showTabs" />
        </el-form-item> -->
        
        <!-- <el-form-item>
          <template slot="label">
            {{ '分栏风格' }}
            <el-tooltip :content="'分栏布局时生效'" effect="dark" placement="top">
              <i class="el-icon-location"></i>
            </el-tooltip>
          </template>
          <el-select v-model="theme.columnStyle" :disabled="theme.layout !== 'column'">
            <el-option key="vertical" :label="'纵向'" value="vertical" />
            <el-option key="horizontal" :label="'横向'" value="horizontal" />
            <el-option key="card" :label="'卡片'" value="card" />
            <el-option key="arrow" :label="'箭头'" value="arrow" />
          </el-select>
        </el-form-item> -->
        <!-- <el-form-item :label="'头部固定'">
          <el-switch v-model="theme.fixedHeader" :disabled="theme.layout === 'common'" />
        </el-form-item> -->
        <!-- <el-form-item :label="'国际化'">
          <el-switch v-model="theme.showLanguage" />
        </el-form-item> -->
        <!-- <el-form-item :label="'进度条'">
          <el-switch v-model="theme.showProgressBar" />
        </el-form-item> -->
        
        <!-- <el-form-item :label="'搜索'">
          <el-switch v-model="theme.showSearch" />
        </el-form-item> -->
        <!-- <el-form-item :label="'通知'">
          <el-switch v-model="theme.showNotice" />
        </el-form-item> -->
      </el-form>
    </el-scrollbar>
    <div class="el-drawer__footer">
      <el-button size="small" type="primary" @click="handleSaveTheme">{{ '保存' }}</el-button>
      <el-button size="small" @click="setDefaultTheme">{{ '恢复默认' }}</el-button>
    </div>
  </el-drawer>
</template>

<script>
import { mapActions, mapGetters } from "vuex";

export default {
  name: "bwThemeDrawer",
  data() {
    return {
      drawerVisible: false
    };
  },
  computed: {
    ...mapGetters({
      theme: "settings/theme"
    })
  },
  created() {
    this.$baseEventBus.$on("theme", () => {
      this.handleOpenTheme();
    });
    this.$baseEventBus.$on("random-theme", () => {
      // this.randomTheme()
    });
  },
  methods: {
    ...mapActions({
      saveTheme: "settings/saveTheme",
      resetTheme: "settings/resetTheme",
      updateTheme: "settings/updateTheme"
    }),
    handleOpenTheme() {
      this.drawerVisible = true;
    },
    async setDefaultTheme() {
      await this.resetTheme();
      this.drawerVisible = false;
    },
    async handleSaveTheme() {
      await this.saveTheme();
      this.drawerVisible = false;
    },
    async randomTheme() {}
  }
};
</script>

<style lang="scss">
.vab-drawer {
  .el-drawer__body {
    .el-scrollbar__wrap {
      height: calc(100vh - 100px);
      padding: 10px;

      .el-divider--horizontal {
        margin: 5 * 2 0 5 * 2 0;
      }

      .el-form-item {
        display: flex;
        align-items: center;

        .el-form-item__label {
          flex: 1 1;
        }

        .el-form-item__content {
          flex: 0 0 auto;
        }

        &.vab-item-custom {
          display: block !important;
        }

        .el-radio-button {
          display: block;
          float: left;
          width: 80px;
          height: 80px;
          margin: 10px;
          cursor: pointer;
          border-radius: 5px;

          &.is-disabled {
            cursor: not-allowed;
            opacity: 0.6;
          }

          &.is-active {
            box-shadow: 0 0 2px 2px #1890ff;
          }

          .el-radio-button__orig-radio,
          .el-radio-button__inner {
            display: none;
          }

          &.none {
            font-family: "remixicon", sans-serif !important;
            font-size: 13px;
            font-weight: 580;
            line-height: 80px;
            text-align: center;
            background: #f7f7f7 none;
            background-size: cover;

            &:before {
              content: "\eace";
            }
          }

          &.vab-background {
            // background: url(~@/assets/theme_images/background-1.png);
            background-size: cover;
          }
        }
      }

      .el-form-item--small.el-form-item {
        .el-input__inner {
          width: 115px;
        }
      }
    }

    .el-drawer__footer {
      position: absolute;
      right: 0;
      bottom: 0;
      left: 0;
      z-index: 200 + 1;
      padding: 5px;
      background: white;
      border-top: 1px solid #ccc;
    }
  }
}
</style>
