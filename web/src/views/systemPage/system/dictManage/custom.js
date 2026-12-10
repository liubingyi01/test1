export const searchList = [{
    label: '字典英文', prop: 'name', type: 'search',
  }];

  export const tableList = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left' , width: 150,},
    {
      label: '字典编号', prop: 'dictId', type: 'text', width: 300,
    },
    { label: '字典英文', prop: 'dictEng', type: 'text' },
    { label: '字典中文', prop: 'dictChn', type: 'text' },
    { label: '状态', prop: 'dictStatusName', type: 'text' },
    { label: '备注', prop: 'remark', type: 'text' },
  ];

  export const form = [
    {
      label: '字典英文',
      prop: 'dictEng',
      type: 'text',
      required: true,
      width: 100,
    },
    {
      label: '字典中文',
      prop: 'dictChn',
      type: 'text',
      required: true,
      width: 100,
    },
    {
      label: '备注', prop: 'remark', type: 'text', width: 100,
    },
  ];