import {
  Loading,
  Message
} from "element-ui";
import FileSaver from 'file-saver';
import store from '@/store';
import router from "@/router";
import {
  viewType
} from '@/config'
import {
  pageOfficePreview,
  kkFilePreview,
  dopPreview,
  onlyOfficePreview
} from './previewFile'


/**
 * @description 判断是否是json数据
 * @param value
 * @returns {boolean}
 */
export function isJson(value) {
  if (typeof value === 'string') {
    const obj = JSON.parse(value)
    return !!(typeof obj === 'object' && obj)
  }
  return false
}

/**
 * @description 判断是否为空
 * @param value
 * @returns {boolean}
 */
export function isNull(value) {
  return (
    value === null ||
    false ||
    value === '' ||
    value.trim() === '' ||
    value.toLocaleLowerCase().trim() === 'null'
  )
}

// 全局请求loading
let loading;
const startLoading = () => {
  loading = Loading.service({
    lock: true,
    text: '加载中……',
    background: 'rgba(0, 0, 0, 0.3)'
  })
}
const endLoading = () => {
  loading.close()
}

//那么 showFullScreenLoading() tryHideFullScreenLoading() 要干的事儿就是将同一时刻的请求合并。
//声明一个变量 needLoadingRequestCount，每次调用showFullScreenLoading方法 needLoadingRequestCount + 1。
//调用tryHideFullScreenLoading()方法，needLoadingRequestCount - 1。needLoadingRequestCount为 0 时，结束 loading。
let needLoadingRequestCount = 0
export const showFullScreenLoading = () => {
  if (needLoadingRequestCount === 0) {
    startLoading()
  }
  needLoadingRequestCount++
}

export const tryHideFullScreenLoading = () => {
  if (needLoadingRequestCount <= 0) return
  needLoadingRequestCount--
  if (needLoadingRequestCount === 0) {
    endLoading()
  }
}

// 生成任意小数位约束位的正则函数
export const filterNum = (val = '', num = 2) => {
  let decimalPointPos = -1;
  let regStr = `(^\\d*)(\\.?)(\\d{0,${num}})(\\d*)`;
  let regexp = new RegExp(regStr, 'g');
  val = val.replace(/[^0-9.]/g, '') // 去除其他字符

  val = val.replace(/\./g, (v, i) => { // 小数点限制不能开头 只能存在一个
    ++decimalPointPos;
    if (i === 0) return ''
    if (decimalPointPos <= 0) return '.'
    else return ''
  })

  val = val.replace(/([0]*)(\d+)/, "$2") // 不能多个0开头

  val = val.replace(regexp, '$1$2$3') // 位数限制

  return val
}

/**
 * 
 * @returns 16位随机字符串
 */
export const guid = () => {
  return 'xxxxxxxxxxxx4xxxyxxxxxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
    var r = Math.random() * 16 | 0,
      v = c == 'x' ? r : (r & 0x3 | 0x8);
    return v.toString(16);
  });
}

/**
 * 
 * @param {数组或者对象} data 
 * @returns 拷贝后的对象或者数组
 */
export const copy = (data) => {
  let result = Array.isArray(data) ? [] : {};
  return fn(data, result);

  function fn(data, result) {
    data && Object.keys(data).forEach(v => {
      if (Object.prototype.hasOwnProperty.call(data, v)) {
        let val = data[v];
        if (['Object', 'Array'].includes(Object.prototype.toString.call(val).slice(8, -1))) {
          result[v] = Array.isArray(val) ? [] : {}
          return fn(val, result[v])
        } else {
          result[v] = val
        }
      }
    })
    return result;
  }
}

/**
 * 
 * @param {按钮code码} code 
 * @returns boolean
 */
export const bwPermission = (code) => {
  let arr = store.getters['user/btnList'];
  let type = arr.find(v => v.code == code);
  return type
}

/**
 * 将数据切割成后端适应的数据
 *  */
