# 常见问题与解决方案

## 表单相关问题

### 问题1：表单验证不工作

**症状**：配置了验证规则但提交时没有验证

**原因**：
- 错误地使用了 Element UI 的 `rules` 属性而不是 BwForm 的 `required` 属性
- 验证函数未正确绑定

**解决方案**：

```vue
// 错误写法 ❌
<bw-form :rules="rules" ...>

// 正确写法 ✓
<bw-form :cols="formCols" ...>

// formCols 中配置
formCols: [
  { prop: 'name', label: '名称', type: 'text', required: true }
]
```

---

### 问题2：自定义验证函数未定义

**症状**：控制台报错 `xxx is not defined`

**原因**：在 `data()` 中直接定义验证函数

**解决方案**：在 `mounted()` 中绑定验证函数

```javascript
// 错误写法 ❌
data() {
  return {
    formCols: [
      { prop: 'amount', label: '金额', validate: this.validateAmount }
    ]
  }
}

// 正确写法 ✓
data() {
  return {
    formModel: { amount: '' },
    formCols: [
      { prop: 'amount', label: '金额', type: 'floatNum' }
    ]
  }
},
mounted() {
  const col = this.formCols.find(item => item.prop === 'amount')
  if (col) {
    col.validate = this.validateAmount
  }
},
methods: {
  validateAmount(model, rule, value, callback) {
    if (!value) {
      callback(new Error('请输入金额'))
      return
    }
    if (parseFloat(value) > 1000000) {
      callback(new Error('金额不能超过100万'))
      return
    }
    callback()
  }
}
```

---

### 问题3：表单重置不生效

**症状**：调用 `resetFields()` 后表单值未清空

**解决方案**：

```javascript
// 确保 model 是响应式的
formModel: {}

// 在弹窗打开时重置
handleAdd() {
  this.formModel = {}
  this.showPopup = true
  this.$nextTick(() => {
    this.$refs.bwForm.resetFields()
  })
}
```

---

## 弹窗相关问题

### 问题4：v-model:show 不工作

**症状**：弹窗无法正常打开/关闭

**原因**：Vue 2.0 不支持 `v-model:show` 语法

**解决方案**：使用 `:show` + `@update:show`

```vue
<!-- 错误写法 ❌ -->
<bw-popup v-model:show="showPopup" ...>

<!-- 正确写法 ✓ -->
<bw-popup :show="showPopup" @update:show="val => showPopup = val" ...>
```

---

### 问题5：弹窗关闭后数据未更新

**症状**：再次打开弹窗显示的还是旧数据

**解决方案**：

```javascript
handleAdd() {
  this.formModel = {}  // 先清空数据
  this.showPopup = true
}
```

---

## 表格相关问题

### 问题6：表格不刷新

**症状**：数据更新后表格显示还是旧数据

**解决方案**：调用 `init()` 方法刷新

```javascript
// 刷新表格（保持当前页）
this.$refs.bwTable.init()

// 刷新表格并重置到第一页
this.$refs.bwTable.init(true)
```

---

### 问题7：表格数据量大加载慢

**症状**：数据量超过1000条时页面卡顿

**解决方案**：使用虚拟表格组件

```vue
<!-- 普通表格 -->
<bw-table :cols="tableCols" :data="largeData" ...>

<!-- 大数据量使用虚拟表格 -->
<bw-virtual-table :cols="tableCols" :data="largeData" :height="400" ...>
```

---

### 问题8：日期格式显示不正确

**症状**：日期列显示时间戳或 ISO 格式

**解决方案**：使用 formatter 或自定义插槽

```javascript
tableCols: [
  {
    prop: 'createTime',
    label: '创建时间',
    formatter: (row) => {
      if (!row.createTime) return '-'
      return this.$moment(row.createTime).format('YYYY-MM-DD HH:mm:ss')
    }
  }
]
```

或使用自定义插槽：

```vue
<bw-table :cols="tableCols" ...>
  <template #createTime="scope">
    {{ $moment(scope.row.createTime).format('YYYY-MM-DD') }}
  </template>
</bw-table>
```

---

## 搜索相关问题

### 问题9：搜索条件不生效

**症状**：点击搜索后表格数据未根据条件过滤

**解决方案**：

```javascript
handleSearch(model) {
  this.searchModel = { ...model }  // 复制搜索条件
  this.$refs.bwTable.init(true)
}
```

确保 `where` 属性绑定正确的搜索参数：

```vue
<bw-table :where="searchModel" ...>
```

---

## 上传相关问题

### 问题10：文件上传失败

**症状**：上传文件后提示失败

**检查项**：
1. `mainId` 是否正确设置
2. 上传类型 `type` 是否正确
3. 后端接口是否正常

```vue
<bw-upload
  v-model="fileList"
  :type="'localUpload'"
  :mainId="mainId"
  ...
>
```

---

## 其他问题

### 问题11：页面样式错乱

**症状**：组件样式显示异常

**常见原因**：
- 缺少 Element UI 样式引入
- SCSS 变量未正确配置

**解决方案**：检查 main.js 中的样式引入

---

### 问题12：权限按钮不显示

**症状**：配置了 permission 但按钮未显示

**解决方案**：

1. 确认权限编码正确
2. 检查当前用户是否有该权限
3. 使用 BwBtn 包装按钮

```vue
<bw-btn :permission="'user:add'">
  新增
</bw-btn>
```

---

### 问题13：请求返回数据无法解析

**症状**：请求成功但页面显示异常

**原因**：SM2 加密导致数据结构变化

**解决方案**：联系后端确认数据格式，或检查安全配置

---

### 问题14：组件在弹窗中显示异常

**症状**：弹窗中的表单或表格显示不正确

**解决方案**：使用 `$nextTick` 确保 DOM 渲染完成

```javascript
showPopup = true
this.$nextTick(() => {
  this.$refs.bwForm.resetFields()
})
```

---

### 问题15：内存泄漏

**症状**：长时间使用后页面变卡

**解决方案**：
- 及时销毁定时器
- 取消未完成的请求
- 使用 `beforeDestroy` 生命周期钩子清理资源

```javascript
beforeDestroy() {
  if (this.timer) {
    clearInterval(this.timer)
  }
  if (this.cancelRequest) {
    this.cancelRequest()
  }
}
```
