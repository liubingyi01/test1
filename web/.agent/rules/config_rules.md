# 前端项目配置规则说明

> 版本：v1.0 | 最后更新：2026-04-16

## 配置文件概述
本项目配置文件位于 `src/config/` 目录下

## 一、主配置文件 (index.js)

### 1.1 基础配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `title` | String | `'booway-admin-element-pro'` | 页面标题，显示在浏览器标签页 |
| `routerMode` | String | `'hash'` | 路由模式，可选值：`'history'` 或 `'hash'` |
| `keepAliveMaxNum` | Number | `20` | 缓存路由的最大数量 |
| `storage` | String | `'localStorage'` | 框架缓存存储位置，可选值：`'localStorage'` 或 `'sessionStorage'` |

```javascript
export const title = 'booway-admin-element-pro';
export const routerMode = 'hash';
export const keepAliveMaxNum = 20;
export const storage = 'localStorage';
```

---

### 1.2 布局与主题配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `layout` | String | `'Top'` | 默认布局模式，可选值：`'Top'`(顶部)、`'Column'`(综合)、`'Left'`(左右) |
| `themeName` | String | `'blue-black'` | 默认主题，可选值：`'blue-black'`、`'gw-greenWhite'`、`'green-white'`、`'green-black'`、`'blue-white'`、`'ocean'`、`'default'` |
| `showThemeSetting` | Boolean | `true` | 是否显示主题选择器 |
| `showFullScreen` | Boolean | `true` | 是否显示全屏按钮 |
| `showRefresh` | Boolean | `true` | 是否显示刷新按钮 |
| `showProgressBar` | Boolean | `true` | 是否开启顶部进度条 |

```javascript
export const layout = "Top";
export const themeName = "blue-black";
export const showThemeSetting = true;
export const showFullScreen = true;
export const showRefresh = true;
export const showProgressBar = true;
```

---

### 1.3 标签页配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `showTabs` | Boolean | `true` | 是否开启标签页 |
| `showTabsIcon` | Boolean | `true` | 是否展示标签图标 |
| `tabsBarStyle` | String | `'card'` | 卡片风格 |
| `columnStyle` | String | `'vertical'` | 分栏状态下的风格 |

```javascript
export const showTabs = true;
export const showTabsIcon = true;
export const tabsBarStyle = 'card';
export const columnStyle = 'vertical';
```

---

### 1.4 面包屑配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `bread` | Boolean | `true` | 是否展示面包屑导航 |

```javascript
export const bread = true;
```

---

### 1.5 加密配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `sys_req_encryption` | Boolean | `false` | 数据请求是否国密加密 |
| `sys_resp_encryption` | Boolean | `false` | 数据返回是否解密 |
| `encryption_Level` | String | `'cbc'` | 加密方式，可选值：`'aes'`(国密4)、`'rsa'`(国密2)、`'cbc'`(CBC加密) |
| `sk` | String | `'04798A3...'` | 登录加密密钥（生产环境需更换） |
| `pubk` | String | `'04AF2B7...'` | Office加密密钥（生产环境需更换） |
| `whiteUrlPath` | Array | `[]` | 开启加密后忽略加密的请求路径 |

```javascript
export const sys_req_encryption = false;
export const sys_resp_encryption = false;
export const encryption_Level = 'cbc';
export const sk = '04798A321381B6886C04F8CCAE60691D...';
export const pubk = "04AF2B706AC0128C4E528E25B4554CADA...";
export const whiteUrlPath = [];
```

---

### 1.6 请求配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `apis` | String | `'/api'` | 服务端请求地址 |
| `request.tokenName` | String | `'bwTicket'` | 自动携带 token 的字段名 |
| `whiteRoute` | Array | `['/', '/updatePwd', ...]` | 路由白名单，token不存在时也可访问的页面 |

```javascript
export const apis = process.env.VUE_APP_URL || process.env.NODE_ENV === "production" ? "/api" : "/api";

export const request = {
  tokenName: 'bwTicket',
};

export const whiteRoute = ['/', '/updatePwd', '/change', '/staticPdf', '/onlyOfficePreview'];
```

---

### 1.7 系统配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `sysCode` | String | `'10'` | 登录时的系统编码 |
| `safetyEvaluation` | Boolean | `false` | 是否开启安评 |
| `storageKey` | Array | `['bwToken', 'bwUpdatePwd', ...]` | 博微本地缓存中的 key 值列表 |
| `systemLogWarning` | Boolean | `true` | 是否开启系统日志高风险预警 |

```javascript
export const sysCode = '10';
export const safetyEvaluation = false;
export const storageKey = ['bwToken','bwUpdatePwd','bwMenuList','bwUser', 'bwTheme'];
export const systemLogWarning = true;
```

---

### 1.8 登录配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `iscRoleSelect` | Boolean | `true` | 是否开启 ISC 角色选择弹窗（应对 ISC 一个用户多个角色的身份） |
| `hasRandCode` | Boolean | `false` | 是否开启登录验证码功能 |
| `disableConsole` | Boolean | `false` | 是否开启禁用打开浏览器控制台 |

```javascript
export const iscRoleSelect = true;
export const hasRandCode = false;
export const disableConsole = false;
```

---

