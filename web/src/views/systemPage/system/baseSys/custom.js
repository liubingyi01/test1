export const searchList = [{
    label: '名称',
    prop: 'fdName',
    type: 'search'
  },
  {
    label: '描述',
    prop: 'fdDesc',
    type: 'search'
  },
]
export const formlist = [{
    label: '编码',
    prop: 'id',
    type: 'text',
    required: true,
    width: 50
  },
  {
    label: '名称',
    prop: 'fdName',
    type: 'text',
    required: true,
    width: 50
  },
  {
    label: '首页地址',
    prop: 'fdUrl',
    type: 'text',
    required: true,
    width: 50
  },
  {
    label: '描述',
    prop: 'fdDesc',
    type: 'text',
    width: 50
  },
]

export const tableList = [{
    label: '操作',
    prop: 'btns',
    type: 'custom',
    fixed: 'left',
    width: 150,
  },
  {
    label: '编码',
    prop: 'id',
    type: 'text'
  },
  {
    label: '名称',
    prop: 'fdName',
    type: 'text'
  },
  {
    label: '描述',
    prop: 'fdDesc',
    type: 'text'
  },
  {
    label: '首页地址',
    prop: 'fdUrl',
    type: 'text',
    width: 400,
  },
]