export const getParamsIds = (nodes) => {
  var m = {};
  var mids;
  nodes.forEach((v) => {
    if (v.btn) {
      if (m[v.parentId] == null) {
        mids = v.parentId + '|' + v.id;
        m[v.parentId] = mids;
      } else {
        mids = m[v.parentId];
        if (mids.indexOf("|") < 0) {
          mids = mids + "|";
        } else {
          mids = mids + ",";
        }
        mids = mids + v.id;
        m[v.parentId] = mids;
      }
    } else {
      if (m[v.id] == null) {
        m[v.id] = v.id;
      }
    }
  })
  var params = [];
  for (let key in m) {
    params.push(m[key]);
  }
  return params;
}

// 格式化日期格式
// fmt: 'yyyy-MM-dd hh:mm:ss'    time: new Date(1554780164000)
export const formatDate = (fmt, time) => {
  const o = {
    'M+': time.getMonth() + 1, // 月份 4
    'd+': time.getDate(), // 日  9
    'h+': time.getHours(), // 小时 11
    'm+': time.getMinutes(), // 分 22
    's+': time.getSeconds(), // 秒 44
    'q+': Math.floor((time.getMonth() + 3) / 3), // 季度
    'S': time.getMilliseconds() // 毫秒
  };
  if (/(y+)/.test(fmt)) {
    // RegExp.$1是RegExp的一个属性,指的是与正则表达式匹配的第一个子匹配
    fmt = fmt.replace(RegExp.$1, (time.getFullYear() + '').substr(4 - RegExp.$1.length)); // 这是转换年
  }
  for (const k in o) {
    if (new RegExp('(' + k + ')').test(fmt)) {
      fmt = fmt.replace(RegExp.$1, (RegExp.$1.length === 1) ?
        (o[k]) : (('00' + o[k]).substr(('' + o[k]).length)));
      // o[k] 4 9 11 22 44
      // '00'+o[k] 004 009 0011 0022 0044
      // ..substr(('' + o[k]).length从o[k].length开始截取
    }
  }
  return fmt; // 2019-04-09 11:22:44
};

/**
 * 下载文件方法
 * @param {} res 
 */
export const asyncExport = (res, loading, fileName) => {
  var blob = new Blob([res.blob]);
  FileSaver.saveAs(blob, fileName || res.fileName);
  loading && loading.close();
}

/**
 * 全局请求出现一个弹窗提示
 */
let messageInstance = null;
export const resetMessage = (options) => {
  if (messageInstance) {
    messageInstance.close()
  }
  messageInstance = Message(options)
};
['error', 'success', 'info', 'warning'].forEach(type => {
  resetMessage[type] = options => {
    if (typeof options === 'string') {
      options = {
        message: options,
        dangerouslyUseHTMLString: true,
      }
    }
    options.type = type;
    return resetMessage(options);
  }
});

// 导出文件的遮罩层
export let loadingPop = (name) => {
  return Loading.service({
    lock: true,
    text: name || "正在导出内容中...",
    background: "rgba(0, 0, 0, 0.7)"
  });
};

// 退出登录清空缓存
export const logOut = () => {
  setTimeout(() => {
    store.dispatch('user/ResetAll');
    const loginUrl = window.g.loginUrl || process.env.VUE_APP_LOGIN_URL
    if (loginUrl) {
      window.location.href = loginUrl
    } else {
      router.push('/');
    }
  }, 1000)
}

// 全局预览函数
// pageOffice 预览方法
export const viewFile = (id, previewEnauble = '') => {
  if (["dop"].includes(viewType)) {
    dopPreview(id)
    return
  }


  if (["kkFile"].includes(viewType)) {
    kkFilePreview(id)
    return
  }

  if (['pageOffice'].includes(viewType)) {
    pageOfficePreview(id)
    return
  }

  if (['onlyOffice'].includes(viewType)) {
    onlyOfficePreview(id, previewEnauble)
    return
  }

  Message.error("请确认config.js文件中的viewType属性是否正确!");
}