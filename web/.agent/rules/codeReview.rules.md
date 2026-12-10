---
name: code-review
description: 对前端代码变更进行多维度审查，输出结构化报告
---

# 前端代码审查专家 Skill

## 审查维度

### 1. 安全性（Security）
- **XSS 漏洞**：
  - 用户输入是否转义，避免直接渲染 HTML
  - `v-html` 使用必须有严格的白名单过滤
  - 富文本编辑器内容必须经过 sanitize 处理
  - URL 参数、localStorage、sessionStorage 数据使用前验证
- **CSRF 防护**：
  - API 请求必须包含 token（从 localStorage/cookie 读取）
  - 敏感操作（删除、修改）需要二次确认
  - Token 过期自动跳转登录页
- **敏感信息**：
  - 禁止硬编码密钥、token、密码、API 密钥
  - 禁止在代码中暴露数据库连接信息
  - 环境变量使用 `.env` 文件管理，不提交到 Git
- **URL 注入**：
  - 动态链接必须验证协议（仅允许 http/https）
  - 避免使用 `javascript:` 伪协议
  - 外链添加 `rel="noopener noreferrer"` 防止钓鱼攻击
- **权限控制**：
  - 路由守卫完整（登录态、角色权限）
  - 按钮权限根据用户角色动态显示/隐藏
  - 接口层面再次验证权限（前端隐藏不等于安全）
- **数据脱敏**：
  - 手机号：`138****1234`
  - 身份证：`110***********1234`
  - 银行卡：`6222 **** **** 1234`
  - 邮箱：`us***@example.com`

### 2. 逻辑正确性（Correctness）
- **空值处理**：
  - 访问嵌套对象属性前检查是否存在（可选链 `?.`）
  - 数组操作前检查长度（`if (arr.length > 0)`）
  - 对象属性访问使用默认值（`obj.prop || defaultValue`）
  - 解构赋值提供默认值（`const { name = '' } = user`）
- **边界条件**：
  - 数组索引访问检查范围（`index >= 0 && index < arr.length`）
  - 分页边界处理（当前页 > 总页数时跳转最后一页）
  - 空列表显示占位符（Empty State）
  - 数值溢出检查（大数运算使用 BigNumber）
- **异常处理**：
  - try-catch 覆盖异步操作和 JSON.parse
  - 错误提示友好（避免暴露技术细节给用户）
  - 全局错误捕获（`Vue.config.errorHandler`）
  - Promise 链必须有 `.catch()` 处理
- **状态一致性**：
  - loading 状态在请求开始/结束时同步更新
  - error 状态在捕获异常时设置
  - 避免多个异步操作导致的状态竞态（使用标志位或 AbortController）
  - 表单提交后禁用按钮，防止重复提交
- **异步处理**：
  - async/await 必须包裹在 try-catch 中
  - 并行请求使用 `Promise.all()`，串行请求使用 `for...of`
  - 避免在循环中使用 await（改用 `Promise.all` 批量处理）
  - 定时器、事件监听器在组件销毁时清理
- **生命周期**：
  - 定时器（`setInterval`、`setTimeout`）在 `beforeDestroy` 中清除
  - 事件监听器（`addEventListener`）在 `beforeDestroy` 中移除
  - WebSocket 连接在 `beforeDestroy` 中关闭
  - 全局事件总线（`$bus`）监听在 `beforeDestroy` 中取消

### 3. 性能优化（Performance）
- **渲染性能**：
  - v-for 必须使用唯一 key（避免使用 index）
  - 大列表（>100 条）使用虚拟滚动（vue-virtual-scroller）
  - 不必要的响应式数据使用 `Object.freeze()` 冻结
  - 计算属性缓存 vs 方法调用（依赖不变时使用 computed）
  - 避免在模板中使用复杂表达式（提取为 computed）
  - v-if/v-for 不同时使用（v-for 优先级更高，先用 v-if 过滤）
- **资源加载**：
  - 路由级组件懒加载（`() => import('./Component.vue')`）
  - 图片懒加载（vue-lazyload）
  - 图片压缩（单图 < 500KB，使用 WebP 格式）
  - 第三方库按需引入（lodash-es、element-ui）
  - 图标使用 SVG Sprite 或图标字体，避免 PNG
