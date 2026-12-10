# BwBtn 组件文档

## 1. 组件概述

BwBtn 是一个基于 Element UI 的按钮组件，支持权限控制功能，用于需要权限管理的按钮操作。

**主要功能**：
- 基于 Element UI 按钮的所有功能
- 权限控制
- 按钮状态管理
- 支持各种按钮类型和尺寸

**适用场景**：
- 需要权限控制的操作按钮
- 表单提交按钮
- 数据操作按钮
- 导航按钮

## 2. 组件属性

| 属性名 | 类型 | 默认值 | 说明 |
|-------|------|-------|------|
| `permission` | String | '' | 权限编码，用于权限控制 |
| `type` | String | '' | 按钮类型，可选值：'primary', 'success', 'warning', 'danger', 'info', 'text' |
| `size` | String | '' | 按钮尺寸，可选值：'large', 'medium', 'small', 'mini' |
| `plain` | Boolean | false | 是否为朴素按钮 |
| `round` | Boolean | false | 是否为圆角按钮 |
| `circle` | Boolean | false | 是否为圆形按钮 |
| `loading` | Boolean | false | 是否为加载状态 |
| `disabled` | Boolean | false | 是否禁用 |
| `icon` | String | '' | 按钮图标 |
| `native-type` | String | 'button' | 原生 button 标签的 type 属性 |
| `autofocus` | Boolean | false | 是否自动聚焦 |
| `tooltip` | String | '' | 按钮提示信息 |

## 3. 组件事件

| 事件名 | 参数 | 说明 |
|-------|------|------|
| `click` | event: Event | 点击按钮时触发 |

## 4. 插槽

| 插槽名 | 说明 | 作用域 |
|-------|------|--------|
| `default` | 按钮内容 | 无 |

## 5. 完整示例

### 5.1 基本用法

```vue
<template>
  <div>
    <bw-btn type="primary" @click="handleClick">
      主要按钮
    </bw-btn>
    <bw-btn type="success" @click="handleClick">
      成功按钮
    </bw-btn>
    <bw-btn type="warning" @click="handleClick">
      警告按钮
    </bw-btn>
    <bw-btn type="danger" @click="handleClick">
      危险按钮
    </bw-btn>
    <bw-btn type="info" @click="handleClick">
      信息按钮
    </bw-btn>
    <bw-btn type="text" @click="handleClick">
      文本按钮
    </bw-btn>
  </div>
</template>

<script>
export default {
  methods: {
    handleClick() {
      console.log('按钮点击')
    }
  }
}
</script>
```

### 5.2 带权限控制的按钮

```vue
<template>
  <div>
    <!-- 只有拥有 'system:user:add' 权限的用户才能看到此按钮 -->
    <bw-btn 
      :permission="'system:user:add'"
      type="primary" 
      @click="handleAdd"
    >
      新增用户
    </bw-btn>
    
    <!-- 只有拥有 'system:user:edit' 权限的用户才能看到此按钮 -->
    <bw-btn 
      :permission="'system:user:edit'"
      type="success" 
      @click="handleEdit"
    >
      编辑用户
    </bw-btn>
    
    <!-- 只有拥有 'system:user:delete' 权限的用户才能看到此按钮 -->
    <bw-btn 
      :permission="'system:user:delete'"
      type="danger" 
      @click="handleDelete"
    >
      删除用户
    </bw-btn>
  </div>
</template>

<script>
export default {
  methods: {
    handleAdd() {
      console.log('新增用户')
    },
    handleEdit() {
      console.log('编辑用户')
    },
    handleDelete() {
      console.log('删除用户')
    }
  }
}
</script>
```

### 5.3 带图标的按钮

```vue
<template>
  <div>
    <bw-btn type="primary" icon="el-icon-plus" @click="handleAdd">
      新增
    </bw-btn>
    <bw-btn type="success" icon="el-icon-edit" @click="handleEdit">
      编辑
    </bw-btn>
    <bw-btn type="danger" icon="el-icon-delete" @click="handleDelete">
      删除
    </bw-btn>
    <bw-btn type="info" icon="el-icon-search" @click="handleSearch">
      搜索
    </bw-btn>
    <bw-btn type="warning" icon="el-icon-download" @click="handleDownload">
      下载
    </bw-btn>
  </div>
</template>

<script>
export default {
  methods: {
    handleAdd() {
      console.log('新增')
    },
    handleEdit() {
      console.log('编辑')
    },
    handleDelete() {
      console.log('删除')
    },
    handleSearch() {
      console.log('搜索')
    },
    handleDownload() {
      console.log('下载')
    }
  }
}
</script>
```

### 5.4 不同尺寸的按钮

```vue
<template>
  <div>
    <bw-btn type="primary" size="large" @click="handleClick">
      大按钮
    </bw-btn>
    <bw-btn type="primary" size="medium" @click="handleClick">
      中按钮
    </bw-btn>
    <bw-btn type="primary" size="small" @click="handleClick">
      小按钮
    </bw-btn>
    <bw-btn type="primary" size="mini" @click="handleClick">
      迷你按钮
    </bw-btn>
  </div>
</template>

<script>
export default {
  methods: {
    handleClick() {
      console.log('按钮点击')
    }
  }
}
</script>
```

### 5.5 加载状态的按钮

```vue
<template>
  <div>
    <bw-btn 
      type="primary" 
      :loading="loading" 
      @click="handleSubmit"
    >
      提交
    </bw-btn>
  </div>
</template>

<script>
export default {
  data() {
    return {
      loading: false
    }
  },
  methods: {
    handleSubmit() {
      this.loading = true
      // 模拟提交操作
      setTimeout(() => {
        console.log('提交成功')
        this.loading = false
      }, 2000)
    }
  }
}
</script>
```

## 6. 常见问题及解决方案

### 6.1 权限控制不工作

**问题**：设置了 `permission` 属性但按钮仍然显示

**解决方案**：
- 确保权限系统已正确配置
- 检查用户是否拥有对应的权限
- 验证权限编码是否正确
- 检查权限判断逻辑是否正确

### 6.2 按钮样式异常

**问题**：按钮样式与预期不符

**解决方案**：
- 检查按钮类型、尺寸等属性是否正确设置
- 验证是否有其他CSS样式影响按钮显示
- 确保Element UI样式已正确加载

### 6.3 按钮点击事件不触发

**问题**：点击按钮后点击事件不触发

**解决方案**：
- 确保添加了 `@click` 事件监听器
- 检查按钮是否被禁用（`disabled: true`）
- 验证按钮是否在权限控制下被隐藏

## 7. 性能优化

1. **合理使用按钮类型**：根据功能选择合适的按钮类型
2. **避免过多的按钮**：页面中按钮数量不宜过多
3. **使用合适的尺寸**：根据页面布局选择合适的按钮尺寸
4. **按需加载**：对于权限按钮，只有在用户拥有权限时才渲染

## 8. 浏览器兼容性

- 支持所有现代浏览器（Chrome, Firefox, Safari, Edge）
- 支持 IE 11

## 9. 版本历史

| 版本 | 日期 | 变更内容 |
|------|------|----------|
| 1.0.0 | 2023-01-01 | 初始版本 |
| 1.1.0 | 2023-03-15 | 增加权限控制功能 |
| 1.2.0 | 2023-06-20 | 优化按钮样式 |

## 10. 相关组件

- BwForm - 表单组件
- BwPopup - 弹窗组件
- BwTable - 表格组件

## 11. 代码仓库

- **组件位置**：`src/components/system/BwBtn/index.vue`