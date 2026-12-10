export const searchList = [
    { label: '流程定义Key', prop: 'procDefKey', type: 'search' },
    { label: '节点ID', prop: 'nodeId', type: 'search' },
    { label: '操作类型', prop: 'actionType', type: 'search' },
]

export const tableList = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150 },
    { label: '流程定义Key', prop: 'procDefKey', type: 'text' },
    { label: '节点ID', prop: 'nodeId', type: 'text' },
    { label: '操作类型', prop: 'actionType', type: 'text' },
    { label: '超时提醒时长', prop: 'timeoutReminder', type: 'text' },
    { label: '消息跳转地址', prop: 'moduleUrl', type: 'text' },
]

export const formList = [
    {
        label: '流程定义Key', prop: 'procDefKey', type: 'text', required: 'true', width: 90,
    },
    {
        label: '节点ID', prop: 'nodeId', type: 'text', required: 'true', width: 90,
    },
    {
        label: '操作类型', prop: 'actionType', type: 'text', required: 'true', width: 90,
    },
    {
        label: '超时提醒时长', prop: 'timeoutReminder', type: 'text', required: 'true', width: 90,
    },
    {
        label: '消息跳转地址', prop: 'moduleUrl', type: 'text', width: 90,
    },
]