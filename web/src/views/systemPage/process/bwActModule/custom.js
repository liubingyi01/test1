export const searchList = [
    { label: '模块名称', prop: 'processdefinitionKey', type: 'search' },
    { label: '模块CODE', prop: 'status', type: 'search' },
    { label: '流程定义KEY', prop: 'modelName', type: 'search' },
]

export const tableList = [
    { label:'操作', prop:'btns', type:'custom', fixed: 'left', width: 500, },
    {
        label: '默认状态', prop: 'status', type: 'text', width: 100,
    },
    {
        label: '模块名称', prop: 'moduleName', type: 'text', width: 230,
    },
    {
        label: '模块CODE', prop: 'moduleCode', type: 'text', width: 160,
    },
    {
        label: '模块地址', prop: 'moduleUrl', type: 'text', width: 160,
    },
    {
        label: '流程类型', prop: 'processType', type: 'text', width: 160,
    },
    {
        label: '部署类型', prop: 'deployType', type: 'text', width: 160,
    },
    {
        label: '流程定义KEY', prop: 'processdefinitionKey', type: 'text', width: 160,
    },
    {
        label: '流程定义名称', prop: 'processdefinitionName', type: 'text', width: 160,
    },
    {
        label: '流程定义备注说明', prop: 'processdefinitionDescription', type: 'text', width: 240,
    },
    {
        label: '版本号', prop: 'version', type: 'text', width: 100,
    },
    {
        label: '是否挂起', prop: 'suspended', type: 'text', width: 120,
    },
    {
        label: '驳回类型', prop: 'rejectType', type: 'text', width: 220,
    },
    {
        label: '驳回通过后是否删除已审批人员', prop: 'isDeleteApprovedPerson', type: 'text', width: 260,
    },
    {
        label: '是否全部人员都能催办', prop: 'isAllUrging', type: 'text', width: 260,
    },
]

export const formList = [
    {
        label: '是否默认', prop: 'status', type: 'radio', required: 'true', width: 90,
    },
    {
        label: '模块名称', prop: 'moduleName', type: 'text', required: 'true', width: 90,
    },
    {
        label: '流程定义CODE', prop: 'moduleCode', type: 'text', required: 'true', width: 90,
    },
    {
        label: '模块地址', prop: 'moduleUrl', type: 'text', required: 'true', width: 90,
    },
    {
        label: '流程定义ID', prop: 'processdefinitionKey', type: 'text', required: 'true', width: 90,
    },
    {
        label: '流程定义名称', prop: 'processdefinitionName', type: 'text', required: 'true', width: 90,
    },
    {
        label: '流程定义备注说明', prop: 'processdefinitionDescription', type: 'text', required: 'true', width: 90,
    },
    {
        label: '部署类型', prop: 'deployType', type: 'radio', required: 'true', width: 90,
    },
    {
        label: '流程类型', prop: 'processType', type: 'radio', required: 'true', width: 90,
    },
    {
        label: '驳回类型', prop: 'rejectType', type: 'select', required: 'true', width: 90,
    },
    {
        label: '驳回通过后是否删除已审批人员', prop: 'isDeleteApprovedPerson', type: 'radio', required: 'true', width: 90,
    },
    {
        label: '是否全部人员都能催办', prop: 'isAllUrging', type: 'radio', required: 'true', width: 90,
    },
]