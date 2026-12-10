import _ from 'lodash';

export const typeMap = {
  bar: ['base', 'title', 'label', 'legend', 'tooltip', 'toolbox', 'dataZoom', 'xAxis', 'yAxis'],
  line: ['base', 'title', 'label', 'legend', 'tooltip', 'toolbox', 'dataZoom', 'xAxis', 'yAxis'],
  pie: ['base', 'title', 'label', 'legend', 'tooltip', 'toolbox', 'pie'],
  funnel: ['base', 'title', 'label', 'legend', 'tooltip', 'toolbox', 'funnel'],
  radar: ['base', 'title', 'label', 'legend', 'tooltip', 'toolbox', 'radar'],
  liquidFill: ['title', 'label', 'tooltip', 'toolbox', 'liquidFill'],
  '2y': ['base', 'title', 'label', 'legend', 'tooltip', 'toolbox', 'dataZoom', 'xAxis', '2y'],
  map: ['title', 'tooltip', 'toolbox', 'map'],
};

const echartsTypeMap = {
  bar: 'bar',
  line: 'line',
  pie: 'pie',
  funnel: 'funnel',
  radar: 'radar',
  liquidFill: 'liquidFill',
  '2y': 'bar',
  map: 'map',
};

function getValueByPath(sourceData, path) {
  const pathArr = path.split('.');
  let res = sourceData;
  for (let i = 0; i < pathArr.length; i++) {
    res = res[pathArr[i]]
  }
  return res;
}

/**
 * 数据分组
 * @param { <{vm:"",dimension:[{label:"",value:""}],quota:[{label:"",value:""}]}> } dataSet 数据集设置
 * @param { Array<tableList> } sourceData 原始数据
 * @param { String } type 图表类型
 * @returns
 */
const calcUtils = (dataSet, sourceData=[], type = '') => {
  const quotaValueMapToLabel = {}; // 指标值与label的映射
  const map = {};
  // 根据维度分组
  sourceData.forEach((s) => {
    let dimensionKey = [];
    dataSet.dimension.forEach((d) => {
      const value = getValueByPath(s, d.value);
      dimensionKey.push(value);
    });
    let key = dimensionKey.join('-');
    map[key] ? map[key].push(s) : (map[key] = [s]);
  });

  // 类目树数据
  let dimension = [];
  // 系列数据
  let quota = {};
  // 右值轴数据
  let rightQuota = {};

  // 组装系列数据
  for (const key in map) {
    dimension.push(key);
    let count = undefined;
    dataSet.quota.forEach((q) => {
      quotaValueMapToLabel[q.value] = q.label;
      count = map[key].reduce((prev, cur) => {
        const value = getValueByPath(cur, q.value);
        prev += Number(value);
        return prev;
      }, 0);
      quota[q.value]
        ? quota[q.value].push({ name: key, value: count })
        : (quota[q.value] = [{ name: key, value: count }]);
    });
    if (dataSet.rightQuota && dataSet.rightQuota.length) {
      dataSet.rightQuota.forEach((q) => {
        quotaValueMapToLabel[q.value] = q.label;
        count = map[key].reduce((prev, cur) => {
          const value = getValueByPath(cur, q.value);
          prev += Number(value);
          return prev;
        }, 0);
        rightQuota[q.value]
          ? rightQuota[q.value].push({ name: key, value: count })
          : (rightQuota[q.value] = [{ name: key, value: count }]);
      });
    }
  }

  let legend = []; // 多维度时收集图例数据
  let seriesData = []; // 多维度时处理后的系列数据

  // 维度最多选择2类
  if (dataSet.dimension.length === 2) {
    dimension = [];
    let seriesName = [];
    // 第一个维度值
    let firstDimensionKey = dataSet.dimension[0].value;
    // 第二个维度值
    let secondDimensionKey = dataSet.dimension[1].value;
    // 第一个维度值类别
    let firstSet = new Set();
    // 第二个维度值类别
    let secondSet = new Set();
    // 获取各维度值类别
    sourceData.forEach((v) => {
      const firstSetVal = getValueByPath(v, firstDimensionKey);
      const secondSetVal = getValueByPath(v, secondDimensionKey);
      firstSet.add(firstSetVal);
      secondSet.add(secondSetVal);
    });
    // 多维度标识, 有值表示多维度
    legend = [...firstSet];
    // 类目轴数据
    dimension = legend;
    // 多维度时第二个维度转为系列类别
    seriesName = [...secondSet];
    // 对应值名称
    let seriesKey = dataSet.quota[0].value;
    // 系列-类目-值 三重循环组装数据
    for (let i = 0; i < seriesName.length; i++) {
      let obj = { name: seriesName[i], data: [] };
      for (let j = 0; j < legend.length; j++) {
        let res = sourceData.reduce((prev, cur) => {
          const firstDimensionVal = getValueByPath(cur, firstDimensionKey);
          const secondDimensionVal = getValueByPath(cur, secondDimensionKey);
          if (
            secondDimensionVal === seriesName[i] &&
            firstDimensionVal === legend[j]
          ) {
            const value = getValueByPath(cur, seriesKey)
            prev += Number(value);
            return prev;
          } else {
            return prev;
          }
        }, 0);
        obj.data.push(res);
      }
      seriesData.push(obj);
    }
  }

  // 雷达图 数据处理
  if (type === 'radar') {
    // 指示器数据
    dimension = dimension.map((v) => {
      return { name: v };
    });

    for (const key in quota) {
      let radarSeriesData = [
        {
          name: quotaValueMapToLabel[key],
          value: [],
        },
      ];
      radarSeriesData[0].value = quota[key].reduce((prev, cur) => {
        prev.push(cur.value);
        return prev;
      }, []);
      quota[key] = radarSeriesData;
    }
  }

  // 通用
  let res = {
    dimension,
    quota,
  };

  // 仅在多维度时有以下数据
  if (legend.length) {
    res.legend = legend;
    res.seriesData = seriesData;
  }

  // 多y轴时有以下数据
  if (type === '2y') {
    res.rightQuota = rightQuota;
  }
  return res;
};

