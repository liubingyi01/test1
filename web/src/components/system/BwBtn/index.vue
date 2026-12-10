<template>
  <div v-if="type">
    <template v-for="(item,i) in btnList">
        <template v-if="item.type == type">
          <el-button :type="item.typeEcil" v-if="filterBtn(item) && type == 1" :size="Size" :class="item.styleClass" :key="'btns'+i"
          @click="emitEvent(item.fn)">{{item.name}}</el-button>
          <el-link class="tableTdLink" :underline="false" :type="item.typeEcil" v-if="filterBtn(item) && type == 2"
          :class="item.styleClass" :key="'btns'+i" @click="emitEvent(item.fn)">{{item.name}}</el-link>
        </template>
    </template>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'

export default {
  computed: {
    ...mapGetters({
      oldList: 'user/oldList',
    }),
    handleRoutes() {
      return this.menuList;
    },
  },
  props:{
    code:{
      type: String,
      default: ''
    },
    type: {
      type: [ String, Number],
      default: 0
    },
    model:{
      type: Object,
      default(){ return {} }
    },
    btnCodeFilter: {
      type: Function,
      default: ()=>{}
    },
    char:{
      type: Boolean,
      default: false
    },
    Size:{
      type: String,
      default: 'small'
    },
  },
  data(){
    return{
      modelObj:{},
      btnList: [],
      valArr: []
    }
  },
  watch:{
    code:{
      handler(){
        this.btns();
      }
    },
    btnCodeFilter:{
      handler(v){
        this.$emit('update:btnCodeFilter', n);
      }
    }
  },
  methods:{
    // 分发器模式  + 反射机制 让子组件调用父组件的方法
    emitEvent(fnName) {
      this.$emit('dispatch', fnName, this.model);
    },
    // 按钮的二次过滤
    filterBtn(item) {
      if (this.type == 2) { // 表格内按钮
        let val = '';
        if (this.btnCodeFilter) {
          val = this.btnCodeFilter[item.code];
        }
        if (val) {
          const value = Object.keys(val)[0];
          // 校验传进来的判断值为字符串还是函数
          if (typeof (val[value]) == 'string' || typeof (val[value]) == 'number') { // 为字符串或者数字时
            if (this.model.data && this.model.data[value] == val[value]) {
              return true;
            }
            if (this.model[value] == val[value]) {
              return true;
            }
            return false;
          } // 为函数时
          let a;
          if (this.model.data) {
            a = val[value](this.model.data[value], this.model.data);
          } else {
            a = val[value](this.model[value], this.model);
          }
          return a;
        }
      } else { // 顶部按钮
        let val = '';
        if (this.btnCodeFilter) {
          val = this.btnCodeFilter[item.code];
        }
        if (typeof val == 'boolean') {
          return val;
        }
        if (typeof val == 'function') {
          return val();
        }
        return true;
      }
      return true;
    },
    btns() {
      const btn = this.oldList.find((item) => item.code == this.code);
      if (btn) {
        btn.btnList.forEach((v) => {
          if (/(删除)/.test(v.name)) {
            v.typeEcil = 'danger';
          } else {
            v.typeEcil = 'primary';
          }

          if (/(返回)/.test(v.name)) {
            v.typeEcil = '';
          }

          if (this.type == 2 && this.char) {
            v.typeEcil = 'text';
          }
        });
        this.btnList = JSON.parse(JSON.stringify(btn.btnList)).concat([]);
      }
    }
  },
  created() {
    // if (UserModule.urlList.length == 0) {
    //   UserModule.Set_UrlList(JSON.parse(localStorage.getItem('menuList')));
    // }
    this.modelObj = this.model;
  },
  mounted() {
    this.btns();
  }
}
</script>