### 1.9 文件上传配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `uploadType` | String | `'localUpload'` | 上传模式，可选值：`'localUpload'`(本地)、`'aliUpload'`(阿里云)、`'obsUpload'`(华为云)、`'minioUpload'`(MinIO)、`'uploadFolder'`(文件夹上传) |
| `uploadUrl` | String | `'/api/sys/att/'` | 分片上传地址 |
| `timeOut` | Number | `900000` | 文件上传超时时间（毫秒） |
| `fastDfs` | Boolean | `false` | 本地上传是否开启 FastDFS 服务 |
| `showUploadPreview` | Boolean | `false` | 全局上传组件是否显示预览按钮 |
| `chunkSize` | Number | `2097152` | 默认文件分片大小（2MB） |
| `viewType` | String | `'onlyOffice'` | 预览文件组件，可选值：`'kkFile'`、`'dop'`、`'pageOffice'`、`'onlyOffice'` |

```javascript
export const viewType = "onlyOffice";
export const uploadType = "localUpload";
export const uploadUrl = `${apis}/sys/att/`;
export const timeOut = 900000;
export const fastDfs = false;
export const showUploadPreview = false;
export const chunkSize = 2 * 1024 * 1024;
```

---

### 1.10 云存储配置 (uploader)

#### 阿里云 OSS 配置

| 配置项 | 默认值 | 说明 |
| :--- | :--- | :--- |
| `oss.optionUrl` | `'/sys/att/ossOption'` | 获取 OSS 临时 KeyToken 接口 |
| `oss.saveFile` | `'/pjdj/upload/savaFileInfo'` | 保存附件信息接口 |
| `oss.getFileById` | `'/pjdj/upload/findOne'` | 根据附件 ID 获取附件信息接口 |
| `oss.getList` | `'/pjdj/upload/list'` | 根据 mainId/mainType 获取附件列表接口 |
| `oss.removeFile` | `'/pjdj/upload/deletFileInfo'` | 根据附件 ID 删除附件接口 |

#### 华为云 OBS 配置

| 配置项 | 默认值 | 说明 |
| :--- | :--- | :--- |
| `obs.optionUrl` | `''` | 获取 OBS 临时凭证接口 |
| `obs.requestSuccessUrl` | `''` | 上传成功回调接口 |
| `obs.showListUrl` | `''` | 获取文件列表接口 |
| `obs.aliUploadUrl` | `''` | 上传地址 |
| `obs.removeUrl` | `''` | 删除文件接口 |

#### MinIO 配置

| 配置项 | 默认值 | 说明 |
| :--- | :--- | :--- |
| `minio.optionUrl` | `'/sys/att/getMinioPostPolicy'` | 获取 MinIO 临时 KeyToken 接口 |
| `minio.requestSuccessUrl` | `'/sys/att/saveUploadMinioFileInfo'` | 保存上传文件信息接口 |
| `minio.showListUrl` | `'/sys/att/list.do'` | 获取文件列表接口 |
| `minio.uploadUrl` | `'/sys/att/downloadMinioFile'` | 下载文件接口 |
| `minio.removeUrl` | `'/sys/att/delete.do'` | 删除文件接口 |

```javascript
export const uploader = {
  oss: {
    optionUrl: '/sys/att/ossOption',
    saveFile: '/pjdj/upload/savaFileInfo',
    getFileById: '/pjdj/upload/findOne',
    getList: '/pjdj/upload/list',
    removeFile: '/pjdj/upload/deletFileInfo',
  },
  obs: {
    optionUrl: '',
    requestSuccessUrl: '',
    showListUrl: '',
    aliUploadUrl: '',
    removeUrl: '',
  },
  minio: {
    optionUrl: '/sys/att/getMinioPostPolicy',
    requestSuccessUrl: '/sys/att/saveUploadMinioFileInfo',
    showListUrl: '/sys/att/list.do',
    uploadUrl: '/sys/att/downloadMinioFile',
    removeUrl: '/sys/att/delete.do',
  }
};
```

---

### 1.11 微前端配置

| 配置项 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `showQiankunLayout` | Boolean | `true` | 是否需要在 qiankun 环境下隐藏布局直接展示内容 |

```javascript
export const showQiankunLayout = true;
```

---

## 五、配置修改指南

### 5.1 修改配置步骤

1. 打开 `src/config/index.js` 文件
2. 找到需要修改的配置项
3. 修改对应的值
4. 保存文件并重新启动项目

### 5.2 注意事项

- 修改加密密钥（`sk`、`pubk`）时，需确保与后端配置一致
- 修改 `uploadType` 时，需确保对应的云存储配置正确
- 生产环境部署前，务必检查 `apis`、`sysCode` 等配置项
- 主题和布局配置修改后，用户可能在本地存储中有缓存，需清除浏览器缓存

### 5.3 环境变量

项目支持通过环境变量配置请求地址：

| 环境变量 | 说明 |
| :--- | :--- |
| `VUE_APP_URL` | 服务端请求地址 |
| `NODE_ENV` | 运行环境（development/production） |

---

## 六、配置项速查表

| 分类 | 配置项 | 说明 |
| :--- | :--- | :--- |
| **基础** | `title` | 页面标题 |
| **基础** | `routerMode` | 路由模式 |
| **基础** | `storage` | 缓存存储位置 |
| **布局** | `layout` | 布局模式 |
| **布局** | `themeName` | 主题名称 |
| **布局** | `showTabs` | 是否显示标签页 |
| **布局** | `bread` | 是否显示面包屑 |
| **加密** | `sys_req_encryption` | 请求加密开关 |
| **加密** | `encryption_Level` | 加密方式 |
| **请求** | `apis` | 服务端地址 |
| **请求** | `request.tokenName` | Token 字段名 |
| **上传** | `uploadType` | 上传模式 |
| **上传** | `viewType` | 预览组件类型 |
| **登录** | `sysCode` | 系统编码 |
| **登录** | `hasRandCode` | 验证码开关 |
