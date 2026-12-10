export const searchList = [
    { label: '流程定义Key', prop: 'processdefinitionKey', type: 'search' },
    { label: '状态', prop: 'status', type: 'search' },
    { label: 'class名', prop: 'modelName', type: 'search' },
    { label: '创建事件开始', prop: 'createTimeBegin', type: 'date' },
    { label: '创建事件结束', prop: 'createTimeEnd', type: 'date' },
]

export const tableList = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 150 },
    {
        label: '状态', prop: 'status', type: 'text', width: 100,
    },
    {
        label: '流程示例ID', prop: 'processinstanceId', type: 'text', width: 230,
    },
    {
        label: '流程Key', prop: 'processdefinitionKey', type: 'text', width: 160,
    },
    {
        label: '名称', prop: 'name', type: 'text', width: 230,
    },
    {
        label: '对应业务数据ID', prop: 'businessId', type: 'text', width: 230,
    },
    {
        label: 'class名', prop: 'modelName', type: 'text', width: 160,
    },
    {
        label: '创建时间', prop: 'createTime', type: 'text', width: 160,
    },
    {
        label: '创建者', prop: 'creatorName', type: 'text', width: 160,
    },
    {
        label: '驳回类型', prop: 'rejectType', type: 'text', width: 160,
    },
    {
        label: '驳回通过后是否删除已审批人员', prop: 'isDeleteApprovedPerson', type: 'text', width: 400,
    },
    {
        label: '是否全部人员都能催办', prop: 'isAllUrging', type: 'text', width: 300,
    },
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