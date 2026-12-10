export const searchList = [
    {
        label: '状态', prop: 'fdStatus', type: 'select', select: [{ label: '正在运行', value: 0 }, { label: '成功', value: 1 }, { label: '失败', value: 2 }],
    },
]

export const tableList = [
    { label: '任务名称', prop: 'jobName', type: 'text' },
    { label: '开始时间', prop: 'fdStart', type: 'text' },
    { label: '结束时间', prop: 'fdEnd', type: 'text' },
    { label: '耗时（ms）', prop: 'fdTime', type: 'text' },
    { label: '状态', prop: 'statusName', type: 'text' },
    {
        label: '信息', prop: 'fdInfo', type: 'text', width: 330,
    },
]