export default calcUtils;

/**
 * 千分位分隔符
 * @param { Number } num 待处理值
 * @param { Number } unit 按位分割 
 * @param { String } str 分隔符 
 * @returns 
 */
function separator(num, unit = 3, str = ',') {
  num = num + '';
  if (num[0] === '.') {
    return '0';
  }
  num = num.replace(/[^0-9.]/gi, '');
  let numberArr = num.split('.');
  let reArr = numberArr[0].split('').reverse();
  let res = '';
  reArr.forEach((item, index) => {
    if (index && index % unit === 0) {
      res += str;
      res += item;
    } else {
      res += item;
    }
  });
  res =
    res
      .split('')
      .reverse()
      .join('') +
    (numberArr[1] ? '.' : '') +
    (numberArr[1] || '');
  return res;
}

/**
 * 格式化-自动
 * @param { object } param echarts 格式化暴露参数
 * @param { object } format 格式化配置项
 * @returns 
 */
function getAutoValue(param, format) {
  const { unit, unitText, suffix, thousandthMark } = format;
  let value = Number(param.value) / unit;
  if (thousandthMark) {
    value = separator(value);
  }
  return `${value}${unitText}${suffix}`;
}

/**
 * 数值格式化
 * @param { object } param echarts 格式化暴露参数
 * @param { object } format 格式化配置项
 * @returns 
 */
function getNumValue(param, format) {
  const { floatLen, unit, unitText, suffix, thousandthMark } = format;
  let value = Number(param.value);
  value = (value / unit).toFixed(floatLen);
  if (thousandthMark) {
    value = separator(value);
  }
  return value + unitText + suffix;
}

/**
 * 百分比格式化
 * @param { object } param echarts 格式化暴露参数
 * @param { object } format 格式化配置项
 * @returns 
 */
function getPercentValue(param, format) {
  const { floatLen, thousandthMark } = format;
  let value = Number(param.value);
  value = value * 100;
  value = value.toFixed(floatLen);
  if (thousandthMark) {
    value = separator(value);
  }
  return value + '%';
}

/**
 * 指标轴标签格式化处理格式化处理
 * @param { Object } format
 *  -- type: "auto", // auto:默认 | num:数值 | percent:百分比
 *  -- floatLen: 2, // 小数位数
 *  -- unit: 1, //  1: 无 | 1000: 千 | 10000: 万 | 1000000: 百万 | 100000000: 亿
 *  -- unitText: "", //  无 | 千 | 万 | 百万 | 亿 |
 *  -- suffix: "", // 后缀
 *  -- thousandthMark: false // 千分分隔符
 * @returns
 */
