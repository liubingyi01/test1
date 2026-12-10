export const tableList = [
    {
        label: '任务ID', prop: 'fdJobId', type: 'text', width: 180,
    },
    { label: '开始时间', prop: 'fdStart', type: 'text' },
    { label: '结束时间', prop: 'fdEnd', type: 'text' },
    { label: '耗时（m/s）', prop: 'fdTime', type: 'text' },
    {
        label: '状态', prop: 'statusName', type: 'text', width: 130,
    },
    { label: '信息', prop: 'fdInfo', type: 'text' },
]
export const searchList = [
    {
        label: '状态', type: 'select', prop: 'fdStatus', select: [{ label: '正在运行', value: '0' }, { label: '成功', value: '1' }, { label: '失败', value: '2' }],
    },
]