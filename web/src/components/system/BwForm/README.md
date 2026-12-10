# BwForm 组件文档

## 1. 组件概述

BwForm 是一个基于 Element UI 的动态表单生成组件，支持多种表单字段类型和自定义验证规则，用于快速构建复杂的表单界面。

**主要功能**：
- 动态生成表单项
- 支持多种表单字段类型
- 内置表单验证
- 支持自定义验证规则
- 响应式布局
- 支持插槽自定义

**适用场景**：
- 数据录入表单
- 信息编辑表单
- 配置项设置
- 搜索条件表单

## 2. 组件属性

| 属性名 | 类型 | 默认值 | 说明 |
|-------|------|-------|------|
| `cols` | Array | [] | 表单字段配置数组，包含字段的各种属性 |
| `model` | Object | {} | 表单数据对象，用于双向绑定 |
| `size` | String | 'small' | 表单大小，可选值：'small', 'medium', 'large' |
| `labelWidth` | String/Number | '120px' | 标签宽度 |
| `labelPosition` | String | 'right' | 标签位置，可选值：'left', 'right', 'top' |
| `disabled` | Boolean | false | 是否禁用整个表单 |
| `inline` | Boolean | false | 是否为行内表单 |
| `rules` | Object | {} | 表单验证规则（注意：推荐使用 cols 中的 required 和 validate 属性） |
| `ref` | String | - | 表单引用，用于调用表单方法 |

## 3. 字段配置 (cols) 属性

| 属性名 | 类型 | 说明 | 示例 |
|-------|------|------|------|
| `prop` | String | 字段名称，对应 model 中的属性 | `'name'` |
| `label` | String | 字段标签 | `'姓名'` |
| `type` | String | 字段类型 | `'text'` |
| `required` | Boolean | 是否必填 | `true` |
| `validate` | Function | 自定义验证函数 | `this.validateFunction` |
| `select` | Array | 下拉选择的选项 | `[{label: '选项1', value: '1'}]` |
| `disabled` | Boolean | 是否禁用该字段 | `false` |
| `width` | Number/String | 字段宽度百分比 | `50` 或 `'50%'` |
| `place` | String | 占位文本 | `'请输入'` |
| `defaultValue` | Any | 默认值 | `''` |
| `min` | Number | 最小值（用于数字类型） | `0` |
| `max` | Number | 最大值（用于数字类型） | `100` |
| `step` | Number | 步长（用于数字类型） | `1` |
| `rows` | Number | 行数（用于文本域） | `3` |
| `format` | String | 日期格式（用于日期类型） | `'yyyy-MM-dd'` |
| `multiple` | Boolean | 是否支持多选（用于选择类型） | `true` |
| `filterable` | Boolean | 是否支持搜索（用于选择类型） | `true` |
| `clearable` | Boolean | 是否支持清空（用于输入类型） | `true` |
| `autocomplete` | String | 自动完成类型 | `'off'` |
| `showWordLimit` | Boolean | 是否显示字数限制（用于文本域） | `true` |
| `maxlength` | Number | 最大长度（用于文本类型） | `100` |

## 4. 支持的字段类型

| 类型 | 说明 | 适用场景 |
|------|------|----------|
| `text` | 文本输入框 | 普通文本输入 |
| `password` | 密码输入框 | 密码输入 |
| `textarea` | 文本域 | 多行文本输入 |
| `number` | 数字输入框 | 整数输入 |
| `floatNum` | 小数输入框 | 小数输入 |
| `date` | 日期选择器 | 日期选择 |
| `month` | 月份选择器 | 月份选择 |
| `year` | 年份选择器 | 年份选择 |
| `select` | 下拉选择 | 单选或多选 |
| `virtualSelect` | 虚拟滚动下拉 | 大数据集选择 |
| `file` | 文件上传 | 文件上传 |
| `checkBox` | 复选框组 | 多项选择 |
| `radio` | 单选框组 | 单项选择 |
| `editor` | 富文本编辑器 | 富文本输入 |
| `custom` | 自定义插槽 | 自定义内容 |

