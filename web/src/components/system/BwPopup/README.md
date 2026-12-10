# BwPopup 组件文档

## 1. 组件概述

BwPopup 是一个基于 Element UI 的弹窗组件，支持自定义内容、按钮和各种配置选项，用于显示模态对话框。

**主要功能**：
- 模态弹窗显示
- 自定义标题和内容
- 支持确认和取消按钮
- 全屏模式
- 关闭前回调
- 响应式布局
- 支持键盘操作

**适用场景**：
- 新增/编辑表单
- 确认对话框
- 信息提示
- 详细信息展示
- 自定义交互界面

## 2. 组件属性

| 属性名 | 类型 | 默认值 | 说明 |
|-------|------|-------|------|
| `show` | Boolean | false | 控制弹窗显示/隐藏 |
| `title` | String | '' | 弹窗标题 |
| `width` | String/Number | '50%' | 弹窗宽度，支持百分比或像素 |
| `height` | String/Number | '' | 弹窗高度，支持百分比或像素 |
| `showBtn` | Boolean | true | 是否显示默认按钮 |
| `confirmText` | String | '确定' | 确认按钮文本 |
| `cancelText` | String | '取消' | 取消按钮文本 |
| `confirmLoading` | Boolean | false | 确认按钮加载状态 |
| `cancelLoading` | Boolean | false | 取消按钮加载状态 |
| `closeOnClickModal` | Boolean | true | 点击遮罩层是否关闭弹窗 |
| `closeOnPressEscape` | Boolean | true | 按ESC键是否关闭弹窗 |
| `showClose` | Boolean | true | 是否显示关闭按钮 |
| `fullType` | Boolean | false | 是否支持全屏模式 |
| `fullscreen` | Boolean | false | 是否默认全屏显示 |
| `appendToBody` | Boolean | true | 是否将弹窗挂载到body上 |
| `lockScroll` | Boolean | true | 是否锁定背景滚动 |
| `beforeClose` | Function | null | 关闭前回调函数 |
| `top` | String/Number | '15vh' | 弹窗距离顶部的距离 |
| `destroyOnClose` | Boolean | false | 关闭时是否销毁弹窗内容 |

## 3. 组件事件

| 事件名 | 参数 | 说明 |
|-------|------|------|
| `update:show` | val: Boolean | 弹窗显示状态变化时触发 |
| `confirm` | 无 | 点击确认按钮时触发 |
| `cancel` | 无 | 点击取消按钮时触发 |
| `close` | 无 | 弹窗关闭时触发 |
| `open` | 无 | 弹窗打开时触发 |

## 4. 插槽

| 插槽名 | 说明 | 作用域 |
|-------|------|--------|
| `default` | 弹窗内容插槽 | 无 |
| `title` | 弹窗标题插槽 | 无 |
| `footer` | 弹窗底部按钮插槽 | 无 |

## 5. 完整示例

### 5.1 基本用法

```vue
<template>
  <div>
    <el-button type="primary" @click="showPopup = true">打开弹窗</el-button>
    
    <bw-popup 
      :show="showPopup" 
      @update:show="val => showPopup = val"
      :title="'弹窗标题'"
      :width="60"
      :showBtn="true"
      @confirm="handleConfirm"
      @cancel="handleCancel"
    >
      <div style="padding: 20px;">
        <p>弹窗内容</p>
        <p>这里可以放置表单、文本或其他内容</p>
      </div>
    </bw-popup>
  </div>
</template>

<script>
export default {
  data() {
    return {
      showPopup: false
    }
  },
  methods: {
    handleConfirm() {
      console.log('点击了确认按钮')
      this.showPopup = false
    },
    handleCancel() {
      console.log('点击了取消按钮')
      this.showPopup = false
    }
  }
}
</script>
```

### 5.2 高级用法（包含表单和自定义按钮）

