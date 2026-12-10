<template>
  <div class="loginWindow">
    <!-- 左侧的色块 -->
    <div class="zIndexLeft"></div>
    <!-- 中间的色块 -->
    <div class="zIndexCnter">
      <div class="bottom">
        <div class="lamp"></div>
        <div class="lamp"></div>
        <div class="lamp"></div>
        <div class="lamp"></div>
        <div class="lamp"></div>
        <div class="lamp"></div>
      </div>
      <div class="logo"></div>
      <printer></printer>
    </div>
    <!-- 右侧的色块 -->
    <div class="zIndexRight"></div>
  </div>
</template>

<script>
import printer from "./printer.vue";
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  components: { printer }
};
</script>

<style lang="scss" scoped>
@keyframes lamp {
  0%,
  25%,
  100% {
    background: #555;
  }
  5%,
  20% {
    background: rgb(11, 27, 53);
  }
}
@mixin container {
  position: absolute;
  height: 0px;
  z-index: 100;
}
.loginWindow {
  position: relative;
  width: 100vw;
  height: 100vh;
  overflow: hidden;
  .zIndexLeft {
    @include container;
    z-index: 60;
    width: 35vw;
    border-bottom: 100vh solid rgb(24, 42, 126);
    border-right: 30vh solid transparent;
  }
  .zIndexRight {
    @include container;
    right: 0px;
    width: 40vw;
    border-bottom: 100vh solid rgb(42, 104, 155);
    border-left: 40vh solid transparent;
  }
  .zIndexCnter {
    position: absolute;
    z-index: 80;
    width: 800px;
    height: 70vh;
    left: 40%;
    top: 50%;
    transform: translate(-50%, -50%);
    background: rgb(11, 27, 53);
    .bottom{
      position: absolute;
      top: -30px;
      left: -10px;
    }
    .bottom .lamp {
      position: absolute;
      top: 0.5em;
      width: 1.5em;
      height: 0.75em;
      background: #555;
      border-radius: 0.15em;
      -moz-border-radius: 0.15em;
      border-radius: 0.15em;
      animation: lamp 1.5s infinite;
    }
    .bottom .lamp:nth-child(1) {
      left: 0.75em;
      animation-delay: 0s;
    }
    .bottom .lamp:nth-child(2) {
      left: 3.25em;
      animation-delay: 0.25s;
    }
    .bottom .lamp:nth-child(3) {
      left: 5.75em;
      animation-delay: 0.5s;
    }
    .bottom .lamp:nth-child(4) {
      left: 8.25em;
      animation-delay: 0.75s;
    }
    .bottom .lamp:nth-child(5) {
      left: 10.75em;
      animation-delay: 1s;
    }
    .bottom .lamp:nth-child(6) {
      left: 13.25em;
      animation-delay: 1.25s;
    }

    .logo {
      display: inline-block;
      height: 80px;
      width: $base-left-menu-width;
      background-repeat: no-repeat;
      background-position-x: 50%;
      background-position-y: center;
      background-image: url("~@/assets/systemImg/bwLogo.png");
    }
  }
}
</style>