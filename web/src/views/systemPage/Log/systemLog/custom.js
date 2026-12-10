export const searchList = [{
    label: "操作员姓名",
    prop: "operatorName",
    type: "search",
  },
  {
    label: "风险级别",
    prop: "riskLevel",
    type: "select",
    select: [{
        label: "高",
        value: "1",
      },
      {
        label: "中",
        value: "2",
      },
      {
        label: "低",
        value: "3",
      },
    ],
  },
  {
    label: "操作IP",
    prop: "reqIp",
    type: "search",
  },
  {
    label: "请求信息",
    prop: "reqDesc",
    type: "search",
  },
  {
    label: "模块名",
    prop: "moduleName",
    type: "search",
  },
  {
    label: "是否成功请求",
    prop: "reqFlag",
    type: "select",
    select: [{
        label: "否",
        value: "0",
      },
      {
        label: "是",
        value: "1",
      },
    ],
  },
  
  {
    label: "事件类型",
    prop: "eventType",
    type: "select",
    select: [{
        label: "系统事件",
        value: "2",
      },
      {
        label: "业务事件",
        value: "1",
      },
    ],
  },
  {
    label: "操作开始时间",
    prop: "operatorTime",
    type: "daterange",
    values: ["operatorTimeBegin", "operatorTimeEnd"],
  },
  {
    label: "排序类型",
    prop: "sortOrder",
    type: "select",
    select: [{
        label: "升序",
        value: "asc",
      },
      {
        label: "降序",
        value: "desc",
      },
    ],
  },
  {
    label: "排序字段",
    prop: "sortName",
    type: "select",
    select: [{
        label: "操作员IP",
        value: "reqIp",
      },
      {
        label: "操作时间",
        value: "operatorTime",
      },
      {
        label: "请求结果",
        value: "reqFlagName",
      }
    ],
  },
];

export const tableList = [{
    label: "模块名",
    prop: "moduleName",
    type: "text",
  },
  {
    label: '风险等级',
    prop: 'riskLevelName',
    type: 'text'
  },
  {
    label: '业务类型',
    prop: 'eventTypeName',
    type: 'text'
  },
  {
    label: "操作员编号",
    prop: "operatorId",
    type: "text",
  },
  {
    label: "操作员姓名",
    prop: "operatorName",
    type: "text",
  },
  {
    label: "操作员IP",
    prop: "reqIp",
    type: "text",
  },
  {
    label: "操作时间",
    prop: "operatorTime",
    type: "text",
  },
  {
    label: "请求地址",
    prop: "reqUrl",
    type: "text",
  },
  {
    label: "请求参数",
    prop: "reqParam",
    type: "text",
  },
  {
    label: "请求结果",
    prop: "reqFlagName",
    type: "text",
  },
  {
    label: "备注信息",
    prop: "reqDesc",
    type: "text",
  },
];

export const popList = [{
    label: "操作人",
    prop: "operatorName",
    type: "text",
  },
  {
    label: "年份",
    prop: "operatorTimeBegin",
    type: "text",
  },
  {
    label: "操作类型",
    prop: "moduleName",
    type: "text",
  },
  {
    label: "记录数",
    prop: "count",
    type: "text",
  },
];

export const popSearch = [{
    label: "操作人",
    prop: "operatorName",
    type: "search",
  },
  {
    label: "操作类型",
    prop: "reqDesc",
    type: "search",
  },
];

export const capacityCols = [{
  label: "容量设置",
  prop: "capVlue",
  type: "number",
  width: 100,
  required: true,
  place: "请输入,单位MB",
}, ];

/**
 * echarts数据集
 */
export const echartRnderFn = (res) => {
  var option = {
    backgroundColor: 'rgb(20, 58, 110)',
    color: ['#3cefff'],
    tooltip: {},
    grid: {
      left: '2%',
      right: '4%',
      bottom: '5%',
      top: '16%',
      containLabel: true
    },
    xAxis: [{
      type: 'category',
      data: res.data.xAxis[0].data,
      axisTick: {
        alignWithLabel: true,
      },
      nameTextStyle: {
        color: '#82b0ec',
      },
      axisLine: {
        lineStyle: {
          color: '#82b0ec',
        },
      },
      axisLabel: {
        rotate: 60,
        formatter: function(value) { //x轴名字省略号
          if (value.length > 5) {
            value = value.slice(0, 5) + '...'
            return value
          } else {
            return value
          }
        },
        textStyle: {
          color: '#82b0ec',
        },
      },
    }, ],
    yAxis: [{
      type: 'value',
      axisLabel: {
        textStyle: {
          color: '#82b0ec',
        },
        formatter: '{value}',
      },
      splitLine: {
        lineStyle: {
          color: '#0c2c5a',
        },
      },
      axisLine: {
        show: false,
      },
    }, ],
    series: [{
        name: '',
        type: 'pictorialBar',
        symbolSize: [20, 10],
        symbolOffset: [0, -5],
        symbolPosition: 'end',
        z: 12,
        label: {
          normal: {
            show: true,
            position: 'top',
            formatter: '{c}',
          },
        },
        data: res.data.series[0].data,
      },
      {
        name: '',
        type: 'pictorialBar',
        symbolSize: [20, 10],
        symbolOffset: [0, 5],
        z: 12,
        data: res.data.series[0].data,
      },
      {
        type: 'bar',
        itemStyle: {
          normal: {
            opacity: 0.7,
          },
        },
        barWidth: '20',
        data: res.data.series[0].data,
      },
      {
        type: 'effectScatter',
        silent: true,
        tooltip: {
          show: false,
        },
        zlevel: 3,
        symbolSize: 10,
        showEffectOn: 'render',
        rippleEffect: {
          brushType: 'stroke',
          color: '#3cefff',
          scale: 5,
        },
        itemStyle: {
          color: '#3cefff',
        },
        hoverAnimation: true,
        data: res.data.series[0].data.map(v => 0),
      },
    ],
  };


  return option
}