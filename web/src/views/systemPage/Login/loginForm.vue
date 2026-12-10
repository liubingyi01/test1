<template>
  <div class="loginForm">
    <div class="logo"></div>
    <div class="title">WELCOME LOGIN</div>
    <div class="window">
      <div class="line">
        <el-input v-model.trim="login.username" prefix-icon="el-icon-user-solid"></el-input>
      </div>
      <div class="line">
        <el-input v-model.trim="login.password" type="password" prefix-icon="el-icon-lock"></el-input>
      </div>
      <div class="line" v-if="hasRandCode">
        <el-input v-model.trim="login.randCode" type="text" prefix-icon="el-icon-c-scale-to-original"></el-input>
        <img class="imgCode" :src="baseCodeUrl" v-if="baseCodeUrl"  @click="getVerificationCode" />
        <div class="imgCode" v-loading="!baseCodeUrl"></div>
      </div>
      <el-button :icon="icon" :class="['btn', width == 80 ? 'btnLoading': '']" @click="Login" :disabled="width == 80">{{loginText}}</el-button>
    </div>
  </div>
</template>

<script>
import { verificationCode } from "@/api/login"
import { hasRandCode } from "@/config"
import { isNull } from "@/utils/auth"
import store from '@/store';
export default {
  data(){
    return{
      login:{
        username:'',
        password: '',
        randKey: '',
        randCode: ''
      },
      width: 300,
      icon: 'el-icon-key',
      loginText: '登录',
      baseCodeUrl: "",
      hasRandCode
    }
  },
  methods:{
    // 登录事件
    async Login(){
      if(isNull(this.login.username) || isNull(this.login.password)){
        return this.$message.error('请填写完整用户名或密码')
      }

      if(hasRandCode && isNull(this.login.randCode)){
        return this.$message.error('请填写完整验证码')
      }
      this.width = 80;
      this.icon = 'el-icon-loading';
      this.loginText = '';
      try{
        store.dispatch('user/ResetAll');
        await store.dispatch('user/Login', this.login);
        setTimeout(()=>{
          this.$router.push('/home')
        },500)
      }catch(err){

        this.login = {
          username:'',
          password: '',
          randKey: '',
          randCode: ''
        };
        this.getVerificationCode();
        this.width = 300;
        this.icon = 'el-icon-key';
        this.loginText = '登录';
      }
    },
    // 验证码事件
    async getVerificationCode(){
      if(!hasRandCode) return
      let res = await verificationCode();
      this.login.randKey = res.data.key;
      this.baseCodeUrl = res.data.img
    }
  },
  async created(){
    await this.getVerificationCode();
    this.$baseEventBus.$on("loginError", () => {
      this.getVerificationCode();
      this.width = 300;
      this.icon = 'el-icon-key';
      this.loginText = '登录';
    });
  },
  mounted(){
    // 按住回车触发登陆事件
    document.onkeydown = (e) => {
      let key = 0;
      if (window.event == undefined) {
        key = e.keyCode;
      } else {
        key = window.event.keyCode;
      }
      // enter的ASCII码是13
      if (key == 13) {
        this.Login();
      }
    };
  },
  destroyed() {
    document.onkeydown = null;
  }
}
</script>

<style lang="scss" scoped>
@mixin cancel{
  position: absolute;
  content: '';
  width: 70px;
  border-bottom: 1px solid black;
  top: 50%;
  transform: translateY(-50%);
}
.loginForm{
  position: fixed;
  z-index: 100;
  right: 10%;
  top: 50%;
  transform: translateY(-50%);
  width: 300px;
  padding: 15px 30px;
  .logo{
    width: 100px;
    height: 100px;
    border-radius: 50%;
    margin-left: 50%;
    transform: translateX(-50%);
    background-repeat: no-repeat;
    background-image: url("~@/assets/systemImg/avatar.gif");
  }
  .title{
    position: relative;
    text-align: center;
    margin: 20px 0px;
    font-size: 18px;
    font-weight: bold;
    &::before{
      @include cancel;
      left: 0;
    }
    &::after{
      @include cancel;
      right: 0;
    }
  }
  .window{
    width: 100%;
    .line{
      display: flex;
      align-items: center;
      margin-bottom: 10px;
      .imgCode{
        width: 150px;
        margin-left: 10px;
        height: 40px;
        border-radius: 4px;
        cursor: pointer;
      }
    }
    .btn{
      margin-left: 50%;
      transform: translateX(-50%);
      width: 300px;
    }

    .btnLoading {
      width: 80px;
    }
  }
}
</style>