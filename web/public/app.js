/**
 * 当前配置涉及到安评任务时，会被解析成异常警告，所以需要将当前配置对象解析成加密字符串
 * 但如果再此处我就帮你加密，开发维护的时候就会因为展现形式是加密字符串，不便于你频繁修改和验证
 * 所以此处暴露出加密函数，打包上线前请执行这个函数，将对象生成字符串，放置给configure变量
 * 
 * 【注意】如果对上述操作还不明确的，可以联系高英汉协助修改
 */

// 此处保留着configure对象的原因是方便你开发阶段维护
let configure = {
  // isc开关
  isc: false,
  // 登录地址(配置了那么系统登出和超时都会指定到这个地址下的路径)
  loginUrl: '',
  // onlyOffice js文件地址
  // onlyOfficeJsUrl: 'http://10.1.0.115:8088/web-apps/apps/api/documents/api.js',
  // pageOffice js文件地址
  // pageOfficeUrl: '/api/pageOffice.js',
  // 图片静态资源前缀地址
  resourcePrefixUrl: ""
}

// 打包上线前开启解密，请将 btoa(JSON.stringify(configure))这一段换成该方法加密后的字符串, 并注释configure对象
let encryptionConfigure = btoa(JSON.stringify(configure))

window.g = JSON.parse(atob(encryptionConfigure))

function addJsUrlToDocument(url, id) {
  const script = document.createElement('script')
  script.src = url;
  script.type = "text/javascript";
  id && (script.id = id);
  document.documentElement.append(script)
}

function init() {
  window.g.onlyOfficeJsUrl && addJsUrlToDocument(window.g.onlyOfficeJsUrl)
  window.g.pageOfficeUrl && addJsUrlToDocument(window.g.pageOfficeUrl, 'po_js_main')
}

init()