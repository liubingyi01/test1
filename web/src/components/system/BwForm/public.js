/**
 * 导出bwForm组件的公共方法，实现代码的可阅读性以及解耦
 */

/**
 * 生成自定义校验规则
 */
export const validateRules = []

/**
 * 动态赋予label宽度
 */
export const computedItemWidth = (width) =>{
  return `calc(${width}% - 10px)`
}

/**
 * 判断是否是 输入框，文本域 ，密码
 */
export const typeInput = ['text', 'password', 'textarea']

/**
 * 判断是否是 整数和小数, 负整数和整数
 */
export const floatNumType = ['number', 'floatNum', 'negative']

/**
 * 判断是否是 年，月， 时间区间，
 */
export const typeDate = ['date', 'month', 'datetimerange', 'year', 'daterange']

export const renderTypeCan = (type, item) =>{
  return item.includes(type)
}

// 显示时间数据的接受和传递的结构类型
export const forMat = (type) => {
  if(type == 'month'){ return 'yyyy-MM' }
  if(type == 'date'){ return 'yyyy-MM-dd' }
  if(type == 'year'){ return 'yyyy' }
  if(type == 'datetimerange'){ return 'yyyy-MM-dd' }
  if(type == 'daterange'){ return 'yyyy-MM-dd' }
}

// 动态计算label长度
export const computedLabelWidth = (val) =>{
  let arr = val.map((v)=> { return v.label.length  })
  let maxLabel = Math.max(...arr);
  if(maxLabel > 7){ return ((maxLabel * 17.3) / 16).toFixed(2) }else{ return (120 / 16).toFixed(2) }
}


// 需要通过失去焦点触发校验的类型
export let blurArrType = ['text','textarea','password','number','floatNum','search']

/**
 * 根据字符串查询父组件中函数方法
 * @param {*vue实例} component 
 * @param {*函数名称} fnName 
 * @returns 父节点中的函数名称
 */
export const findVueComponentFn = (component, fnName) => {
  let targetComponent = null;
  
  const fn = (vueComponent) => {
    if(vueComponent[fnName]){
      targetComponent = vueComponent[fnName]
      return
    }

    if(vueComponent.$parent){
      fn(vueComponent.$parent)
    }
  }

  fn(component)

  return targetComponent
}

// 动态生成校验规则
export const reloadRules = (data, model, that) => {
  let rules = {};
  data.forEach((v)=>{
    let ruleArr = [];
    // 必填校验
    if(v.required){
      let arr = [
        { required: true, message: `${v.label}为必填项`,trigger: 'blur'},
        { required: true, message: `${v.label}为必填项`,trigger: 'change'}
      ]
      ruleArr.push(...arr)
    }
    // 自定义校验规则
    if(v.validate){
      // 当自定义规则为字符串时 为了防止代码编译的问题，这里只会读取async类型的函数
      if(typeof(v.validate) == 'string'){
        let targetFn = findVueComponentFn(that, v.validate);
        if(!targetFn) return

        ruleArr.push({
          validator: async (rule, value, callBack) => {
            const res = await targetFn(value, model, v)
            if (res) {
              callBack(new Error(res))
            } else {
              callBack()
            }
          }, trigger: v.trigger || ['change','blur']
        })
      }
      if(typeof(v.validate) == 'function'){
        // 针对不同类型的配置项生成单独的触发方式
        let arr = [];
        if(blurArrType.includes(v.type)){
          arr = [{ validator: v.validate.bind(this, model), trigger: 'blur'}]
        }else{
          arr = [
            { validator: v.validate.bind(this, model), trigger: 'change'},
            { validator: v.validate.bind(this, model), trigger: 'blur'},
          ]
        }
        // 有可能两个校验规则都需要触发,或者自定义校验方式的
        if(v.trigger && v.trigger.length){
          v.trigger.forEach((j)=>{
            typeof(v.validate) == 'function' && arr.push({ validator: v.validate.bind(this, model), trigger: j })
          })
        }
        ruleArr.push(...arr)
      }
    }

    // 将校验规则绑定表单元素
    if (ruleArr.length > 0) {
      rules[v.customProp || v.prop]  = ruleArr
    }
  })
  return rules;
}