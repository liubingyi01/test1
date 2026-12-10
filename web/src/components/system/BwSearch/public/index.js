export const dataPickerType = ['date', 'month', 'year', 'daterange','dates', 'monthrange'];

/**
 * 
 * @param {类型} type 
 * @returns { 返回展示格式 string }
 */
export const forMatSearch = (type) => {
  let format = "";
  switch(type){
    case 'date' : format = 'yyyy-MM-dd'; break
    case 'month' : format = 'yyyy-MM'; break
    case 'year' : format = 'yyyy'; break
    case 'daterange' : format = 'yyyy-MM-dd'; break
    case 'dates' : format = 'yyyy-MM-dd'; break
    case 'monthrange': format = 'yyyy-MM'; break
  }
  return format
}

let mustForMatType = ['daterange'];

/**
 * 
 * @param {*配置项} cols 
 * @param {*需要操作的对象} model 
 * @returns 格式化好的值
 */
export const forMatModel = (cols, model) =>{
  Object.keys(model).forEach(v=>{
    let item = cols.find(j=> j.prop == v);
    if(item && mustForMatType.includes(item.type) && item.values && item.values.length && model[item.prop]){
      item.values.forEach((k,i)=> model[k] = model[item.prop][i])
      delete model[item.prop]
    }
  })
  return model;
}