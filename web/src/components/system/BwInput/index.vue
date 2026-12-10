<template>
  <!-- 此组件为系统整数位输入组件 -->
  <el-input v-model="model" @input="Input" :maxlength="item.max" :disabled="item.disabled || disabled" @blur="blurFn(item)" 
  :placeholder="item.placeholder || `请输入`" :size="size"></el-input>
</template>

<script>
import { filterNum } from '@/utils/auth'
export default {
  props:{
    // v-model双向绑定值
    value:{
      type: [String, Number],
      default: ''
    },
    // 配置项约束
    item:{
      type: Object,
      default(){ return {} }
    },
    // 回调的第二参数
    object: {
      type: Object,
      default(){ return {} }
    },
    // 尺寸
    size:{
      type: String,
      default: ''
    },
    type: { // 选择输入正整数还是字符串（number, floatNumber）
      type: String,
      default: 'number'
    },
    minValue:{ // 最小值
      type: Number,
    },
    disabled: {
      type: Boolean,
      default: false
    }
  },
  data(){
    return {
      model: '',
      timer: '',
    }
  },
  watch:{
    value:{
      handler(n){
        this.model = String(n);
        this.Input();
      },
      immediate: true
    }
  },
  methods:{
    /**
     * 判断输入框的整数值
     * 1. 为0的情况
     * 2. 出现0123的情况
     */
    intInput(){
      this.model = this.model.replace(/[^0-9]/g, '').replace(/([0]*)(\d+)/, '$2')
      this.$emit('input', this.model)
    },

    /**
     * 判断输入框的整数及其小数值
     */
    floatInput(prefix = ""){
      clearTimeout(this.timer);
      if( this.model != ''){
        let str = this.model.substr(this.model.length -1 , this.model.length);
        let splitModel = this.model.split('.')
        if(this.model.length > 1 && str == '.' && splitModel.length < 3){
          this.timer = setTimeout(()=>{
            this.model = prefix + splitModel[0];
            this.$emit('input', this.model)
          },1000)
        }else{
          console.log(filterNum(this.model, (this.item.decimal || 2)))
          this.model = prefix + filterNum(this.model, (this.item.decimal || 2));
          console.log(this.model)
          this.$emit('input', prefix + this.model)
        }
      }
    },

    /**
     * 判断是否可以输入负整数
     */
    negativeInput(){
      if(this.model[0] === '-'){
        this.model = "-" + this.model.replace(/[^0-9]/g, '').replace(/([0]*)(\d+)/, '$2')
        this.$emit('input', this.model)
      }else{
        this.intInput();
      }
    },

    /**
     * 判断是否需要输入正小数和负小数
     */
    negativeFloatInput(){
      if(this.model[0] === '-'){
        this.floatInput("-");
      }else{
        this.floatInput();
      }
    },
    Input(){
      switch(this.type){
        case 'number': this.intInput(); break
        case 'floatNumber': this.floatInput(); break
        case 'negative': this.negativeInput(); break
        case 'negativeFloat': this.negativeFloatInput(); break
      }
    },
    blurFn(item){
      if(this.minValue){
        if(Number(this.model) < this.minValue){
          this.model = ''
        }
      }
      item.fn && item.fn(model, object);

      this.$emit('change')
    },
  }
}
</script>