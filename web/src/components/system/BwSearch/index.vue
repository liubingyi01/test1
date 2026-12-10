<template>
  <div class="searchTable">
    <el-form v-bind="$attrs" v-on="$listeners"
     :inline="true" :rules="rules" :model="model" ref="searchForm" class="searchForm" :label-width="computed_label_width+'rem'" size="small">
      <template v-for="(item, i) in List">
        <el-form-item :label="item.label+':'" class="formLine" v-if="!isPop ? i < foldNum : i < i + 1" :key="'formNever'+ i" :prop="item.prop">
          <template v-if="['search', 'text'].includes(item.type)">
            <el-input size="small" v-model="model[item.prop]" :placeholder="item.place || `请输入`" :disabled="item.disabled" :maxlength="item.max" 
            @blur="item.fn && item.fn(model(item.prop), model)"></el-input>
          </template>

          <!-- 数字 / 小数点 输入框 -->
          <template v-if="item.type == 'number' || item.type == 'floatNum'">
            <bw-input v-model="model[item.prop]" :item="item" :object="model" :type="item.type" size="small"></bw-input>
          </template>

          <!-- 下拉选择 -->
          <template v-if="item.type == 'select'">
            <el-select size="small" :popper-append-to-body="false" @change="item.fn && item.fn(model[item.prop], model)" :disabled="item.disabled" 
              v-model="model[item.prop]" :multiple="item.multiple ? true : false" clearable collapse-tags>
              <el-option v-for="(item, i) in item.select" :key="'itemSelect_' + i" :label="item.label || item.text" :value="item.value"></el-option>
            </el-select>
          </template>

          <!-- 下拉选择虚拟列表 -->
          <template v-if="item.type == 'virtualSelect'">
            <virtualSelect size="small" :item="item" :model.sync="model[item.prop]" :select="item.virtualSelect" @change="item.fn && 
            item.fn(model(item.prop), model)"></virtualSelect>
          </template>

          <!-- 年 / 月份 / 周 / 日期/ 日期区间 / 时间区间 选择器  -->
          <template v-if="renderTypeCan(item.type, dataPickerType)">
            <el-date-picker size="small" v-model="model[item.prop]" :type="item.type" :format="forMatSearch(item.type)" :value-format="forMatSearch(item.type)" 
            placeholder="请选择" @change="item.fn && item.fn(model[item.prop], model)" :disabled="item.disabled" ></el-date-picker>
          </template>

          <!-- 数字输入集合 -->
          <template v-if="item.type == 'inputList' && item.start && item.end">
            <div class="inputList">
              <bw-input v-model="model[item.start]" :item="item" :object="model" :type="item.type" size="small"></bw-input>
              <span class="icon">-</span>
              <bw-input v-model="model[item.end]" :item="item" :disabled="!String(model[item.start])" :object="model" :type="item.type" size="small" :minValue="Number(model[item.start])"></bw-input>
            </div>
          </template>

          <!-- 自定义插槽 -->
          <template v-if="item.type == 'custom'">
            <!-- 递归组件插槽 -->
            <search-item :item="item" :data="model" v-if="isPop"></search-item>
            <!-- 自身插槽 -->
            <slot :name="item.prop" :data="model" v-else></slot>
          </template>
      </el-form-item>
      </template>
      <section class="btnSearch" v-if="!isPop">
        <el-button type="primary" size="small" icon="el-icon-search" @click="search"></el-button>
        <el-button type="primary" size="small" @click="reset">重置</el-button>
        <el-button type="primary" v-if="cols.length > foldNum" size="small" @click="showCan = !showCan">{{ showCan ? '收起更多' : '查看更多' }}</el-button>
        <div class="btns-search-right">
          <slot name="btns" :data="model"></slot>
        </div>
      </section>
    </el-form>

    <!-- 递归自身出现下拉选项 -->
    <transition-group class="content" name="fade-list">
      <div class="popup" v-if="showCan" key="searchContent">
        <!-- 递归搜索组件生成下拉弹窗内搜索配置项 -->
        <searchForm :cols="cols" :model="model" :isPop="true" :foldNum="foldNum" :selectUpdate="selectUpdate"></searchForm>
      </div>
    </transition-group>
    
  </div>
</template>

<script>
import virtualSelect from "@/components/system/BwvirtualSelect/index.vue"
import searchItem from "@/components/system/BwSearch/searchItem/index.vue"
import bwInput from "@/components/system/BwInput/index.vue"
import { renderTypeCan, computedLabelWidth } from '@/components/system/BwForm/public'
import { dataPickerType, forMatSearch, forMatModel } from "@/components/system/BwSearch/public/index"
import { copy } from "@/utils/auth"
import { reloadRules } from "@/components/system/BwForm/public"
export default {
  name: 'searchForm',
  components:{
    virtualSelect,
    searchItem,
    bwInput
  },
  props:{
    cols: { // 生成配置项
      type: Array,
      default(){ return [] }
    },
    model: { // 绑定的表单对象
      type: Object,
      default(){ return {} }
    },
    selectUpdate:{ // 动态更新枚举值
      type: Object,
      default(){ return {} }
    },
    foldNum:{ // 默认显示数量
      type: Number,
      default: 3
    },
    isPop:{ // 控制是否是弹窗
      type: Boolean,
      default: false
    },
    labelWidth: {
      type: Number,
      default: 0
    }
  },
  watch:{
    cols: {
      handler(n){
        // 因为涉及到selectUpdate会修改原cols，所以进行一次深拷贝
        this.computed_label_width = this.labelWidth ? (this.labelWidth / 16) : computedLabelWidth(n);
        let arr = copy(n);
        // 生成弹窗内的显示配置
        this.isPop ? (this.List = arr.slice(this.foldNum, arr.length)) : (this.List = arr);
        // 生成校验规则
        this.rules = reloadRules(n, this.model);
      },
      deep: true,
      immediate: true
    },
    selectUpdate:{
      // 更新下拉值
      handler(n){
        // 下拉值的更新，但是对于虚拟列表的值建议进行Object.freeze进行约束，防止进行深度get和set，占用不必要的内存
        this.$nextTick(()=>{
          Object.keys(n).forEach((v) => {
            const index = this.List.findIndex((k) => k.prop == v);
            if (index != -1) {
              this.$set(this.List[index], this.List[index].type, n[v]);
            }
          });
        })
      },
      deep: true,
      immediate: true
    }
  },
  data(){
    return {
      List: [],
      dataPickerType,
      showCan: false,
      rules: {},
      computed_label_width: 0
    }
  },
  methods:{
    renderTypeCan,
    forMatSearch,
    // 搜索事件
    search(){
      let copyModel = copy(this.model)
      let model = forMatModel(this.cols, copyModel)
      this.$emit('search', copy(this.model), model);
    },
    // 重置事件
    reset(){
      Object.keys(this.model).forEach(v=>{
        if(Array.isArray(this.model[v])){ this.$set(this.model, v, []) }else{ this.$set(this.model, v, '') }
      })
      this.$emit('search', {}, {}, 'reset');
    },
    // 触发校验规则
    verify() {
      return this.$refs.searchForm.validate();
    },
    // 清空某个校验规则
    clearValidate(val) {
      this.$refs.searchForm.clearValidate(val)
    },
    // 重置整个表单
    resetFields(){
      this.$refs.searchForm.resetFields();
    }
  }
}
</script>

<style lang="scss" scoped>
@import '@/components/system/BwSearch/public/search.scss';
</style>