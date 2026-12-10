# bw-vue-admin-pro 框架使用文档

> 基于 Vue 2.6.11 + Element UI 2.15.6 构建的企业级管理系统框架

## 快速开始

### 常用命令
| 命令 | 说明 |
|------|------|
| `npm run serve` | 启动开发环境 |
| `npm run build` | 生产环境构建 |

### 项目启动前配置
1. **环境变量配置** - 根据环境修改对应的 `.env.*` 文件
2. **系统配置** - 修改 `src/config/index.js`，详见 [配置规则](./.agent/rules/config_rules.md)
3. **路由配置** - 在 `src/router/asyncRoutes/el.js` 添加路由

---

## 核心组件

### 组件列表
| 组件 | 用途 | 文档 |
|------|------|------|
| BwForm | 动态表单生成与验证 | [详细文档](./src/components/system/BwForm/README.md) |
| BwTable | 增强型数据表格 | [详细文档](./src/components/system/BwTable/README.md) |
| BwSearch | 搜索表单组件 | [详细文档](./src/components/system/BwSearch/README.md) |
| BwPopup | 弹窗对话框组件 | [详细文档](./src/components/system/BwPopup/README.md) |
| BwUpload | 文件上传组件 | [详细文档](./src/components/system/BwUpload/README.md) |
| BwEditor | 富文本编辑器 | [详细文档](./src/components/system/BwEditor/README.md) |

> 全部组件详细文档参见 [组件指南](./.agent/skills/bw-vue-framework-usage/references/components.md)

---

## 开发规范

### 代码规范
- [Eslint 代码风格规范](./.agent/rules/eslint_rules.md) - 基于 `.eslintrc.js` 的编码规范
- [前端开发规范](./.agent/rules/web_rules.md) - 命名、代码风格、业务开发规范
- [路由配置规范](./.agent/rules/router_rules.md) - 路由配置、守卫、懒加载规范

### 关键约束
| 约束项 | 要求 | 详细说明 |
|--------|------|----------|
| **文件拆分** | 单文件不超过 500 行 | [编码规范](./.agent/rules/eslint_rules.md) |
| **函数注释** | 每个方法必须有注释和入参说明 | [开发规范](./.agent/rules/web_rules.md) |
| **模块化** | 固定配置抽离为独立模块 | [编码规范](./.agent/rules/eslint_rules.md) |

### 代码风格速查
| 规范项 | 要求 |
|--------|------|
| 缩进 | 使用 2 空格 |
| 引号 | JS 使用单引号，HTML 属性使用双引号 |
| 分号 | 强制加分号 |
| 变量声明 | `const` 优先，`let` 次之，禁用 `var` |

---

## 页面开发

### 标准文件结构
```
src/views/模块名/
├── index.vue          # 主页面
└── custom.js          # 配置文件（searchCols、tableCols、formCols）
```

### API 文件结构
```
src/api/business/
└── 模块名.js          # 接口文件（add、update、delete、detail）
```

### 快速模板
参考示例代码：[src/views/example/demo_1/index.vue](./src/views/example/demo_1/index.vue)

标准页面模板：[页面模板指南](./.agent/skills/bw-vue-framework-usage/references/template.md)

### 权限配置提示
页面开发完成后，可使用 [web-permission-scanner](./.agent/skills/web-permission-scanner/SKILL.md) 技能包自动为页面按钮添加 `v-permission` 权限控制。

### 核心方法
```javascript
import { searchCols, tableCols, formCols } from './custom'
import { add, deleteItem, update, detail } from '@/api/business/模块名'
import templateVue from '@/mixins/template.vue'

export default {
  extends: templateVue,
  data() {
    return {
      searchCols,
      model: {},
      tableCols,
      where: {},
      formCols,
      modelPop: {},
      show: false,
      title: '新增弹窗'
    }
  },
  methods: {
    search(val) {
      this.where = val
      this.$refs.table.init()
    },
    async remove(val) {
      await this.$confirm('是否删除当前数据?', '提示信息')
      await deleteItem({ id: val.id })
      this.$message.success('删除成功')
      this.$refs.table.init(true)
    },
    add() {
      this.title = '新增弹窗'
      this.show = true
      this.modelPop = {}
    },
    async edit(val) {
      this.title = '编辑弹窗'
      const res = await detail({ id: val.id })
      this.show = true
      this.modelPop = res.data.item
    },
    async save() {
      await this.$refs.form.verify()
      if (this.modelPop.id) {
        await update(this.modelPop)
      } else {
        await add(this.modelPop)
      }
      this.show = false
      this.$message.success('提交成功')
      this.$refs.table.init(true)
    }
  },
  mounted() {
    this.$refs.table.init()
  }
}
```

---

## 常见问题

常见问题解决方案：[FAQ 文档](./.agent/skills/bw-vue-framework-usage/references/faq.md)

### 快速排查
| 问题 | 可能原因 | 解决方案 |
|------|----------|----------|
| 表单验证不工作 | 使用了 `rules` 而非 `required` | [文档](./.agent/skills/bw-vue-framework-usage/references/faq.md#问题1：表单验证不工作) |
| v-model:show 不工作 | Vue 2.0 不支持该语法 | 使用 `:show` + `@update:show` |
| 表格不刷新 | 未调用 `init()` 方法 | `this.$refs.bwTable.init(true)` |

---

## 配置指南

### 系统配置文件
**位置**: `src/config/index.js`

详细配置说明：[配置规则文档](./.agent/rules/config_rules.md)

### 配置分类
| 分类 | 说明 |
|------|------|
| **基础配置** | 标题、路由模式、存储方式 |
| **布局配置** | 布局模式、主题、标签页、面包屑 |
| **加密配置** | 国密加密方式、密钥、白名单 |
| **请求配置** | API 地址、Token、路由白名单 |
| **上传配置** | 上传类型、超时时间、云存储 |
| **微前端配置** | qiankun 环境配置 |

---

## 参考资源

### 官方文档
- [Vue 2.x 文档](https://cn.vuejs.org/v2/guide/)
- [Element UI 文档](https://element.eleme.cn/#/zh-CN)

### 项目内资源
- [配置规则合集](./.agent/rules/)
  - [config_rules.md](./.agent/rules/config_rules.md) - 系统配置
  - [eslint_rules.md](./.agent/rules/eslint_rules.md) - 代码规范
  - [router_rules.md](./.agent/rules/router_rules.md) - 路由规范
  - [web_rules.md](./.agent/rules/web_rules.md) - 开发规范

- [技能包资源](./.agent/skills/)
  - [bw-vue-framework-usage](./.agent/skills/bw-vue-framework-usage/SKILL.md) - 框架使用助手
    - [components.md](./.agent/skills/bw-vue-framework-usage/references/components.md) - 组件文档
    - [template.md](./.agent/skills/bw-vue-framework-usage/references/template.md) - 页面模板
    - [faq.md](./.agent/skills/bw-vue-framework-usage/references/faq.md) - 常见问题
  - [web-permission-scanner](./.agent/skills/web-permission-scanner/SKILL.md) - 权限扫描配置

---