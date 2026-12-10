<template>
  <!-- 登录页面 -->
  <div class="bwLogin" v-if="!isIscLogin">
    <!-- 色块布局 -->
    <canCelBox></canCelBox>
    <!-- 登录信息提交 -->
    <loginForm></loginForm>
  </div>
</template>

<script>
import loginForm from "./loginForm.vue"
import canCelBox from "./canCelBox.vue"
import store from '@/store';
import { getData } from "@/utils/storage";
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  name: 'login',
  components: {
    canCelBox,
    loginForm
  },
  computed: {
    isIscLogin() {
      return window.g.isc || process.env.VUE_APP_ISC == 'true'
    }
  },
  methods: {
    async init() {
      const loginUrl = window.g.loginUrl || process.env.VUE_APP_LOGIN_URL
      const ticketName = process.env.VUE_APP_TICKET || 'ticket'
      const loading = this.$loading({
        lock: true,
        text: '系统登录中,请稍候...',
        spinner: 'el-icon-loading',
        background: 'rgba(0, 0, 0, 0.7)',
      });
      if (!this.$route.query[ticketName]) {
        // 如果没有ticket 返回isc登录页
        return window.location.href = loginUrl;
      }
      try {
        store.dispatch('user/ResetAll');
        await store.dispatch('user/loginIsc', { ticket: this.$route.query[ticketName] });
        loading.close();
        this.$router.push('/home');
      } catch (err) {
        loading.close();
        this.$message.error(err);
        window.location.href = loginUrl
      }
    }
  },
  created() {
    // 如果当前用户已经登录成功，则直接跳转首页
    if(getData('bwToken')){
      this.$router.push('/home');
      return
    }
    this.isIscLogin && this.init()
  }
}
</script>