function yAxisLabelFormatter(format) {
  const { type } = format;
  let formatter = null;
  if (type === 'auto') {
    // y轴中的 param 只有刻度值
    formatter = (val) => {
      return getAutoValue({ value: val }, format);
    };
  } else if (type === 'num') {
    formatter = function(val) {
      return getNumValue({ value: val }, format);
    };
  } else if (type === 'percent') {
    formatter = function(val) {
      return getPercentValue({ value: val }, format);
    };
  }
  return formatter;
}

/**
 * 获取提示框 【对象格式】 格式化后 html 结构
 * @param {*} param
 * @param {*} format
 * @returns
 */
function getParamToolTipFormatterStr(param, format) {
  let str = '';
  const { type } = format;
  let value = null;
  if (type === 'auto') {
    value = getAutoValue(param, format);
  } else if (type === 'num') {
    value = getNumValue(param, format);
  } else if (type === 'percent') {
    value = getPercentValue(param, format);
  }
  str += `
    <div style="line-height: 24px;display: flex; justify-content: space-between;align-content: center;">
      <div>
        ${param.marker} <span style="margin-right: 20px">${param.seriesName}</span>
      </div>
      <div style="font-weight: bold;">
        ${value}
      </div>
    </div>
  `;
  return str;
}

/**
 * 获取提示框组件 【数组格式】 的格式化后的 html 结构
 * @param { Array } params
 * @param { Object } format
 * @returns
 */
function getParamsToolTipFormatterStrByArray(params, format) {
  let str = '';
  const name = params[0].name;
  str = `
    <div>${name}</div>
  `;
  params.forEach((param) => {
    str += getParamToolTipFormatterStr(param, format);
  });
  return str;
}

/**
 * 雷达图提示框组件格式化处理
 * @param {*} param
 * @param {*} format
 * @param {*} eData
 */
function getRadarParamTooltipFormatterStr(param, format, eData) {
  let str = `
    <div>${param.name}</div>
  `;
  let dimension = eData.dimension;
  dimension.forEach((d, i) => {
    const value = param.data.value[i];
    str += getParamToolTipFormatterStr(
      { value, marker: param.marker, seriesName: d.name },
      format
    );
  });
  return str;
}

/**
 * 提示格式化
 * @param {*} format 数据格式同上
 * @param {*} eData 图表数据
 */
function toolTipFormatter(format, eData) {
  let formatter = null;
  formatter = (params) => {
    let str = '';
    // 柱状图折线图
    if (Array.isArray(params)) {
      str = getParamsToolTipFormatterStrByArray(params, format);
    }
    // 雷达图
    else if (params.seriesType === 'radar') {
      str = getRadarParamTooltipFormatterStr(params, format, eData);
    }
    // 饼图, 漏斗
    else {
      const name = params.name;
      str = `
        <div>${name}</div>
      `;
      str += getParamToolTipFormatterStr(params, format);
    }
    return str;
  };
  return formatter;
}

// 获取系列标签文本
function getSeriesLabelText(params, value) {
  if(params.seriesType === 'map') {
    return params.name
  }
  if (params.seriesType === 'pie') {
    return `${params.name}: ${value}`;
  }

  return value;
}

/**
 * 系列标签格式化
 * @param {*} formatter 
 * @returns 
 */
function seriesLabelFormatter(formatter) {
  let formatterFun = null;
  if (formatter.type === 'auto') {
    formatterFun = function(params) {
      const value = getAutoValue(params, formatter);
      return getSeriesLabelText(params, value)
    };
  } else if (formatter.type === 'num') {
    formatterFun = function(params) {
      const value = getNumValue(params, formatter);
      return getSeriesLabelText(params, value)
    };
  } else if (formatter.type === 'percent') {
    formatterFun = function(params) {
      const value = getPercentValue(params, formatter);
      return getSeriesLabelText(params, value)
    };
  }
  return formatterFun;
}

/**
 * 获取系列配置
 * @param {*} arr
 * @param {*} chartsStyle
 * @param {*} eData
 * @param {*} isLeft
 * @returns
 */
