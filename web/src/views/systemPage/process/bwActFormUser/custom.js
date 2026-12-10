export const searchList = [
    { label: '流程表单名称', prop: 'moduleName', type: 'search' },
    { label: '类型', prop: 'type', type: 'select' },
    { label: '部门名称', prop: 'deptName', type: 'search' },
    { label: '用户姓名', prop: 'userName', type: 'search' },
]
export const formList = [
    {
        label: '流程表单ID', prop: 'processFormId', type: 'text', width: 90,
    },
    {
        label: '类型', prop: 'type', type: 'select', width: 90,
    },
    {
        label: '用户ID', prop: 'userId', type: 'text', width: 90,
    },
    {
        label: '部门ID', prop: 'deptId', type: 'text', width: 90,
    },
    {
        label: '部门名称', prop: 'deptName', type: 'text', width: 90,
    },
    {
        label: '用户姓名', prop: 'userName', type: 'text', width: 90,
    },
]

export const tableList = [
    { label:'操作', prop:'btn', type:'custom', fixed: 'left', width: 150 },
    { label: '表单名称', prop: 'moduleName', type: 'text' },
    { label: '表单Key', prop: 'moduleCode', type: 'text' },
    { label: '类型', prop: 'type', type: 'text' },
    { label: '部门名称', prop: 'deptName', type: 'text' },
    { label: '用户姓名', prop: 'userName', type: 'text' },
]