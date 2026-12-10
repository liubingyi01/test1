
// 页面的标题 浏览器的标题
export const title = 'booway-admin-element-pro';

// 路由模式，可选值为 history 或 hash
export const routerMode = 'hash';

// 缓存路由的最大数量
export const keepAliveMaxNum = 20;

// 框架缓存存储位置localStorage sessionStorage
export const storage = 'localStorage';

// 开启加密后的以下请求忽略加密
export const whiteUrlPath = [];

// 默认布局 Top顶部, Column综合, Left左右
export const layout = "Top";

// 默认主题 'blue-black' 'gw-greenWhite' 'green-white'
export const themeName = "blue-black";

// 是否显示主题选择器
export const showThemeSetting = true;

// 是否显示全屏按钮
export const showFullScreen = true;

// 是否显示刷新按钮
export const showRefresh = true;

// 是否开启标签
export const showTabs = true;

// 分栏状态下得分栏风格
export const columnStyle = 'vertical'

// 是否展示标签图标
export const showTabsIcon = true

// 卡片风格
export const tabsBarStyle = 'card'

// 是否展示面包屑
export const bread = true

// 是否开启顶部进度条
export const showProgressBar = true

// 登录时的系统编码
export const sysCode = '10'

// 对于数据请求是否国密加密(true表示打开，false表示关闭)
export const sys_req_encryption = false

// 对于数据返回是否解密(true表示打开，false表示关闭)
export const sys_resp_encryption = false

//加密方式，aes：国密4(3,4)弱 ,rsa:国密2（2，3）高 cbc: cbc加密
export const encryption_Level = 'cbc'

// 登陆的加密密钥
// 注意：必须与后端 bwapp.sys.password.priKey 严格配对，否则 loginName/passWord
// 加密后后端 SM2 解密失败，登录接口会返回“账号密码错误！”
// 后端私钥（sysManage/bwopt/booway/sysManage/application.yml）：
//   15E99B44A57CBE3F819F9EBD75CC1C45068A75179196838DFF2B4A68F1043A02
export const sk = '0480373CA35A7974DE17EBC54B8198938C1BAE84EA2E31E4D1A60392373AF832E5300E1A64D1A13D866910CBFCF090B699CCF51A3688DBE1C210E37F56A838C186'
// office的加密密钥
export const pubk = "04AF2B706AC0128C4E528E25B4554CADA2692C1AFF47EAE08EB169C56B3E69B0CA200F30857351124C95F803DF0D831636F8FB826D2D618A9FCE1C4FA593720593"
//自定义请求头字段key值
export const request = {
  tokenName: 'bwTicket', //自动携带 token 的字段名。
}

// 是否开启安评
export const safetyEvaluation = false

// 服务端请求地址
export const apis = process.env.VUE_APP_URL

// 路由白名单当token不存在时也能跳转进入的页面路由
export const whiteRoute = ['/', '/updatePwd', '/change', '/staticPdf', '/onlyOfficePreview'];

// 博微本地缓存中的key值
export const storageKey = ['bwToken','bwUpdatePwd','bwMenuList','bwUser', 'bwTheme']

// 预览文件配置
export const viewType = "onlyOffice"  //kkFile dop pageOffice onlyOffice预览组件切换

// 设置上传模式（localUpload本地,aliUpload阿里云上传,obsUpload华为云上传, minioUpload上传, uploadFolder文件夹上传）
export const uploadType = "localUpload"

// 分片上传地址
export const uploadUrl = `${apis}/sys/att/`;

// 文件上传超时时间S
export const timeOut = 900000;

// 本地上传开启fast dfs服务
export const fastDfs = false

// 是否全局的上传组件出现预览按钮
export const showUploadPreview = false

// 默认文件分片大小 
export const chunkSize = 2 * 1024 * 1024;

// 是否需要在qiankun环境下隐藏布局直接展示内容
export const showQiankunLayout = true

// 是否开启isc角色选择弹窗（应对isc一个用户多个角色的身份）
export const iscRoleSelect = true

// 是否开启登录验证码功能
export const hasRandCode = false

// 是否开启禁用打开浏览器控制台
export const disableConsole = false

// 是否开启系统日志高风险预警
export const systemLogWarning = false

// 获取表格动态接口地址（展示类）
export const asyncTbHeadUrl = '/sys/dyncTbHead/getFields.do'

// 获取表格全量配置接口地址 （选择类）
export const asyncTbAllHeadUrl = '/sys/dyncTbHead/config.do'

// 保存表格动态接口地址
export const saveTbHeadUrl = "/sys/dyncTbHead/configSave.do"

// 文件上传（阿里云， 华为云）配置项
export const uploader = {
  oss:{
    optionUrl: '/sys/att/ossOption', //'http://10.1.16.108:7001/oss/sts', //获取OSS临时KeyToken接口
    saveFile: '/pjdj/upload/savaFileInfo', // 保存附件信息
    getFileById: '/pjdj/upload/findOne', //根据附件ID获取附件信息
    getList: '/pjdj/upload/list',  //根据mainId  mainType获取附件列表
    removeFile: '/pjdj/upload/deletFileInfo',  // 根据附件ID删除附件
  },
  obs: {
    optionUrl: '',
    requestSuccessUrl: '',
    showListUrl: '',
    aliUploadUrl: '',
    removeUrl: '',
  },
  minio: {
    optionUrl: '/sys/att/getMinioPostPolicy', //获取minio临时KeyToken接口
    requestSuccessUrl: '/sys/att/saveUploadMinioFileInfo',
    showListUrl: '/sys/att/list.do',
    uploadUrl: '/sys/att/downloadMinioFile',
    removeUrl: '/sys/att/delete.do',
  }
}