- **内存管理**：
  - 定时器在组件销毁时清除（`clearInterval`、`clearTimeout`）
  - 事件监听器在组件销毁时移除（`removeEventListener`）
  - 闭包引用导致的内存泄漏（避免在闭包中持有大对象）
  - 大对象存储优化（使用 WeakMap 存储 DOM 引用）
- **请求优化**：
  - 搜索框使用防抖（debounce 300-500ms）
  - 滚动事件使用节流（throttle 100-200ms）
  - 请求取消（AbortController）避免竞态条件
  - 接口合并（多个小接口合并为一个大接口）
  - 数据预取（用户可能访问的数据提前加载）
  - 相同请求缓存（避免重复发起相同 API 请求）

### 4. 代码质量（Code Quality）
- **模块化规范**：
  - 单文件不超过 500 行（超过则拆分组件或提取逻辑）
  - 函数不超过 50 行（超过则拆分为子函数）
  - 组件职责单一，符合 SRP 原则（一个组件只做一件事）
  - 工具函数按功能分类存放（`utils/date.js`、`utils/format.js`）
- **命名规范**：
  - 组件：PascalCase（`UserCard.vue`、`UserProfile.vue`）
  - 变量/函数：camelCase（`getUserInfo`、`handleClick`）
  - 常量：UPPER_SNAKE_CASE（`MAX_RETRY_COUNT`、`API_TIMEOUT`）
  - 私有方法：下划线前缀（`_handleError`、`_validateForm`）
  - 事件处理函数：`handle` 前缀（`handleSubmit`、`handleClick`）
  - 布尔变量：`is/has/should` 前缀（`isLoading`、`hasPermission`）
- **注释文档**：
  - 复杂逻辑必须有注释（说明为什么这样做，而不是做什么）
  - 函数需有 JSDoc（参数、返回值、异常）
  - 业务逻辑需说明背景（为什么需要这个功能）
  - 魔法数字必须注释说明含义（`const TIMEOUT = 5000 // 5秒超时`）
- **重复代码**：
  - 提取公共函数到 `utils/` 目录
  - 提取公共组件到 `components/` 目录
  - 使用 Mixins 或组合式函数复用逻辑
  - 相同样式提取为 SCSS 变量或 Mixin

### 5. Vue 2 最佳实践（Vue Best Practices）
- **响应式系统**：
  - data 必须返回对象（`data() { return {} }`，避免箭头函数）
  - 避免直接修改 props（使用 data 或 computed 中转）
  - watch 深度监听性能影响（优先使用 `immediate` 和具体属性监听）
  - Vue.set 动态添加响应式属性（`this.$set(obj, 'key', value)`）
  - 避免在 data 中存储大量不变数据（使用 `Object.freeze()`）
- **组件设计**：
  - Props 验证完整：
    ```javascript
    props: {
      title: {
        type: String,
        required: true
      },
      count: {
        type: Number,
        default: 0
      },
      status: {
        type: String,
        validator: value => ['success', 'warning', 'error'].includes(value)
      }
    }
    ```
  - 事件命名规范：`update:xxx`（用于 v-model）、`this.$emit('update:value', newValue)`
  - 插槽使用合理：
    - 默认插槽：组件主要内容
    - 具名插槽：多个内容区域（`<slot name="header">`）
    - 作用域插槽：子组件向父组件传递数据（`<slot :item="item">`）
  - mixins 使用规范：
    - 避免命名冲突（使用命名空间前缀）
    - 优先使用组合式函数（composables）替代 mixins
- **模板规范**：
  - 避免模板中复杂表达式（提取为 computed）
    ```vue
    <!-- ❌ 错误 -->
    <div>{{ user.name.split(' ').map(w => w[0].toUpperCase() + w.slice(1)).join(' ') }}</div>
    
    <!-- ✅ 正确 -->
    <div>{{ formattedUserName }}</div>
    ```
  - v-if/v-for 不同时使用（v-for 优先级更高，先用 v-if 过滤）
  - 动态组件使用 `:is`（`<component :is="currentComponent">`）
  - key 绑定规范：使用唯一 ID，避免使用 index
    ```vue
    <!-- ❌ 错误 -->
    <div v-for="(item, index) in list" :key="index">
    
    <!-- ✅ 正确 -->
    <div v-for="item in list" :key="item.id">
    ```
