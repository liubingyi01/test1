export const searchCols = [
  { label:'测试搜索',prop:'first', type:'search',required: true },
  { label:'测试搜索测试',prop:'first11', type:'inputList', start: 'first12', end: 'first13' },
  { label:'测试搜索测试测',prop:'first2', type:'number',required: true },
  { label:'测试搜索',prop:'first3', type:'floatNum',required: true },
  { label:'测试搜索6',prop:'first5', type:'search', validate: change },
  { label:'测试搜索6',prop:'first6', type:'year' },
  { label:'测试搜索6',prop:'first7', type:'month' },
  { label:'测试搜索6',prop:'first8', type:'daterange' },
  { label:'测试搜索6',prop:'first9', type:'dates' },
  { label:'测试搜索6',prop:'first10', type:'monthrange' },
  { label:'测试搜索',prop:'first1', type:'select' },
]

const change = (model, rules, value, callBack) => {
  if(model.first1 == '3'){
    callBack('第一检测的值不能为3')
  }
  if(value == '2'){
    callBack('当前值不能等于2')
  }else{
    callBack()
  }
}

const date = (model, rules, value, callBack) => {
  if(model.first8 && value){
    if(new Date(model.first8).getTime() > new Date(value).getTime()){
      callBack('第九检测时间不能小于第八检测时间')
    }else{
      callBack()
    }
  }
}

export const formCols = [
  { label:'第一检测',prop: 'first1', type:'text', width: 45, required: true },
  { label:'第二检测',prop: 'first2', type:'select', width: 45, required: true },
  { label:'第三检测',prop: 'first7', type:'text', width: 45, validate: change },
  { label:'第三检测',prop: 'first3', type:'year', width: 45},
  { label:'第四检测',prop: 'first4', type:'number', width: 45 },
  { label:'第五检测',prop: 'first5', type:'floatNum', width: 45 },
  { label:'第六检测',prop: 'first6', type:'month', width: 45, occupy: true },
  { label:'第八检测',prop: 'first8', type:'date', width: 45 },
  { label:'第九检测',prop: 'first9', type:'date', width: 45, validate: date },
  { label:'第十检测',prop: 'first10', type:'file', width: 100 },
  { label:'第十一检测',prop: 'first11', type:'textarea', width: 100 },
  { label:'自定义插槽',prop: 'first12', type:'custom', width: 100 },
]

// 正常一级表头
export const tableCols = [
  { label:'操作', prop:'btns', type:'custom', fixed: 'left' },
  { label:'里程碑节点展示',prop:'first', type:'text',fixed: 'left' },
  { label:'里程碑节点展示',prop:'first2', type:'select'},
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点展示',prop:'first', type:'text',width: 300 },
  { label:'里程碑节点展示',prop:'first', type:'text',width: 300 },
  { label:'里程碑节点展示',prop:'first', type:'text',width: 300 },
  { label:'里程碑节点展示',prop:'first', type:'text',width: 300 },
  { label:'自定义列',prop:'first', type:'custom', }
]

// 开启多级表头
export const tableMergeCols = [
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点-1',prop:'first', type:'merge', merge: [
    { label:'里程碑节点展示-1-1',prop:'first', type:'text', },
    { label:'里程碑节点展示-1-2',prop:'first', type:'merge',merge:[
      { label:'里程碑节点展示-1-2-1',prop:'first', type:'text', },
      { label:'里程碑节点展示-1-2-2',prop:'first', type:'text', },
      { label:'里程碑节点展示-1-2-3',prop:'first', type:'merge', merge:[
        { label:'里程碑节点展示-1-2-3-1',prop:'first', type:'custom', width: 180},
        { label:'里程碑节点展示-1-2-3-2',prop:'first', type:'text', width: 180 },
        { label:'里程碑节点展示-1-2-3-3',prop:'first', type:'text', width: 180 },
      ]},
    ]},
    { label:'里程碑节点展示-1-3',prop:'first', type:'merge',merge:[
      { label:'里程碑节点展示-1-3-1',prop:'first', type:'text', },
      { label:'里程碑节点展示-1-3-2',prop:'first', type:'text', },
      { label:'里程碑节点展示-1-3-3',prop:'first', type:'merge', merge:[
        { label:'里程碑节点展示-1-3-3-1',prop:'first', type:'text', width: 180},
        { label:'里程碑节点展示-1-3-3-2',prop:'first', type:'text', width: 180},
      ]},
    ]},
    { label:'里程碑节点展示-1-4',prop:'first', type:'text', },
  ]},
]

// 懒加载表格配置项
export const tableLoadCols = [
  { label:'序号',prop:'index', type:'text', fixed: true },
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点展示',prop:'first', type:'text', },
  { label:'里程碑节点展示',prop:'first', type:'text', },
]