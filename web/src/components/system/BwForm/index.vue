<template>
  <!-- 博微表单组件 -->
  <el-form v-bind="$attrs" v-on="$listeners"
    class="bwForm" ref="bwForm" :model="model" :label-width="labelComputedWidth + 'rem'" :rules="rules" :validate-on-rule-change="false" 
    size="small" :label-suffix="labelSuffix || ':'" @submit.native.prevent="() => { }">
    <el-form-item class="slotHeader" label-width="0">
      <slot name="btns" :data="Object.assign({},model)"></slot>
    </el-form-item>
    <template v-for="(item, i) in colsList">
      <el-form-item :key="'formNever'+ i" :prop="item.customProp || item.prop" :label="item.label" class="formLine"
      :style="{width: computedItemWidth(item.width)}">

        <!-- 输入框 / 密码 / 文本域  -->
        <template v-if="renderTypeCan(item.type, typeInput)">
          <el-input :type="item.type" resize="none" v-model.trim="model[item.prop]" :maxlength="item.max" :rows="String(item.rows || 3)"
          :title="item.disabled ? model[item.prop]:''" :disabled="item.disabled" @blur="change(item)" :placeholder="item.placeholder"></el-input>
        </template>

        <!-- 纯数字 / 小数   -->
        <template v-if="renderTypeCan(item.type, floatNumType)">
          <bw-input v-model="model[item.prop]" :item="item" :object="model" :type="item.type" @change="change(item)"></bw-input>
        </template>

        <!-- 年， 月， 时间 -->
        <template v-if="renderTypeCan(item.type, typeDate)">
          <el-date-picker 
            v-model="model[item.prop]" :type="item.type" :format="forMat(item.type)" :value-format="forMat(item.type)" 
            :disabled="item.disabled" :placeholder="item.placeholder || '请选择'" @change="change(item)">
          </el-date-picker>
        </template>

        <!-- 下拉选择(普通，数据量小的时候使用) -->
        <template v-if="item.type == 'select'">
          <el-select :popper-append-to-body="false" @change="change(item)" :disabled="item.disabled" v-model="model[item.prop]"
          :multiple="item.multiple ? true : false" :placeholder="item.placeholder || '请选择'" collapse-tags>
            <el-option v-for="(item, i) in item.select" :key="'itemSelect_' + i" :label="item.label || item.text" :value="item.value"></el-option>
          </el-select>
        </template>

        <!-- 下拉选择(虚拟滚动，数据量大的时候使用) -->
        <template v-if="item.type == 'virtualSelect'">
          <virtualSelect :item="item" :model.sync="model[item.prop]" :select="item.virtualSelect" @change="change(item)"></virtualSelect>
        </template>

        <!-- 文件上传（基本） -->
        <template v-if="item.type == 'file'">
          <bw-upload v-model="model[item.prop]" :disabled="item.disabled" :mainId="item.mainId" :previewFileFun="item.previewFileFun"></bw-upload>
        </template>

        <!-- 复选框 -->
        <template v-if="item.type == 'checkBox'">
          <el-checkbox-group v-model="model[item.prop]" @change="change(item)">
            <el-checkbox v-for="(checkBox,i) in item.checkBox" :label="checkBox.label" :key="'checkBox'+ i" :disabled="item.disabled"></el-checkbox>
          </el-checkbox-group>
        </template>

        <!-- 单选框 -->
        <template v-if="item.type == 'radio'">
          <el-radio-group v-model="model[item.prop]" :disabled="item.disabled" @change="change(item)">
            <el-radio v-for="(radio,i) in item.radio" :key="'radio'+ i" :label="radio.value">{{radio.label || radio.text}}</el-radio>
          </el-radio-group>
        </template>

        <!-- 富文本编辑器 -->
        <template v-if="item.type == 'editor'">
          <BwEditor v-model="model[item.prop]" :disabled="item.disabled"></BwEditor>
        </template>

        <!-- 自定义插槽 -->
        <template v-if="item.type == 'custom'">
          <slot :name="item.prop" :column="item" />
        </template>
      </el-form-item>

      <!-- 占位符 -->
      <div v-if="item.occupy" :style="{width: item.width +'%'}" :key="'occupy'+i"></div>
      <div v-if="item.occupyDouble" style="width: 100%" :key="'occupyDouble'+i"></div>
    </template>
  </el-form>
</template>

<script>
import bwInput from "@/components/system/BwInput/index.vue"
import virtualSelect from '@/components/system/BwvirtualSelect/index.vue'
import BwEditor from "@/components/system/BwEditor/index.vue"
import { computedItemWidth, typeDate, typeInput, renderTypeCan, forMat, computedLabelWidth, reloadRules, floatNumType } from "./public"
export default {
  name: 'BwForm',
  components:{
    virtualSelect,
    bwInput,
    BwEditor
  },
  props:{
    labelSuffix: {
      type: String,
      default: ":"
    },
    cols: { // 表单生成配置项
      type: Array, 
      default(){ return [] },
      required: true
    },
    model: { // 表单绑定对象
      type: Object,
      default(){ return {} },
      required: true
    },
    labelWidth:{ // 左侧显示宽度
      type: Number,
      default: 0
    },
    selectUpdate:{ // 动态更新下拉更新值
      type: Object,
      default(){ return {} }
    }
  },
  data(){
    return{
      typeInput,
      typeDate,
      floatNumType,
      // 显示宽度
      labelComputedWidth: 0,
      // 校验规则
      rules: {},
      // 存储配置项
      colsList: [],
    }
  },
  watch:{
    cols:{
      handler(n){
        // 计算宽度
        this.colsList = n;
        this.labelComputedWidth = this.labelWidth ? (this.labelWidth / 16) : computedLabelWidth(n);
        // 生成校验规则
        this.rules = reloadRules(n, this.model, this)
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
          const index = this.colsList.findIndex((k) => k.prop == v);
            if (index != -1) {
              this.$set(this.colsList[index], this.colsList[index].type, n[v]);
            }
          });
        })
      },
      deep: true,
      immediate: true
    },
    model:{
      handler(n){
        // Object.keys(n).forEach((v) => {
        //   // 此处操作是因为element-form校验的都是string类型的，所以对于返回的值需要进行string
        //   if (typeof (n[v]) == 'number') {
        //     n[v] = String(n[v]);
        //   }
        // });
        this.$emit('update:model', n);
      },
      deep: true
    }
  },
  methods:{
    computedItemWidth,
    renderTypeCan,
    forMat,

    // 收集change事件
    change(item) {
      item.fn && item.fn(this.model[item.prop])
      this.$emit('change', item, this.model)
    },

    // 触发校验规则
    verify() {
      return this.$refs.bwForm.validate();
    },
    // 清空某个校验规则
    clearValidate(val) {
      this.$refs.bwForm.clearValidate(val)
    },
    // 重置整个表单
    resetFields(){
      this.$refs.bwForm.resetFields();
    }
  }
}
</script>

<style lang="scss" scoped>
::v-deep .el-date-editor.el-input, .el-date-editor{
  width: 100%;
  min-width: 220px;
}
::v-deep .el-select{
  width: 100%;
  display: inline-block;
  position: relative;
}
.bwForm{
  width: 100%;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  .slotHeader {
    width:100%;
    margin-bottom: 10px;
  }
  .formLine{
    margin-right: 10px;
  }
  ::v-deep .el-form-item__label{
    font-size: 13px !important;
  }
}
</style>