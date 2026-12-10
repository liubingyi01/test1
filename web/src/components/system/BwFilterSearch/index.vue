<template>
  <!-- 横向搜索栏 -->
  <div class="search" :key="key">
    <transition-group name="my">
      <template v-for="(item,index) in crossDataJson">
        <div :key="item.prop" class="line" v-if="ToLoad(index)">
          <span class="label" :style="{ width: labelWidth+'px' }">{{item.label}} :</span>
          <template v-if="item.type == 'custom'">
              <slot :name="item.prop" :data="includeArr"/>
          </template>
          <div class="values">
            <span v-if="item.multiple" @click="selectAll(item.prop,index)" :class="[filterAll(item.prop,index)?'active':'']">全选</span>
            <span v-for="(items,i) in (item.values || [])" :key="'arrayitems'+i" @click="activeLine(item.prop,items.key,item.multiple)"
            :class="[filter(item.prop,items.key)?'active':'showText']">
              {{items.value}}
              <i :class="['el-icon-success',filter(item.prop,items.key)?'activeIcon':'activeIconCreated']"></i>
            </span>
          </div>
        </div>
      </template>
    </transition-group>
    <div class="btns">
      <el-button v-if="toLoad" type="primary" size="mini" @click="showmore">{{showText}}</el-button>
      <slot name="btns" :data="includeArr"></slot>
    </div>
  </div>
</template>