## 5. 组件方法

| 方法名 | 参数 | 返回值 | 说明 |
|-------|------|-------|------|
| `verify` | callback(valid) 或 无 | Promise 或 undefined | 验证表单，返回验证结果 |
| `clearValidate` | val: String/Array | undefined | 清除指定字段的验证状态 |
| `resetFields` | 无 | undefined | 重置整个表单 |
| `getFormData` | 无 | Object | 获取表单数据 |
| `setFormData` | data: Object | undefined | 设置表单数据 |

## 6. 组件事件

| 事件名 | 参数 | 说明 |
|-------|------|------|
| `change` | (prop, value) | 字段值变化时触发 |
| `blur` | (prop, event) | 字段失去焦点时触发 |
| `focus` | (prop, event) | 字段获得焦点时触发 |

## 7. 插槽

| 插槽名 | 说明 | 作用域 |
|-------|------|--------|
| `btns` | 表单底部按钮区域 | 无 |
| `custom[Prop]` | 自定义字段内容 | scope: { model, col, form } |

## 8. 自定义验证

### 8.1 验证函数格式

```javascript
validateFunction(model, rule, value, callback) {
  if (!value) {
    callback(new Error('请输入值'))
    return
  }
  // 自定义验证逻辑
  if (value.length < 3) {
    callback(new Error('长度不能少于3个字符'))
    return
  }
  callback() // 验证通过
}
```

### 8.2 绑定验证函数

```javascript
// 在 data 中定义表单配置
formCols: [
  {
    prop: 'name',
    label: '姓名',
    type: 'text',
    required: true
  }
]

// 在 mounted 中绑定验证函数
mounted() {
  const nameCol = this.formCols.find(item => item.prop === 'name')
  if (nameCol) {
    nameCol.validate = this.validateName
  }
}

// 定义验证函数
methods: {
  validateName(model, rule, value, callback) {
    // 验证逻辑
  }
}
```

## 9. 完整示例

### 9.1 基本用法

```vue
<template>
  <div>
    <bw-form 
      :cols="formCols" 
      :model="formModel"
      ref="bwForm"
      @change="handleChange"
    >
      <template #btns>
        <el-button type="primary" @click="submitForm">提交</el-button>
        <el-button @click="resetForm">重置</el-button>
      </template>
    </bw-form>
  </div>
</template>

<script>
export default {
  data() {
    return {
      formModel: {
        name: '',
        age: '',
        gender: '',
        email: ''
      },
      formCols: [
        {
          prop: 'name',
          label: '姓名',
          type: 'text',
          required: true,
          place: '请输入姓名'
        },
        {
          prop: 'age',
          label: '年龄',
          type: 'number',
          required: true,
          min: 0,
          max: 120,
          place: '请输入年龄'
        },
        {
          prop: 'gender',
          label: '性别',
          type: 'select',
          required: true,
          select: [
            { label: '男', value: 'male' },
            { label: '女', value: 'female' }
          ],
          place: '请选择性别'
        },
        {
          prop: 'email',
          label: '邮箱',
          type: 'text',
          required: true,
          place: '请输入邮箱'
        }
      ]
    }
  },
  mounted() {
    // 绑定自定义验证函数
    const emailCol = this.formCols.find(item => item.prop === 'email')
    if (emailCol) {
      emailCol.validate = this.validateEmail
    }
  },
  methods: {
    handleChange(prop, value) {
      console.log('字段变化:', prop, value)
    },
    submitForm() {
      this.$refs.bwForm.verify((valid) => {
        if (valid) {
          console.log('表单验证通过:', this.formModel)
          // 提交表单逻辑
        } else {
          console.log('表单验证失败')
        }
      })
    },
    resetForm() {
      this.$refs.bwForm.resetFields()
    },
    validateEmail(model, rule, value, callback) {
      if (!value) {
        callback(new Error('请输入邮箱'))
        return
      }
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
      if (!emailRegex.test(value)) {
        callback(new Error('请输入有效的邮箱地址'))
        return
      }
      callback()
    }
  }
}
</script>
```