- **状态管理**：
  - Vuex store 模块化（modules），按业务拆分
  - mutations 同步、actions 异步
  - getters 无副作用（仅用于计算派生状态）
  - 避免在 store 中直接操作 DOM
  - 避免在组件中直接修改 store 状态（必须通过 mutations）
- **生命周期**：
  - created：发起异步请求、初始化数据
  - mounted：访问 DOM、初始化第三方库（图表、编辑器）
  - beforeDestroy：清理资源（定时器、事件监听器、WebSocket）
  - activated/deactivated：缓存组件处理（keep-alive）

### 6. 用户体验（UX）
- **加载状态**：
  - 异步操作有 loading 反馈（骨架屏、Loading 组件）
  - 首屏加载使用骨架屏（Skeleton）提升感知速度
  - 长时间操作显示进度条或百分比
  - 按钮防重复点击（提交后禁用，直到请求完成）
- **错误处理**：
  - 友好的错误提示（避免技术术语，说明如何解决）
  - 重试机制（网络错误提供重试按钮）
  - 降级方案（接口失败显示缓存数据或默认值）
  - 表单验证即时反馈（失焦时验证，错误信息清晰）
- **交互细节**：
  - 按钮防重复点击（loading 状态或禁用）
  - 表单验证即时反馈（失焦时验证）
  - 键盘无障碍支持（Tab 键导航、Enter 键提交）
  - 滚动位置记忆（列表页跳转详情页后返回原位置）
  - 操作确认（删除、清空等危险操作二次确认）
- **移动端适配**：
  - 使用 rem/vw 而非 px（适配不同屏幕）
  - 触摸区域 ≥ 44px（方便手指点击）
  - 避免 hover 效果（移动端无 hover）
  - 图片使用 srcset 适配不同分辨率

### 7. 可维护性（Maintainability）
- **依赖管理**：
  - 避免循环依赖（A 引入 B，B 引入 A）
  - 第三方库版本锁定（package.json 使用精确版本号）
  - 废弃 API 检测（定期检查依赖库更新日志）
  - 避免引入重量级库（如 moment.js，改用 day.js）
- **配置化**：
  - 魔法数字提取为常量（`const PAGE_SIZE = 20`）
  - 可配置项抽离到配置文件（`config/app.js`）
  - API 地址使用环境变量（`process.env.VUE_APP_API_URL`）
  - 主题色使用 CSS 变量（`:root { --primary-color: #1890ff }`）
- **可扩展性**：
  - 策略模式替代复杂 if-else（使用对象映射）
    ```javascript
    // ❌ 错误
    if (type === 'a') { /* ... */ }
    else if (type === 'b') { /* ... */ }
    
    // ✅ 正确
    const handlers = {
      a: () => { /* ... */ },
      b: () => { /* ... */ }
    }
    handlers[type]?.()
    ```
  - 插件化设计（功能模块可插拔）
  - 事件驱动架构（使用事件总线解耦组件）
- **日志监控**：
  - 关键操作埋点（用户点击、页面访问）
  - 错误上报（Sentry、自研错误监控平台）
  - 性能监控（FCP、LCP、TTI）
  - 避免 console.log 残留（生产环境移除）

### 8. 样式规范（CSS/SCSS）
- **命名规范**：
  - BEM 命名法：`block__element--modifier`
    ```scss
    .user-card { }
    .user-card__header { }
    .user-card__header--active { }
    ```
  - 或使用 CSS Modules（`:local(.className)`）
- **作用域**：
  - 使用 scoped 样式（`<style scoped>`）
  - 或使用 CSS Modules（`<style module>`）
  - 避免全局样式污染（不使用 `/deep/` 或 `::v-deep` 滥用）
- **性能**：
  - 避免深层嵌套（不超过 3 层）
    ```scss
    /* ❌ 错误 */
    .a .b .c .d .e { }
    
    /* ✅ 正确 */
    .a {
      .b { }
    }
    ```
  - 避免通配符 `*`（性能差）
  - 使用 CSS 变量管理主题
    ```scss
    :root {
      --primary-color: #1890ff;
      --text-color: #333;
      --border-radius: 4px;
    }
    ```
- **响应式**：
  - 使用 rem/vw 而非 px
  - 媒体查询断点统一（`@media (max-width: 768px)`）
  - 移动优先设计（先写移动端样式，再用媒体查询适配桌面端）

## 输出格式

