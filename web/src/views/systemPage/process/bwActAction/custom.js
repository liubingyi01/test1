export const searchList = [
    { label: '操作名称', prop: 'actionName', type: 'search' },
    { label: '操作类型', prop: 'actionType', type: 'search' },
    { label: '关键字code', prop: 'actionCode', type: 'select' },
    { label: '人员类型', prop: 'actionNode', type: 'select' },
]
export const tableList = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left' },
    { label: '关键字code', prop: 'actionCode', type: 'text' },
    { label: '操作名称', prop: 'actionName', type: 'text' },
    { label: '操作方式', prop: 'actionMode', type: 'text' },
    { label: '操作类型', prop: 'actionType', type: 'text' },
    { label: '人员类型', prop: 'actionNode', type: 'text' },
]

export const formList = [
    {
        label: '关键字code', prop: 'actionCode', type: 'select', required: true, width: 90,
    },
    {
        label: '操作名称', prop: 'actionName', type: 'text', required: true, width: 90,
    },
    {
        label: '操作方式', prop: 'actionMode', type: 'text', required: true, width: 90,
    },
    {
        label: '操作类型', prop: 'actionType', type: 'text', required: true, width: 90,
    },
    {
        label: '人员类型', prop: 'actionNode', type: 'select', required: true, width: 90,
    },
]