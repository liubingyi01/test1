<template>
  <!-- 弹窗组件 -->
  <div v-dragDialog:[key]="fullscreen" v-if="show">
    
    <el-dialog
      class="bwDialog"
      :data-g-uid="key"
      :visible.sync="show"
      :title="title"
      :width="width > 100 ? width + 'px' : width + '%'"
      :fullscreen="fullscreen"
      :destroy-on-close="true"
      :before-close="handleClose"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :append-to-body="true"
    >
      <!-- 弹窗头部区域 -->
      <template #title>
        <div class="d-flex ai-center jc-between mr-4">
          <span class="popTitle">{{title}}</span>
          <el-button
            class="fullscreen"
            type="text"
            v-if="fullType"
            @click="fullscreen = !fullscreen"
            icon="el-icon-full-screen"
          ></el-button>
        </div>
      </template>

      <!-- 自定义按钮 -->
      <div class="d-flex ai-center jc-end mb-2" v-if="showBtn">
        <el-button size="small" @click="Cancel">取消</el-button>
        <el-button type="primary" size="small" @click="Confirm">确认</el-button>
      </div>

      <!-- 弹窗内容显示区域 -->
      <slot name="default"></slot>

      <!-- 弹窗内容显示区域为了兼容以往项目 -->
      <slot name="customize"></slot>

    </el-dialog>
  </div>
</template>

<script>
export default {
  props: {
    show: {
      type: Boolean,
      default: false
    },
    // 弹窗标题
    title: {
      type: String,
      default: "提示弹窗"
    },
    // 弹窗宽度
    width: {
      type: Number,
      default: 50
    },
    // 协同绑定的对象
    model: {
      type: Object,
      default() {
        return {};
      }
    },
    // 是否显示默认自带的按钮
    showBtn: {
      type: Boolean,
      default: false
    },
    // 是否开启全屏
    fullType: {
      type: Boolean,
      default: true
    },
    // 关闭前回调
    beforeClose:{
      type: Function
    }
  },
  data() {
    return {
      // 控制弹窗叠加时的唯一标识符
      key: 0,
      // 控制放大弹窗的变量
      fullscreen: false
    };
  },
  watch: {
    // 此处监听弹窗变化 赋予新的arg值同时还原放大的变量，防止记住上一次的位置
    show: {
      handler(n) {
        n ? (this.key = new Date().getTime()) : (this.fullscreen = false);
        if(!n){ this.initData() }
      }
    }
  },
  methods: {
    // 初始化清空绑定数据
    initData(){
      const arr = Object.keys(this.model);
      arr.forEach(v => {
        Array.isArray(this.model[v])
          ? (this.model[v] = [])
          : (this.model[v] = "");
      });
      this.$emit("update:model", this.model);
    },
    // 弹窗关闭图标的回调事件
    handleClose() {
      // 关闭前的回调拦截
      if(this.beforeClose){
        if(!this.beforeClose()){ 
          this.$emit("update:show", true);
          return false 
        }
      }
      this.initData();
      this.$emit("update:show", false);
    },
    // 弹窗取消按钮的回调事件
    Cancel() {
      this.$emit("update:show", false);
      this.$emit("cancel");
    },
    // 弹窗确认按钮的回调事件
    Confirm() {
      this.$emit("confirm");
    }
  }
};
</script>

<style lang="scss" scoped>
.fullscreen {
  transform: translateY(-1px);
  color: rgba(0, 0, 0, 0.65);
  &:hover{
    color: #46a6ff;
  }
}
.d-flex {
  display: flex;
}
.ai-center {
  align-items: center;
}
.jc-end {
  justify-content: flex-end;
}
.jc-between {
  justify-content: space-between;
}
.mr-4 {
  margin-right: 20px;
}
.cursor {
  cursor: pointer;
  font-size: 14px;
}
.mb-2 {
  margin-bottom: 8px;
}
.popTitle {
  font-size: 14px;
}
</style>