function getSeriesOptions(arr, chartsStyle, eData, isLeft = true) {
  let series = [];
  arr.forEach((v) => {
    if (!v) return;
    const seriesItem = {
      type: echartsTypeMap[chartsStyle.type],
      name: v.label,
      data: eData.quota[v.value] || [],
    };

    // 优质轴系列
    if (!isLeft) {
      seriesItem.type = 'line';
      seriesItem.yAxisIndex = 1;
      seriesItem.data = eData.rightQuota[v.value] || [];
    }

    // 属性设置
    setSeriesAttr(chartsStyle.type, chartsStyle.base, seriesItem);

    if (chartsStyle.type === 'radar') {
      delete seriesItem.name;
    }

    // 格式化
    const label = _.cloneDeep(chartsStyle.label?.[v.value]);
    if (label) {
      const formatter = _.cloneDeep(chartsStyle.label[v.value].formatter);
      label.formatter = seriesLabelFormatter(formatter);
    }

    // 类型图独有配置
    if (chartsStyle.chartSelfOptions) {
      for (const key in chartsStyle.chartSelfOptions) {
        seriesItem[key] = chartsStyle.chartSelfOptions[key];
      }
    }

    if(label?.show) {
      seriesItem.label = label;
    }
    series.push(seriesItem);
  });
  return series;
}

// 折线属性
function setSeriesAttr(type, base, seriesItem) {
  if (typeMap[type].includes('base')) {
    const { smooth, areaStyle, symbol, symbolSize, lineStyle, stack } = base;
    if(['line', 'bar'].includes(seriesItem.type)) {
      seriesItem.stack = stack;
    }

    if (['line'].includes(seriesItem.type)) {
      seriesItem.smooth = smooth;
      seriesItem.symbol = symbol;
      seriesItem.symbolSize = symbolSize;
      seriesItem.lineStyle = lineStyle;
    }

    if(['radar', 'line'].includes(seriesItem.type)) {
      seriesItem.areaStyle = areaStyle;
    }
  }
}

/**
 * 基础配置颜色处理
 * @param { Object } base 基础颜色
 * -- color 颜色集
 * -- gradient 是否渐变
 * -- opacity 不透明度
 * -- smooth 平滑折线
 * @param { Object } seriesType 模型类别
 */
function dealWithBaseColor(base, seriesType) {
  // 渐变不支持不透明度
  const colors = [];
  if (base.gradient) {
    if(seriesType === 'radar') {
      base.color.forEach((c) => {
        const color = {
          type: 'radial',
          x: 0.5,
          y: 0.5,
          r: 0.5,
          colorStops: [...c],
        };
        colors.push(color);
      })
    } else {
      base.color.forEach((c) => {
        const color = {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [...c],
        };
        colors.push(color);
      });
    }
  }
  // 仅不透明
  else {
    base.color.forEach((v) => {
      if(base.opacity !==1) {
        let color = hexToRgba(v, base.opacity);
        colors.push(color);
      } else {
        colors.push(v);
      }
    });
  }
  return colors;
}

function hexToRgba(hexColor, opacity) {
  const hex = hexColor.replace('#', '');
  const r = parseInt(hex.substring(0, 2), 16);
  const g = parseInt(hex.substring(2, 4), 16);
  const b = parseInt(hex.substring(4, 6), 16);
  return `rgba(${r}, ${g}, ${b}, ${opacity})`;
}

/**
 * 将数据集、样式、数据合并为 options
 * @param { Object } dataSet 数据集设置
 * @param { Object } chartsStyle 图表样式设置
 * @param { Object } eData 图表数据
 * @return { Object } echarts 配置
 */
