# 项目代码风格规范

> 本文档基于项目 `.eslintrc.js` 提取，所有 AI 代码生成工具、开发人员均须遵守此规范。

---

## 一、通用 JS 规则

### 缩进与换行
- 缩进：2 空格，switch-case 额外缩进 1 层
- 语句末尾必须加分号 `;`
- 文件末尾保留一个空行
- 行尾禁止多余空格
- 连续空行最多 1 行，文件末尾最多 1 行空行

### 引号
- 使用单引号 `'`，仅在包含单引号时用双引号转义
- 允许模板字符串 `` ` ``

### 逗号
- 末尾禁止尾逗号（trailing comma）
- 逗号后必须有一个空格

### 花括号与括号
- 对象花括号内部加空格：`{ key: value }`
- 数组方括号内部不加空格：`[1, 2, 3]`
- 圆括号内部不加空格：`fn(arg)`
- 花括号风格 1tbs：`} else {` 同行，允许单行 `if () { return }`

### 空格
- 代码块前加空格：`function () {}`、`if () {}`
- 关键字前后加空格：`if (x) {}`、`else {}`
- 冒号后加空格，冒号前不加：`{ key: value }`
- 箭头函数 `=>` 前后加空格
- 中缀运算符前后加空格：`a + b`
- 函数调用名与括号间不加空格：`fn()`
- 模板字符串花括号内不加空格：`` `${name}` ``
- rest/spread 与花括号间不加空格：`...args`
- 属性访问点号前不加空格：`obj.prop`
- switch 冒号后加空格，前不加：`case 1:`

### 运算符
- 运算符换行时放在行尾：`a +\n  b`
- yield/star 前后均加空格：`yield * iter`

---

## 二、Vue SFC 规则

### 模板
- 自闭合标签：HTML void 元素自闭合 `<br/>`，普通元素不自闭合，组件自闭合 `<MyComp/>`
- 单行标签最多 3 个属性，多行每行 1 个属性且首属性不与标签同行
- 多行标签闭合括号 `>` 另起一行，单行不换行
- 闭合括号前不加空格
- 属性等号前后不加空格：`:key="item"`
- 禁止属性间多余空格

### 脚本与样式
- `vue/html-indent` 和 `vue/script-indent` 已关闭（eslint-plugin-vue@6.x bug），请手动保持 2 空格缩进

---

## 三、项目架构约束

### 文件拆分
- 单文件代码不超过 500 行，超过必须拆分为模块按需引入
- 固定属性配置抽离为独立模块文件
- 主组件/根页面不超过 500 行

### 函数规范
- 每个函数必须有注释说明用途
- 每个函数必须标注入参类型与说明

### 性能与维护
- 避免不必要的内存泄漏（定时器/事件监听及时清除）
- 组件销毁时清理副作用

---

## 四、禁止事项

- 禁止使用 `var`，使用 `const` / `let`
- 禁止 `console.log`（生产环境 warn，开发环境 off）
- 禁止 `debugger`（生产环境 warn）
- 禁止尾逗号
- 禁止行尾空格

---

## 五、ESLint 忽略文件

以下文件/目录不参与 ESLint 检查，禁止修改：
- `node_modules/`
- `dist/`
- `src/components/system/BwUpload/minioUpload/minio.js`
- `src/components/system/BwUpload/obsUpload/esdk-obs-browserjs-without-polyfill-3.19.5.min.js`
- `src/assets/secret/SM.js`
- `src/plugin/`
