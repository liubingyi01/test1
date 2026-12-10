# 前端路由配置规则说明

> 版本：v1.0 | 最后更新：2026-04-16

## 目录

- [一、路由基础配置](#一路由基础配置)
- [二、路由分类](#二路由分类)
- [三、路由模式](#三路由模式)
- [四、路由约束规则](#四路由约束规则)
- [五、Meta 配置说明](#五meta-配置说明)
- [六、布局组件配置](#六布局组件配置)
- [七、路由导航规范](#七路由导航规范)
- [八、路由守卫规范](#八路由守卫规范)
- [九、路由懒加载规范](#九路由懒加载规范)
- [十、常见问题与最佳实践](#十常见问题与最佳实践)

---

## 一、路由基础配置

### 1.1 基础配置示例

```javascript
{
  path: '/',
  name: 'home',
  component: () => import('@/views/home/index.vue'),
  meta: {
    title: '首页',
    icon: 'home'
  }
}
```

### 1.2 配置项说明

| 配置项 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| `path` | String | 是 | 路由路径，必须以 `/` 开头 |
| `name` | String | 是 | 路由名称，全局唯一 |
| `component` | Function | 是 | 路由组件，使用懒加载方式 |
| `meta` | Object | 否 | 路由元信息 |
| `children` | Array | 否 | 子路由配置 |
| `redirect` | String | 否 | 重定向路径 |
| `alias` | String/Array | 否 | 路由别名 |

---

## 二、路由分类

### 2.1 动态路由

**路径**：`src/router/asyncRoutes`

动态路由根据用户权限动态加载，适用于需要权限控制的页面。

```javascript
// src/router/asyncRoutes/el.js
export default [
  {
    path: '/system',
    component: () => import('@/components/layouts/index.vue'),
    meta: { title: '系统管理', icon: 'setting', code: 'system' },
    children: [
      {
        path: '/system/user',
        name: 'systemUser',
        component: () => import('@/views/system/user/index.vue'),
        meta: { title: '用户管理', code: 'system:user:list' }
      }
    ]
  }
]
```

### 2.2 静态路由

**路径**：`src/router/constantRoutes`

静态路由在项目启动时加载，不需要权限控制。

**配置白名单**（`src/config/index.js`）：

```javascript
export const whiteRoute = ['/', '/login', '/404', '/403'];
```

---

## 三、路由模式

### 3.1 带父子级路由

适用于有层级关系的菜单结构：

```javascript
{
  path: '/system',
  name: 'system',
  component: () => import('@/components/layouts/index.vue'),
  meta: {
    title: '系统管理',
    icon: 'setting'
  },
  children: [
    {
      path: '/system/user',
      name: 'systemUser',
      component: () => import('@/views/system/user/index.vue'),
      meta: {
        title: '用户管理',
        code: 'system:user:list'
      }
    },
    {
      path: '/system/role',
      name: 'systemRole',
      component: () => import('@/views/system/role/index.vue'),
      meta: {
        title: '角色管理',
        code: 'system:role:list'
      }
    }
  ]
}
```

### 3.2 不带父子级路由（统一鉴权）

适用于扁平化菜单结构，统一在 `src/router/asyncRoutes/el.js` 中配置：

```javascript
export default [
  {
    path: '/',
    component: () => import('@/components/layouts/index.vue'),
    meta: { title: '首页' },
    children: [
      {
        path: '/dashboard',
        name: 'dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '仪表盘', code: 'dashboard' }
      }
    ]
  }
]
```

### 3.3 模块化路由配置

在 `asyncRoutes` 目录下创建独立模块文件：

```
src/router/asyncRoutes/
├── index.js      # 统一导出
├── el.js         # 通用路由
├── system.js     # 系统管理模块
└── business.js   # 业务模块
```

**统一引入**（`asyncRoutes/index.js`）：

```javascript
import elRoutes from './el';
import systemRoutes from './system';
import businessRoutes from './business';

export default [
  ...elRoutes,
  ...systemRoutes,
  ...businessRoutes
];
```

---

## 四、路由约束规则

### 4.1 唯一性约束

| 约束项 | 要求 | 原因 |
| :--- | :--- | :--- |
| `meta.code` | 全局唯一 | 防止权限筛选错乱 |
| `path` | 全局唯一 | 重复会导致路由覆盖 |
| `name` | 全局唯一 | 重复会导致 keep-alive 缓存问题 |

### 4.2 路径规范

| 规范项 | 要求 | 示例 |
| :--- | :--- | :--- |
| **全路径** | 必须以 `/` 开头 | `/system/user` ✅ `system/user` ❌ |
| **层级关系** | 子路由 path 继承父路由 | 父 `/system`，子 `/system/user` |
| **命名规范** | 小驼峰命名 | `systemUserManage` |

### 4.3 重定向配置

```javascript
// 父路由重定向到默认子路由
{
  path: '/system',
  redirect: '/system/user',
  children: [...]
}

// 动态重定向
{
  path: '/redirect/:path',
  redirect: to => {
    return { path: to.params.path }
  }
}
```

---

## 五、Meta 配置说明

### 5.1 标准配置项

| 配置项 | 类型 | 说明 |
| :--- | :--- | :--- |
| `title` | String | 路由标题，用于面包屑和菜单显示 |
| `icon` | String | 路由图标，用于菜单显示 |
| `code` | String | 路由权限码，用于权限控制 |
| `keepAlive` | Boolean | 是否开启页面缓存，默认 `false` |
| `activeMenu` | String | 激活的菜单路径，用于高亮显示 |

### 5.2 配置示例

```javascript
meta: {
  title: '用户管理',
  icon: 'user',
  code: 'system:user:list',
  keepAlive: true,
  activeMenu: '/system',
  hidden: false,
  affix: false
}
```

### 5.3 个性化配置

允许根据业务需求添加自定义属性：

```javascript
meta: {
  title: '报表统计',
  code: 'report:statistics',
  customAttr: '自定义值'
}
```

---

## 六、布局组件配置

### 6.1 标准布局

```javascript
component: () => import('@/components/layouts/index.vue')
```

布局组件路径：`/src/components/layouts/index.vue`

子路由会显示主题和侧边栏。

### 6.2 全屏路由（无布局）

适用于登录页、大屏展示等不需要布局的页面：

```javascript
{
  path: '/login',
  name: 'login',
  component: () => import('@/views/login/index.vue'),
  meta: { title: '登录', hidden: true }
}
```

### 6.3 嵌套路由布局

```javascript
{
  path: '/system',
  component: () => import('@/components/layouts/index.vue'),
  children: [
    {
      path: '/system/user',
      component: () => import('@/views/system/user/index.vue')
    }
  ]
}
```

---

## 七、路由导航规范

### 7.1 编程式导航

**推荐方式**：

```javascript
// 使用 url 导航, 当不携带参数时 （推荐）
this.$router.push('/system/user');

// 带查询参数
this.$router.push({ 
  url: '/system/user',
  query: { keyword: 'test' } 
});
```

**不推荐方式**：

```javascript
// 使用 name 导航（不推荐，参数容易丢失）
this.$router.push({ name: 'systemUser' });
```

### 7.2 导航方法对比

| 方法 | 说明 | 使用场景 |
| :--- | :--- | :--- |
| `push` | 添加历史记录 | 正常跳转 |
| `replace` | 替换当前记录 | 登录后跳转、详情页返回 |
| `go` | 前进/后退 | 返回上一页 |
| `back` | 后退一步 | 返回操作 |

```javascript
// 替换当前路由
this.$router.replace({ url: '/system/user' });

// 返回上一页
this.$router.back();
this.$router.go(-1);
```

### 7.3 声明式导航

```html
<!-- 使用 name -->
<router-link :to="{ name: 'systemUser' }">用户管理</router-link>

<!-- 带参数 -->
<router-link :to="{ name: 'userDetail', params: { id: 1 } }">详情</router-link>
```

---

## 八、路由守卫规范

### 8.1 全局前置守卫

**路径**：`src/plugin/permission.js`

```javascript
router.beforeEach((to, from, next) => {
  // 1. 设置页面标题
  document.title = to.meta.title || '默认标题';
  
  // 2. 白名单路由直接放行
  if (whiteRoute.includes(to.path)) {
    return next();
  }
  
  // 3. 检查登录状态
  const token = getToken();
  if (!token) {
    return next({ name: 'login', query: { redirect: to.fullPath } });
  }
  
  // 4. 权限校验
  if (hasPermission(to.meta.code)) {
    next();
  } else {
    next({ name: '403' });
  }
});
```

### 8.2 全局后置守卫

```javascript
router.afterEach((to, from) => {
  // 关闭进度条
  NProgress.done();
  
  // 页面滚动到顶部
  window.scrollTo(0, 0);
});
```

### 8.3 路由独享守卫

```javascript
{
  path: '/admin',
  component: () => import('@/views/admin/index.vue'),
  beforeEnter: (to, from, next) => {
    if (isAdmin()) {
      next();
    } else {
      next({ name: '403' });
    }
  }
}
```

### 8.4 组件内守卫

```javascript
export default {
  beforeRouteEnter(to, from, next) {
    // 进入前调用，无法访问 this
    next(vm => {
      // 通过 vm 访问组件实例
    });
  },
  
  beforeRouteUpdate(to, from, next) {
    // 路由参数变化时调用
    this.fetchData();
    next();
  },
  
  beforeRouteLeave(to, from, next) {
    // 离开前调用，常用于表单确认
    if (this.hasUnsavedChanges) {
      if (confirm('有未保存的更改，确定离开？')) {
        next();
      } else {
        next(false);
      }
    } else {
      next();
    }
  }
};
```

---

## 九、路由懒加载规范

### 9.1 推荐写法

```javascript
// 标准懒加载
component: () => import('@/views/system/user/index.vue')

// 带 webpackChunkName 的懒加载（便于代码分割）
component: () => import(
  /* webpackChunkName: "system" */ 
  '@/views/system/user/index.vue'
)
```

### 9.2 分组打包策略

```javascript
// 将相关模块打包到同一 chunk
{
  path: '/system/user',
  component: () => import(
    /* webpackChunkName: "system" */
    '@/views/system/user/index.vue'
  )
},
{
  path: '/system/role',
  component: () => import(
    /* webpackChunkName: "system" */
    '@/views/system/role/index.vue'
  )
}
```

### 9.3 预加载策略

```javascript
// 鼠标悬停时预加载
const prefetchRoute = () => import('@/views/detail/index.vue');

// 在需要时使用
this.$router.push({ name: 'detail' });
```

---

## 十、常见问题与最佳实践

### 10.1 常见问题

| 问题 | 原因 | 解决方案 |
| :--- | :--- | :--- |
| 页面刷新后 404 | 路由模式配置问题 | history 模式需配置服务器 |
| 参数刷新丢失 | 使用 params 传参 | 改用 query 或 vuex 存储 |
| keep-alive 失效 | name 重复 | 确保 name 全局唯一 |
| 路由跳转无响应 | 路由守卫未调用 next | 检查守卫逻辑 |

### 10.2 最佳实践

1. **路由命名规范**
   - 使用语义化的 name，如 `systemUserList`、`systemUserDetail`
   - 避免使用数字或特殊字符

2. **权限控制**
   - 所有需要权限的页面必须配置 `meta.code`
   - code 命名遵循 `模块:资源:操作` 格式，如 `system:user:create`

3. **页面缓存**
   - 列表页开启 `keepAlive: true`
   - 详情页、表单页不开启缓存

4. **路由懒加载**
   - 所有路由组件必须使用懒加载
   - 相关模块使用相同的 `webpackChunkName`

5. **错误处理**
   ```javascript
   // 路由错误处理
   router.onError((error) => {
     console.error('路由错误:', error);
     // 跳转到错误页面
   });
   ```

### 10.3 路由配置模板

```javascript
/**
 * 系统管理路由模块
 * @description 包含用户、角色、菜单等管理页面
 */
export default [
  {
    path: '/system',
    name: 'system',
    component: () => import('@/components/layouts/index.vue'),
    redirect: '/system/user',
    meta: {
      title: '系统管理',
      icon: 'setting'
    },
    children: [
      {
        path: '/system/user',
        name: 'systemUser',
        component: () => import('@/views/system/user/index.vue'),
        meta: {
          title: '用户管理',
          icon: 'user',
          code: 'system:user:list',
          keepAlive: true
        }
      },
      {
        path: '/system/user/detail/:id',
        name: 'systemUserDetail',
        component: () => import('@/views/system/user/detail.vue'),
        meta: {
          title: '用户详情',
          code: 'system:user:detail',
          activeMenu: '/system/user',
          hidden: true
        }
      }
    ]
  }
];
```
