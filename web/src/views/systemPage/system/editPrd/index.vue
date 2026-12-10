<template>
  <div class="part">
    <div class="title">密码修改</div>
    <bw-form class="from" :cols="formList" :model.sync="model" :width="35" ref="form"></bw-form>

    <div class="d-flex ai-center jc-center">
      <el-button size="small" type="primary" @click="save">确认保存</el-button>
    </div>
  </div>
</template>

<script>
import { modifyPwd } from "@/api/systemAdmin";
import { formList } from "./custom";
import { getData } from '@/utils/storage';
import { logOut } from "@/utils/auth"
import { sk } from "@/config"
import { SG_sm2Encrypt } from '@/assets/secret/SM'

import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      formList,
      model: {
        name: '',
      },
    };
  },
  methods: {
    async save() {
      // 提交事件
      await this.$refs.form.verify();
      if (this.model.passWord != this.model.confirmPwd) {
        return this.$message.error("前后密码不一致");
      }
      // 后端 bwapp.sys.password.submitEncy 开启时会对 passWord/confirmPwd
      // 强制做 SM2 解密，这里必须用与后端 priKey 配对的公钥 sk 加密后再提交。
      // 注意：后端会先比较两个字段再解密，而 SM2 加密带随机数，同一明文加密结果也不同，
      //       因此必须只加密一次、两个字段复用同一密文，否则会报“两次密码不一致”。
      const pwdCipher = SG_sm2Encrypt(this.model.passWord, sk);
      let computeModel = {
        oldPassWord: SG_sm2Encrypt(this.model.oldPassWord, sk),
        passWord: pwdCipher,
        confirmPwd: pwdCipher,
      }
      
      await modifyPwd(computeModel);
      this.$message.success('操作成功请重新登录!');
      this.$Post('/logout.do', {}).then(()=>{
        logOut()
      })
    },
  },
  mounted() {
    this.model.name = JSON.parse(getData('bwUser')).loginName;
  },
  created() {
   if((getData('bwUpdatePwd') === 'true' && getData('bwUpdatePwd')) && this.$route.path === '/updatePwd'){
    this.$message.warning("密码初始状态已修改，请勿重复修改。")
    this.$router.push({ path: '/' })
   }
  }
};
</script>

<style lang="scss" scoped>
.part {
  width: 40%;
  height: 100%;
  .from {
    margin: 0px auto;
  }
  .title {
    width: 100%;
    display: flex;
    font-size: 15px;
    font-weight: bold;
    padding-left: 10px;
    padding-top: 5px;
    justify-content: space-between;
    align-items: center;
  }
}
</style>