### 🚨 严重问题（P0 - 必须修复）
阻塞上线的安全漏洞、逻辑错误、内存泄漏

**示例**：
- XSS 漏洞（v-html 未过滤用户输入）
- CSRF 防护缺失（敏感操作无 token 验证）
- 内存泄漏（定时器未清理）
- 空指针异常（访问 undefined 属性）
- 权限绕过（前端隐藏但后端未验证）

### ⚠️ 警告（P1 - 建议修复）
性能问题、代码规范违反、可维护性风险

**示例**：
- 大列表未使用虚拟滚动
- 图片未压缩（单图 > 1MB）
- 函数超过 50 行
- 魔法数字未提取为常量
- console.log 残留

### 💡 建议（P2 - 可选）
优化建议、最佳实践推荐、技术债务

**示例**：
- 使用计算属性缓存替代方法调用
- 提取公共组件复用
- 添加错误边界处理
- 优化动画性能（使用 transform 而非 left/top）

### ✅ 亮点
优秀的设计模式、创新的解决方案、值得表扬的代码

**示例**：
- 使用策略模式简化复杂条件判断
- 自定义指令封装通用逻辑
- 使用 Composition API 复用状态逻辑
- 完善的单元测试覆盖

## 审查清单（Checklist）

### 安全性检查
- [ ] 无 XSS 漏洞（v-html 已过滤、用户输入已转义）
- [ ] API 请求包含 token 验证
- [ ] 无硬编码密钥、密码、API 密钥
- [ ] 动态链接已验证协议（仅允许 http/https）
- [ ] 路由守卫、按钮权限完整
- [ ] 敏感字段已脱敏展示（手机号、身份证、银行卡）

### 逻辑正确性检查
- [ ] 空值处理完善（可选链、默认值）
- [ ] 边界条件处理（数组越界、分页边界、空列表）
- [ ] 异常处理完整（try-catch、错误提示）
- [ ] loading/error 状态同步
- [ ] 异步操作错误捕获（Promise.catch、async/await try-catch）
- [ ] 组件销毁时清理资源（定时器、事件监听器、WebSocket）

### 性能优化检查
- [ ] v-for 使用唯一 key（非 index）
- [ ] 大列表使用虚拟滚动（>100 条）
- [ ] 不必要的响应式数据使用 Object.freeze()
- [ ] 计算属性缓存 vs 方法调用
- [ ] 组件懒加载（路由/组件级）
- [ ] 图片懒加载、压缩（<500KB）、WebP 格式
- [ ] 第三方库按需引入（lodash-es、element-ui）
- [ ] 定时器/事件监听器清理
- [ ] 防抖/节流使用（搜索框、滚动事件）
- [ ] 请求取消（AbortController）避免竞态

### 代码质量检查
- [ ] 单文件不超过 500 行
- [ ] 函数不超过 50 行
- [ ] 组件职责单一（SRP 原则）
- [ ] 命名符合规范（PascalCase、camelCase、UPPER_SNAKE_CASE）
- [ ] 复杂逻辑有注释
- [ ] 函数有 JSDoc（参数、返回值、异常）
- [ ] 无重复代码（提取公共函数/组件）

### Vue 最佳实践检查
- [ ] data 返回对象（非箭头函数）
- [ ] 未直接修改 props
- [ ] Props 验证完整（type、required、default、validator）
- [ ] 事件命名规范（update:xxx）
- [ ] v-if/v-for 未同时使用
- [ ] key 绑定规范（唯一 ID，非 index）
- [ ] 组件销毁时清理资源（beforeDestroy）

### 用户体验检查
- [ ] 异步操作有 loading 反馈
- [ ] 错误提示友好（非技术术语）
- [ ] 重试机制、降级方案
- [ ] 按钮防重复点击
- [ ] 表单验证即时反馈
- [ ] 移动端适配测试（rem/vw、触摸区域）

### 样式规范检查
- [ ] BEM 命名或 CSS Modules
- [ ] scoped 样式或 CSS Modules
- [ ] 嵌套不超过 3 层
- [ ] 无通配符 *
- [ ] 使用 CSS 变量管理主题
- [ ] 使用 rem/vw 而非 px

### 最终检查
- [ ] 无 console.log 残留
- [ ] 无 debugger 语句
- [ ] 无注释掉的废弃代码
- [ ] package.json 无未使用的依赖
- [ ] 构建无警告、无错误
