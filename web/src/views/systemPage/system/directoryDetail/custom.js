export const tableList = [
  { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150,},
  { label: '明细编号', prop: 'codeId', type: 'text', width: 150 },
  { label: '明细key', prop: 'codeKey', type: 'text' },
  { label: '明细值', prop: 'codeValue', type: 'text' },
  { label: '明细名称', prop: 'codeDesc', type: 'text', width: 200 },
  { label: '排序号', prop: 'priority', type: 'text' },
  { label: '所属上级', prop: 'parentValue', type: 'text' },
]

  export const session = [
    { label: '明细KEY', prop: 'codeKey', type: 'text', required: true, width: 50 },
    { label: '明细值', prop: 'codeValue', type: 'text', required: true, width: 50 },
    { label: '明细名称', prop: 'codeDesc', type: 'text', required: true, width: 50 },
    { label: '排序号', prop: 'priority', type: 'text', width: 50},
    { label: '所属上级', prop: 'parentValue', type: 'text', width: 50 },
  ]