<script>
import request from '@/utils/request';
import { copy } from '@/utils/auth';
export default {
  props:{
    cols:{ // 配置项
      type: Array,
      default(){ return [] }
    },
    url:{ // 动态获取数据的请求地址
      type: String,
      default: '',
    },
    labelWidth:{ // 左侧文字宽度
      type: Number,
      default: 100
    },
    toLoad: { // 表示是否加载更多
      type: Boolean,
      default: false
    },
    active: { // 表示默认勾选
      type: Object,
      default(){ return {} }
    },
    selectUpdate:{ // 异步加载数据
      type: Object,
      default(){ return {} }  
    }
  },
  watch:{
    cols:{
      handler(n){
        // 监听传过来数据的变化，清空上一次用户的选择
        this.includeArr = [];
        this.crossDataJson = copy(n);
        this.url && this.requestData(n);
        this.key = `${String(new Date().getTime())}crosswise`;
      },
      deep: true, 
      immediate: true
    },
    selectUpdate:{
      // 不通过url地址就可以通过这个方法实现功能
      handler(n){
        Object.keys(n).forEach((v) => {
          const index = this.crossDataJson.findIndex((j) => j.prop == v);
          if (index > -1) {
            this.$set(this.crossDataJson[index], 'values', n[v]);
          }
        });
        this.$forceUpdate();
      },
      deep: true
    },
    active:{
      // 监听默认值的变化
      handler(n){
        this.includeArr = this.activeArr(n);
        this.$emit('select', this.filterModel());
      },
      deep: true
    }
  },
  data(){
    return{
      // 用来存放用户选择的数据
      includeArr: [],
      // 默认展示的行数
      more: 3,
      showText: '筛选更多',
      // 防止重复渲染，就地复用
      key : 'filterSearch',
      crossDataJson: [],

    }
  },
  methods:{
    activeLine(prop, key, multiple) {
      // 条件的点击事件和选择模式，是否多选和单选
      const model = {
        prop,
        key,
      };
      if (multiple) {
        if (this.includeArr.some((item) => item.prop == prop && item.key == key)) {
          const index = this.includeArr.findIndex((item) => item.prop == prop && item.key == key);
          this.includeArr.splice(index, 1);
        } else {
          this.includeArr.push(model);
        }
        this.$emit('select', this.filterModel());
      } else {
        if (this.includeArr.some((item) => item.prop == prop)) {
          const index = this.includeArr.findIndex((item) => item.prop == prop);
          if (this.includeArr.some((item) => item.prop == prop && item.key == key)) {
            this.includeArr.splice(index, 1);
            this.$emit('select', this.filterModel());
            return;
          }
          this.includeArr.splice(index, 1, model);
        } else {
          this.includeArr.push(model);
        }
        this.$emit('select', this.filterModel());
      }
    },
    selectAll(prop, index) {
      // 全选及取消全选事件
      if (this.filterAll(prop, index)) {
        for (let i = this.includeArr.length - 1; i >= 0; i--) {
          if (this.includeArr[i].prop == prop) {
            this.includeArr.splice(i, 1);
          }
        }
      } else {
        for (let i = this.includeArr.length - 1; i >= 0; i--) {
          if (this.includeArr[i].prop == prop) {
            this.includeArr.splice(i, 1);
          }
        }
        this.crossDataJson.forEach((v) => {
          if (v.prop == prop) {
            v.values.forEach((j) => {
              this.includeArr.push({
                prop,
                key: j.key,
              });
            });
          }
        });
      }
      this.$emit('select', this.filterModel());
    },
    // 发送动态获取下拉值的事件
    requestData(data) {
      if (!Array.isArray(data)) { return []; }
      const result = [];
      data.forEach((v) => {
        if (v.dictCode) {
          result.push(v.dictCode);
        }
      });
      this.url && this.fetch(result);
    },

    // 发送动态获取数据的请求
    fetch(code) {
      request({
        url: this.url,
        method: 'post',
        data: code,
      }).then((res) => {
        if (res.code == '0' && res.data.dicItems) {
          res.data.dicItems.forEach((v) => {
            const index = this.crossDataJson.findIndex((j) => j.dictCode == v.name);
            if (index > -1) { this.$set(this.crossDataJson[index], 'values', v.values); }
          });
        }
      });
    },

    filterModel() {
      // 将筛选好的数组进行扁平化数据
      const model = {};
      this.includeArr.forEach((v) => {
        const arr = [];
        this.includeArr.forEach((j) => {
          if (v.prop == j.prop) {
            arr.push(j.key);
          }
        });
        if (arr.length <= 1) {
          model[v.prop] = arr[0] || '';
        } else {
          model[v.prop] = arr;
        }
      });
      return model;
    },

    filterAll(prop, index) {
      // 高亮全选
      const data = this.crossDataJson[index].values;
      let nums = 0;
      this.includeArr.forEach((v) => {
        if (v.prop == prop) {
          nums++;
        }
      });
      if (nums == data.length) {
        return true;
      }
      return false;
    },

    ToLoad(index) {
      // 根据是否要加载更多来判断结构
      if (this.toLoad) {
        return index < this.more;
      }
      return true;
    },
    showmore() {
      // 点击查看更多
      if (this.showText == '筛选更多') {
        this.more = this.crossDataJson.length + 1;
        this.showText = '筛选收缩';
      } else {
        this.more = 3;
        this.showText = '筛选更多';
      }
    },

    filter(name, key) {
      // 展示筛选
      if (this.includeArr.some((item) => item.prop == name && item.key == key)) {
        return true;
      }
      return false;
    },

    activeArr(n) {
      // 格式化默认勾选数据
      const arr = [];
      Object.keys(n).forEach((v) => {
        if (this.active[v] instanceof Array) {
          this.active[v].forEach((j) => {
            const model = {
              prop: v,
              key: j,
            };
            arr.push(model);
          });
        } else {
          const model = {
            prop: v,
            key: this.active[v],
          };
          arr.push(model);
        }
      });
      return arr;
    }
  },
  created() {
    this.includeArr = this.activeArr(this.active);
  }
}
</script>

<style scoped lang="scss">
.my-enter,.my-leave-to{
    opacity:  0;/*透明度*/
    transform: translateY(70px);
}
.my-enter-active,.my-leave-active{
    transition: all 1s ease;
}
.search{
  width:100%;
  .btns{
    position: relative;
    width: 100%;
    padding: 5px 0px;
    display: flex;
    align-items: center;
    justify-content: flex-end;
    .updown{
      position: absolute;
      left: 50%;
      top: 0px;
      transform: translateX(-50%);
    }
  }
  .line{
    width: 100%;
    padding: 10px 0px;
    border-bottom: 1px dashed #ccc;
    display: flex;
    .label{
      font-size: 14px;
      margin-right:10px;
      margin-top: 9px;
      text-align: right;
      min-width: 100px;
    }
    .values{
      flex:1;
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      span{
        display: block;
        padding: 5px 12px;
        margin: 5px 10px 5px 0px;
        cursor: pointer;
        border:1px solid transparent;
        box-sizing: border-box;
        font-size: 13px;
        user-select: none;
      }
      .active{
        border: 1px solid $themeColor;
        color: $themeColor;
        border-radius: 3px;
      }
      .activeIconCreated{
        visibility: hidden;
      }
      .activeIcon{
        visibility: visible;
      }
    }
  }
}
</style>
