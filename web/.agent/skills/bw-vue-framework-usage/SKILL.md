---
name: "bw-vue-framework-usage"
description: "提供bw-vue-admin-pro框架组件和模式的使用指南。当用户询问框架使用、组件实现、创建新页面、使用BwForm/BwTable/BwSearch/BwPopup等组件，或需要Vue 2 + Element UI开发帮助时调用此技能。"
---

# BW Vue 框架使用指南

本技能提供 bw-vue-admin-pro 框架的开发指导，基于 Vue 2.6.11 和 Element UI 2.15.6。

## 核心组件速查

| 组件 | 用途 | 关键属性 |
|------|------|----------|
| BwForm | 表单生成与验证 | cols, model, verify() |
| BwTable | 数据表格 | cols, url, data, init() |
| BwSearch | 搜索表单 | cols, model, search() |
| BwPopup | 弹窗对话框 | show, title, width |
| BwUpload | 文件上传 | type, mainId |
| BwBtn | 权限按钮 | permission |
| BwVirtual | 虚拟列表 | data, height, itemHeight |

详细组件文档见 [references/components.md](file:///e:/后期版本迭代框架/bw-admin-pro/bw-vue-svn/.trae/skills/bw-vue-framework-usage-zh/references/components.md)

## 页面结构模板

```vue
<template>
  <div class="page-container">
    <!-- 搜索区域 -->
    <div class="search-area">
      <bw-search :cols="searchCols" :model="searchModel" @search="handleSearch">
        <template #btns>
          <el-button type="primary" size="small" @click="handleAdd">新增</el-button>
        </template>
      </bw-search>
    </div>

    <!-- 表格区域 -->
    <div class="table-area">
      <bw-table :cols="tableCols" :url="apiUrl" :where="searchModel" ref="bwTable">
        <template #action="scope">
          <el-button size="small" @click="handleEdit(scope.row)">编辑</el-button>
        </template>
      </bw-table>
    </div>

    <!-- 弹窗 -->
    <bw-popup :show="showPopup" @update:show="val => showPopup = val" :title="popupTitle" @confirm="handleConfirm">
      <bw-form :cols="formCols" :model="formModel" ref="bwForm" />
    </bw-popup>
  </div>
</template>

<script>
export default {
  name: 'PageName',
  data() {
    return {
      searchModel: {},
      searchCols: [
        { prop: 'name', label: '名称', type: 'text' },
        { prop: 'status', label: '状态', type: 'select', select: [{ label: '启用', value: 1 }] }
      ],
      tableCols: [
        { prop: 'name', label: '名称' },
        { prop: 'action', label: '操作', type: 'custom' }
      ],
      apiUrl: '/api/data/list',
      showPopup: false,
      popupTitle: '新增',
      formModel: {},
      formCols: [
        { prop: 'name', label: '名称', type: 'text', required: true }
      ]
    }
  },
  methods: {
    handleSearch(model) {
      this.$refs.bwTable.init(true)
    },
    handleAdd() {
      this.formModel = {}
      this.popupTitle = '新增'
      this.showPopup = true
    },
    handleEdit(row) {
      this.formModel = { ...row }
      this.popupTitle = '编辑'
      this.showPopup = true
    },
    handleConfirm() {
      this.$refs.bwForm.verify((valid) => {
        if (valid) {
          // 保存逻辑
          this.showPopup = false
          this.$refs.bwTable.init()
        }
      })
    }
  }
}
</script>
```

详细模板和最佳实践见 [references/template.md](file:///e:/后期版本迭代框架/bw-admin-pro/bw-vue-svn/.trae/skills/bw-vue-framework-usage-zh/references/template.md)

## 常见问题速查

| 问题 | 解决方案 |
|------|----------|
| 表单验证不工作 | 使用 `required` 属性而非 `rules` |
| 自定义验证失败 | 在 `mounted()` 中绑定验证函数 |
| v-model:show 不工作 | 使用 `:show` + `@update:show` |
| 表格不刷新 | 调用 `this.$refs.bwTable.init()` |

更多问题解决方案见 [references/faq.md](file:///e:/后期版本迭代框架/bw-admin-pro/bw-vue-svn/.trae/skills/bw-vue-framework-usage-zh/references/faq.md)

## API 集成

```javascript
import request from '@/utils/request'

// GET
request({ url: '/api/data', method: 'get' }).then(res => {})

// POST
request({ url: '/api/data', method: 'post', data: formData }).then(res => {})
```

## 安全特性

- SM2 加密：请求/响应数据加密
- 防重放：时间戳、随机数、签名头
- 令牌认证：自动令牌附加
- 权限控制：基于角色的访问控制
