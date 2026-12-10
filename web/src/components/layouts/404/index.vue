<template>
  <div class="page404">
    <div class="logo"></div>
    <div class="bullshit">
      <div class="bullshit-404">404</div>
      <div class="bullshit-oops">{{ oops }}</div>
      <div class="bullshit-headline">{{ headline }}</div>
      <div class="bullshit-info">{{ info }}</div>
      <el-button type="primary" icon="el-icon-thumb" size="small" @click="$router.back()">{{btn}}</el-button>
    </div>
  </div>
</template>

<script>
export default {
  data(){
    return{
      oops: '抱歉!',
      headline: '当前页面不存在...',
      info: '请检查您输入的网址是否正确，或点击下面的按钮返回首页。',
      btn: '返回首页',
    }
  }
}
</script>

<style lang="scss" scoped>
.page404 {
  width: 100vw;
  height: 100vh;
  overflow: hidden;
  .logo {
    position: absolute;
    left: 25%;
    top: 50%;
    width: 450px;
    height: 450px;
    transform: translateY(-50%);
    background-size: cover;
    background: url("~@/assets/systemImg/404.gif") no-repeat center center;
  }
  .bullshit {
    position: absolute;
    right: 25%;
    top: 50%;
    transform: translateY(-50%);
    width: 400px;
    padding: 30px 0;
    overflow: hidden;
    &-404{
      font-size: 80px;
      letter-spacing: 5px;
      padding: 15px 0px;
    }

    &-oops {
      margin-bottom: 20px;
      font-size: 32px;
      font-weight: bold;
      line-height: 40px;
      color: $base-color-blue;
      opacity: 0;
      animation-name: slideUp;
      animation-duration: 0.5s;
      animation-fill-mode: forwards;
    }

    &-headline {
      margin-bottom: 10px;
      font-size: 20px;
      font-weight: bold;
      line-height: 24px;
      color: #222;
      opacity: 0;
      animation-name: slideUp;
      animation-duration: 0.5s;
      animation-delay: 0.1s;
      animation-fill-mode: forwards;
    }

    &-info {
      margin-bottom: 30px;
      font-size: 13px;
      line-height: 21px;
      color: $base-color-grey;
      opacity: 0;
      animation-name: slideUp;
      animation-duration: 0.5s;
      animation-delay: 0.2s;
      animation-fill-mode: forwards;
    }

    &-return-home {
      display: block;
      float: left;
      width: 110px;
      height: 36px;
      font-size: 14px;
      line-height: 36px;
      color: #fff;
      text-align: center;
      cursor: pointer;
      background: $base-color-blue;
      border-radius: 100px;
      opacity: 0;
      animation-name: slideUp;
      animation-duration: 0.5s;
      animation-delay: 0.3s;
      animation-fill-mode: forwards;
    }

    @keyframes slideUp {
      0% {
        opacity: 0;
        transform: translateY(60px);
      }

      100% {
        opacity: 1;
        transform: translateY(0);
      }
    }
  }
}
</style>