export function getOptions(dataSet, chartsStyle, eData) {
  let hasAttrs = typeMap[chartsStyle.type];
  let options = {};
  // 处理系列
  let series = [];
  // 两个维度处理
  if (eData.legend && eData.legend.length) {
    eData.seriesData.forEach((v) => {
      const seriesItem = {
        type: echartsTypeMap[chartsStyle.type],
        name: v.name,
        data: v.data || [],
      };
      const labelKey = Object.keys(chartsStyle.label)[0];
      const label = _.cloneDeep(chartsStyle.label[labelKey]);
      const formatter = _.cloneDeep(chartsStyle.label[labelKey].formatter);
      label.formatter = seriesLabelFormatter(formatter);

      // 属性设置
      setSeriesAttr(chartsStyle.type, chartsStyle.base, seriesItem);
      if(label.show) {
        seriesItem.label = label;
      }
      series.push(seriesItem);
    });
  }
  // 单维度处理
  else {
    // 常规用法
    series = getSeriesOptions(dataSet.quota, chartsStyle, eData);

    // 右值轴
    if (dataSet.rightQuota && dataSet.rightQuota.length) {
      let mulYAxis = getSeriesOptions(
        dataSet.rightQuota,
        chartsStyle,
        eData,
        false
      );
      series = [...series, ...mulYAxis];
    }
  }

  options['series'] = series;

  hasAttrs.forEach((v) => {
    if (v === 'base') {
      let base = _.cloneDeep(chartsStyle[v]);
      base.color = dealWithBaseColor(base, chartsStyle.type);
      options[v] = base;
    }

    if (['title', 'legend', 'radar', 'xAxis', 'dataZoom', 'toolbox'].includes(v)) {
      options[v] = _.cloneDeep(chartsStyle[v]);
    }

    // 提示
    if (v === 'tooltip') {
      const tooltip = _.cloneDeep(chartsStyle[v]);
      tooltip.formatter = toolTipFormatter(tooltip.formatter, eData);
      options[v] = tooltip;
    }

    // 指标轴
    if (v === 'yAxis' && chartsStyle[v]?.show) {
      const yAxis = _.cloneDeep(chartsStyle[v]);
      delete yAxis.autoSplit;
      if (chartsStyle[v].autoSplit) {
        delete yAxis.min;
        delete yAxis.max;
        delete yAxis.splitNumber;
      }
      const formatter = JSON.parse(JSON.stringify(yAxis.axisLabel.formatter));
      const formatRes = yAxisLabelFormatter(formatter);
      yAxis.axisLabel.formatter = formatRes;
      options[v] = yAxis;
    }

    // 双y
    if (v === '2y') {
      const mulYAxis = _.cloneDeep(chartsStyle[v]);
      mulYAxis.forEach((yAxis, index) => {
        delete yAxis.autoSplit;
        if (chartsStyle[v][index].autoSplit) {
          delete yAxis.min;
          delete yAxis.max;
        }
        yAxis.alignTicks = true;
        const formatter = JSON.parse(JSON.stringify(yAxis.axisLabel.formatter));
        const formatRes = yAxisLabelFormatter(formatter);
        yAxis.axisLabel.formatter = formatRes;
      });
      options['yAxis'] = mulYAxis;
    }
  });
  return options;
}

/**
 * 事件抛出数据格式化
 * @param { Object } e echarts 事件对象
 * @param { Object } dataSet 数据集
 * @param { Object } dictMap 枚举集
 * @param { Object } eData 数据
 */
export function formatterExportData(e, dataSet, dictMap, eData) {
  const { dimension, quota } = dataSet;
  const { name, seriesName, value } = e;
  const self = {};

  if (dimension.length === 2) {
    const firstDimensionKey = dimension[0].value;
    const secondDimensionKey = dimension[1].value;
    const quotaKey = quota[0].value;

    self[firstDimensionKey] = name;
    self[secondDimensionKey] = seriesName;
    self[quotaKey] = value;

    dimension.forEach((d, index) => {
      const dict = dictMap[d.value];
      if (dict) {
        for (const key in dict) {
          let n = index === 0 ? name : seriesName;
          if (dict[key] === n) {
            self[d.value] = key;
            break;
          }
        }
      }
    });
  } else {
    const { dimension, quota } = dataSet;
    const { name, seriesIndex, seriesName, value } = e;
    const firstDimensionKey = dimension[0].value;

    // 雷达图特殊处理
    if (e.seriesType === 'radar') {
      let dict = dictMap[firstDimensionKey];
      let arr = [];
      if (dict) {
        for (const key in dict) {
          arr.push(key);
        }
        self[firstDimensionKey] = arr;
      } else {
        arr = eData.dimension.map((v) => v.name);
        self[firstDimensionKey] = arr;
      }

      let firstQuotaKey = quota[0].value;
      self[firstQuotaKey] = e.data.value;
    } else {
      self[firstDimensionKey] = name;
      // 枚举反查
      dimension.forEach((d, index) => {
        const dict = dictMap[d.value];
        if (dict) {
          for (const key in dict) {
            let n = index === 0 ? name : seriesName;
            if (dict[key] === n) {
              self[d.value] = key;
              break;
            }
          }
        }
      });

      // 指标
      quota.forEach((q, index) => {
        if (seriesIndex === index) {
          self[q.value] = seriesName;
        }
      });
    }
  }
  return self;
}