### 9.2 高级用法（包含自定义插槽）

```vue
<template>
  <div>
    <bw-form 
      :cols="formCols" 
      :model="formModel"
      ref="bwForm"
    >
      <template #btns>
        <el-button type="primary" @click="submitForm">提交</el-button>
        <el-button @click="resetForm">重置</el-button>
      </template>
      <template #customAddress="{ model, col, form }">
        <el-input
          v-model="model.address"
          placeholder="请输入地址"
          style="width: 100%"
        />
        <el-button 
          type="text" 
          size="small" 
          @click="selectAddress"
        >
          选择地址
        </el-button>
      </template>
    </bw-form>
  </div>
</template>

<script>
export default {
  data() {
    return {
      formModel: {
        name: '',
        address: ''
      },
      formCols: [
        {
          prop: 'name',
          label: '姓名',
          type: 'text',
          required: true
        },
        {
          prop: 'address',
          label: '地址',
          type: 'custom',
          required: true
        }
      ]
    }
  },
  methods: {
    submitForm() {
      this.$refs.bwForm.verify((valid) => {
        if (valid) {
          console.log('表单验证通过:', this.formModel)
        }
      })
    },
    resetForm() {
      this.$refs.bwForm.resetFields()
    },
    selectAddress() {
      // 打开地址选择器
      console.log('选择地址')
    }
  }
}
</script>
```

## 10. 常见问题及解决方案

### 10.1 表单验证不工作

**问题**：设置了 `required: true` 但表单验证不触发

**解决方案**：
- 确保使用 `this.$refs.bwForm.verify()` 方法触发验证
- 检查 `prop` 属性是否与 `model` 中的属性名一致
- 确保在 `mounted` 中绑定自定义验证函数，而不是在 `data` 中直接引用

### 10.2 自定义验证函数未定义

**问题**：在 `data` 中直接引用 `methods` 中的验证函数导致 `undefined`

**解决方案**：
```javascript
// 错误做法
data() {
  return {
    formCols: [
      {
        prop: 'field',
        validate: this.validateFunction // 这里会是 undefined
      }
    ]
  }
}

// 正确做法
mounted() {
  const col = this.formCols.find(item => item.prop === 'field')
  if (col) {
    col.validate = this.validateFunction
  }
}
```

### 10.3 表单数据不更新

**问题**：修改 `model` 后表单显示不更新

**解决方案**：
- 确保使用 `v-model` 正确绑定数据
- 对于复杂对象，使用 `this.$set` 或重新赋值整个对象

### 10.4 日期选择器格式问题

**问题**：日期选择器的值格式不符合预期

**解决方案**：
- 在 `cols` 配置中设置 `format` 属性
- 例如：`format: 'yyyy-MM-dd'`

## 11. 性能优化

1. **减少不必要的字段**：只配置需要的字段，避免多余的渲染
2. **合理使用验证**：只对必要字段设置验证规则
3. **使用虚拟滚动**：对于大量选项的选择器，使用 `virtualSelect` 类型
4. **避免深层嵌套**：保持表单结构简洁，避免过多的嵌套层级
5. **使用 `v-if` 控制显示**：对于条件显示的字段，使用 `v-if` 而不是 `disabled`

## 12. 浏览器兼容性

- 支持所有现代浏览器（Chrome, Firefox, Safari, Edge）
- 支持 IE 11（需要 polyfill）

## 13. 版本历史

| 版本 | 日期 | 变更内容 |
|------|------|----------|
| 1.0.0 | 2023-01-01 | 初始版本 |
| 1.1.0 | 2023-03-15 | 增加虚拟滚动选择器 |
| 1.2.0 | 2023-06-20 | 优化表单验证逻辑 |
| 1.3.0 | 2023-09-10 | 增加富文本编辑器支持 |

## 14. 相关组件

- BwSearch - 搜索表单组件
- BwPopup - 弹窗组件
- BwUpload - 文件上传组件

## 15. 代码仓库

- **组件位置**：`src/components/system/BwForm/index.vue`
- **公共方法**：`src/components/system/BwForm/public.js`