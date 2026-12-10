# BwEditor 组件文档

## 1. 组件概述

BwEditor 是一个基于 Element UI 的富文本编辑器组件，用于创建和编辑富文本内容。

**主要功能**：
- 富文本编辑
- 文本格式化
- 图片上传
- 链接插入
- 表格编辑
- 代码块支持
- 全屏编辑

**适用场景**：
- 文章编辑
- 内容管理
- 富文本表单
- 邮件编辑

## 2. 组件属性

| 属性名 | 类型 | 默认值 | 说明 |
|-------|------|-------|------|
| `value`/`v-model` | String | '' | 编辑器内容 |
| `height` | String/Number | '300px' | 编辑器高度 |
| `width` | String/Number | '100%' | 编辑器宽度 |
| `placeholder` | String | '请输入内容' | 占位文本 |
| `disabled` | Boolean | false | 是否禁用 |
| `readonly` | Boolean | false | 是否只读 |
| `uploadUrl` | String | '' | 图片上传接口地址 |
| `uploadParams` | Object | {} | 上传额外参数 |
| `zIndex` | Number | 1000 | 编辑器层级 |
| `showFullscreen` | Boolean | true | 是否显示全屏按钮 |
| `showPreview` | Boolean | true | 是否显示预览按钮 |
| `showHtml` | Boolean | true | 是否显示HTML按钮 |
| `maxLength` | Number | 0 | 最大长度，0表示无限制 |
| `showWordLimit` | Boolean | false | 是否显示字数限制 |

## 3. 组件事件

| 事件名 | 参数 | 说明 |
|-------|------|------|
| `change` | value: String | 内容变化时触发 |
| `blur` | event: Event | 失去焦点时触发 |
| `focus` | event: Event | 获得焦点时触发 |
| `image-upload-success` | (response, editor) | 图片上传成功时触发 |
| `image-upload-error` | (error, editor) | 图片上传失败时触发 |

## 4. 组件方法

| 方法名 | 参数 | 返回值 | 说明 |
|-------|------|-------|------|
| `focus` | 无 | undefined | 聚焦编辑器 |
| `blur` | 无 | undefined | 失焦编辑器 |
| `clear` | 无 | undefined | 清空内容 |
| `getContent` | 无 | String | 获取编辑器内容 |
| `setContent` | content: String | undefined | 设置编辑器内容 |
| `enable` | 无 | undefined | 启用编辑器 |
| `disable` | 无 | undefined | 禁用编辑器 |
| `destroy` | 无 | undefined | 销毁编辑器 |

## 5. 完整示例

### 5.1 基本用法

```vue
<template>
  <div>
    <bw-editor 
      v-model="content"
      :height="400"
      :placeholder="'请输入内容'"
      @change="handleChange"
    />
  </div>
</template>

<script>
export default {
  data() {
    return {
      content: ''
    }
  },
  methods: {
    handleChange(value) {
      console.log('内容变化:', value)
    }
  }
}
</script>
```

### 5.2 带图片上传的编辑器

```vue
<template>
  <div>
    <bw-editor 
      v-model="content"
      :height="500"
      :uploadUrl="'/api/upload/image'"
      :uploadParams="{ token: 'your-token' }"
      @image-upload-success="handleImageUpload"
      @image-upload-error="handleImageError"
    />
  </div>
</template>

<script>
export default {
  data() {
    return {
      content: ''
    }
  },
  methods: {
    handleImageUpload(response, editor) {
      console.log('图片上传成功:', response)
      // 假设接口返回 { url: 'https://example.com/image.jpg' }
      editor.insertImage(response.url)
    },
    handleImageError(error, editor) {
      console.error('图片上传失败:', error)
    }
  }
}
</script>
```

### 5.3 带字数限制的编辑器

```vue
<template>
  <div>
    <bw-editor 
      v-model="content"
      :height="300"
      :maxLength="500"
      :showWordLimit="true"
      @change="handleChange"
    />
  </div>
</template>

<script>
export default {
  data() {
    return {
      content: ''
    }
  },
  methods: {
    handleChange(value) {
      console.log('内容变化:', value)
    }
  }
}
</script>
```

## 6. 常见问题及解决方案

### 6.1 图片上传失败

**问题**：无法上传图片

**解决方案**：
- 确保设置了 `uploadUrl` 属性
- 检查上传接口是否正确
- 验证 `uploadParams` 是否包含必要的参数
- 查看网络连接是否正常

### 6.2 编辑器高度调整

**问题**：编辑器高度无法调整

**解决方案**：
- 使用 `height` 属性设置编辑器高度
- 确保高度值格式正确（如 '300px' 或 300）

### 6.3 内容格式问题

**问题**：编辑器内容格式不符合预期

**解决方案**：
- 检查编辑器配置是否正确
- 验证浏览器是否支持富文本编辑
- 考虑使用 `setContent` 方法设置格式化的内容

### 6.4 编辑器性能问题

**问题**：编辑器在处理大量内容时性能下降

**解决方案**：
- 合理设置 `maxLength` 限制内容长度
- 避免在编辑器中插入过大的图片
- 考虑使用分页或分段编辑的方式处理长内容

## 7. 性能优化

1. **合理设置高度**：根据实际需求设置编辑器高度，避免过高
2. **限制内容长度**：使用 `maxLength` 限制内容长度
3. **优化图片上传**：使用压缩后的图片，避免上传过大的图片
4. **按需加载**：只在需要时初始化编辑器
5. **及时销毁**：在组件销毁时调用 `destroy` 方法销毁编辑器

## 8. 浏览器兼容性

- 支持所有现代浏览器（Chrome, Firefox, Safari, Edge）
- 支持 IE 11（部分功能可能受限）

## 9. 版本历史

| 版本 | 日期 | 变更内容 |
|------|------|----------|
| 1.0.0 | 2023-01-01 | 初始版本 |
| 1.1.0 | 2023-03-15 | 增加图片上传功能 |
| 1.2.0 | 2023-06-20 | 优化性能 |
| 1.3.0 | 2023-09-10 | 增加字数限制功能 |

## 10. 相关组件

- BwForm - 表单组件
- BwPopup - 弹窗组件

## 11. 代码仓库

- **组件位置**：`src/components/system/BwEditor/index.vue`