```vue
<template>
  <div>
    <el-button type="primary" @click="showEditPopup = true">编辑数据</el-button>
    
    <bw-popup 
      :show="showEditPopup" 
      @update:show="val => showEditPopup = val"
      :title="'编辑数据'"
      width="70"
      showBtn
      :confirmLoading="loading"
      @confirm="handleEditConfirm"
    >
      <bw-form 
        :cols="formCols" 
        :model="formModel"
        ref="bwForm"
      />
      <template #footer>
        <el-button @click="showEditPopup = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="handleEditConfirm">
          保存
        </el-button>
      </template>
    </bw-popup>
  </div>
</template>

<script>
export default {
  data() {
    return {
      showEditPopup: false,
      loading: false,
      formModel: {
        name: '',
        age: ''
      },
      formCols: [
        {
          prop: 'name',
          label: '姓名',
          type: 'text',
          required: true
        },
        {
          prop: 'age',
          label: '年龄',
          type: 'number',
          required: true
        }
      ]
    }
  },
  methods: {
    handleEditConfirm() {
      this.$refs.bwForm.verify((valid) => {
        if (valid) {
          this.loading = true
          // 模拟保存操作
          setTimeout(() => {
            console.log('保存数据:', this.formModel)
            this.loading = false
            this.showEditPopup = false
          }, 1000)
        }
      })
    }
  }
}
</script>
```

### 5.3 确认对话框

```vue
<template>
  <div>
    <el-button type="danger" @click="showConfirmPopup = true">删除</el-button>
    
    <bw-popup 
      :show="showConfirmPopup" 
      @update:show="val => showConfirmPopup = val"
      :title="'确认删除'"
      width="400"
      showBtn
      @confirm="handleDelete"
    >
      <div style="padding: 20px; text-align: center;">
        <el-icon class="el-icon-warning" style="font-size: 48px; color: #f56c6c; margin-bottom: 20px;"></el-icon>
        <p>确定要删除这条数据吗？</p>
        <p style="color: #909399; margin-top: 10px;">删除后将无法恢复</p>
      </div>
    </bw-popup>
  </div>
</template>

<script>
export default {
  data() {
    return {
      showConfirmPopup: false
    }
  },
  methods: {
    handleDelete() {
      console.log('执行删除操作')
      this.showConfirmPopup = false
    }
  }
}
</script>
```

## 6. 常见问题及解决方案

### 6.1 弹窗不显示

**问题**：设置 `show: true` 后弹窗不显示

**解决方案**：
- 确保使用 `:show` 和 `@update:show` 组合（Vue 2.0 语法）
- 检查 `appendToBody` 属性是否设置为 `true`
- 验证弹窗内容是否为空

### 6.2 弹窗内容不更新

**问题**：弹窗内容在打开时不更新

**解决方案**：
- 确保在弹窗打开前更新数据
- 考虑使用 `destroyOnClose: true` 确保每次打开都是新的内容
- 检查是否有缓存导致内容不更新

### 6.3 关闭事件不触发

**问题**：点击关闭按钮或遮罩层时关闭事件不触发

**解决方案**：
- 确保添加了 `@update:show` 事件监听器
- 检查 `closeOnClickModal` 和 `closeOnPressEscape` 属性是否设置为 `true`
- 验证 `beforeClose` 回调是否正确返回

### 6.4 全屏模式不工作

**问题**：设置 `fullType: true` 后无法切换全屏

**解决方案**：
- 确保 `fullType` 属性设置为 `true`
- 检查浏览器是否支持全屏API
- 验证是否有其他CSS样式影响全屏显示

## 7. 性能优化

1. **使用 destroyOnClose**：对于复杂内容的弹窗，使用 `destroyOnClose: true` 避免内存泄漏
2. **合理设置宽度**：根据内容合理设置弹窗宽度，避免过大影响性能
3. **减少嵌套层级**：弹窗内容避免过多的嵌套层级
4. **使用 v-if**：对于条件显示的内容，使用 `v-if` 而不是 `v-show`
5. **优化动画**：如果弹窗内容复杂，考虑关闭过渡动画

## 8. 浏览器兼容性

- 支持所有现代浏览器（Chrome, Firefox, Safari, Edge）
- 支持 IE 11（需要 polyfill）

## 9. 版本历史

| 版本 | 日期 | 变更内容 |
|------|------|----------|
| 1.0.0 | 2023-01-01 | 初始版本 |
| 1.1.0 | 2023-03-15 | 增加全屏模式 |
| 1.2.0 | 2023-06-20 | 优化响应式布局 |
| 1.3.0 | 2023-09-10 | 增加键盘操作支持 |

## 10. 相关组件

- BwForm - 表单组件
- BwTable - 表格组件
- BwUpload - 文件上传组件

## 11. 代码仓库

- **组件位置**：`src/components/system/BwPopup/index.vue`