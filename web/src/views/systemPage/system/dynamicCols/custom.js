export const formlist = [
    {
        label: '表名编码', prop: 'fdTbCode', type: 'text', required: true, width: 45,
    },
    {
        label: '排序号', prop: 'fdOrder', type: 'text', width: 45,
    },
    {
        label: '字段属性名', prop: 'fdField', type: 'text', required: true, width: 45,
    },
    {
        label: '字段名称', prop: 'fdName', type: 'text', required: true, width: 45,
    },
    {
        label: '是否主键', prop: 'fdIsPri', type: 'radio', required: true, width: 45, radio: [{ text: '是', value: '1' }, { text: '否', value: '0' }],
    },
    {
        label: '是否固定列', prop: 'fdIsFixed', type: 'radio', required: true, width: 45, radio: [{ text: '是', value: '1' }, { text: '否', value: '0' }],
    },
    {
        label: '是否必须字段', prop: 'fdIsMust', type: 'radio', required: true, width: 45, radio: [{ text: '是', value: '1' }, { text: '否', value: '0' }],
    },
    {
        label: '默认展示', prop: 'fdIsDef', type: 'radio', required: true, width: 45, radio: [{ text: '是', value: '1' }, { text: '否', value: '0' }],
    },
    {
        label: '附加属性', prop: 'fdAtts', type: 'text', width: 100,
    },
]

export const searchList = [
    {
        label: '表名编码', prop: 'fdTbCode', type: 'search',
    },
    { label: '字段属性名', prop: 'fdField', type: 'search' },
    { label: '字段名称', prop: 'fdName', type: 'search' },
]

export const tableList = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150 },
    { label: '表名编码', prop: 'fdTbCode', type: 'text' },
    { label: '字段属性名', prop: 'fdField', type: 'text' },
    { label: '字段名称', prop: 'fdName', type: 'text' },
    { label: '是否主键', prop: 'priName', type: 'text' },
    { label: '是否固定', prop: 'fixedName', type: 'text' },
    { label: '是否必须', prop: 'mustName', type: 'text' },
    { label: '默认展示', prop: 'defName', type: 'text' },
    { label: '排序号', prop: 'fdOrder', type: 'text' },
    {
        label: '附加属性', prop: 'fdAtts', type: 'text', width: 300,
    },
]