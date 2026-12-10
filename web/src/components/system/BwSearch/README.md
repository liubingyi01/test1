# BwSearch 组件文档

## 1. 组件概述

BwSearch 是一个基于 Element UI 的搜索表单组件，支持动态生成搜索字段、折叠/展开功能，用于快速构建搜索界面。

**主要功能**：
- 动态生成搜索字段
- 支持多种字段类型
- 折叠/展开搜索条件
- 搜索和重置功能
- 响应式布局
- 支持插槽自定义

**适用场景**：
- 数据列表搜索
- 后台管理系统搜索
- 多条件组合搜索
- 高级搜索界面

## 2. 组件属性

| 属性名 | 类型 | 默认值 | 说明 |
|-------|------|-------|------|
| `cols` | Array | [] | 搜索字段配置数组 |
| `model` | Object | {} | 搜索数据对象 |
| `foldNum` | Number | 3 | 默认显示的字段数量，超过此数量的字段会被折叠 |
| `labelWidth` | String/Number | '100px' | 标签宽度 |
| `inline` | Boolean | true | 是否为行内表单 |
| `size` | String | 'small' | 表单大小，可选值：'small', 'medium', 'large' |
| `disabled` | Boolean | false | 是否禁用整个表单 |
| `ref` | String | - | 表单引用，用于调用表单方法 |

## 3. 字段配置 (cols) 属性

| 属性名 | 类型 | 说明 | 示例 |
|-------|------|------|------|
| `prop` | String | 字段名称，对应 model 中的属性 | `'keyword'` |
| `label` | String | 字段标签 | `'关键词'` |
| `type` | String | 字段类型 | `'text'` |
| `select` | Array | 下拉选择的选项 | `[{label: '选项1', value: '1'}]` |
| `place` | String | 占位文本 | `'请输入关键词'` |
| `defaultValue` | Any | 默认值 | `''` |
| `width` | Number/String | 字段宽度 | `200` 或 `'200px'` |
| `clearable` | Boolean | 是否支持清空 | `true` |
| `filterable` | Boolean | 是否支持搜索（用于选择类型） | `true` |
| `multiple` | Boolean | 是否支持多选（用于选择类型） | `true` |
| `format` | String | 日期格式（用于日期类型） | `'yyyy-MM-dd'` |

## 4. 支持的字段类型

| 类型 | 说明 | 适用场景 |
|------|------|----------|
| `text` | 文本输入框 | 关键词搜索 |
| `select` | 下拉选择 | 分类搜索 |
| `date` | 日期选择器 | 日期范围搜索 |
| `month` | 月份选择器 | 月份范围搜索 |
| `year` | 年份选择器 | 年份搜索 |
| `number` | 数字输入框 | 数值范围搜索 |
| `custom` | 自定义插槽 | 自定义搜索控件 |

## 5. 组件方法

| 方法名 | 参数 | 返回值 | 说明 |
|-------|------|-------|------|
| `search` | 无 | undefined | 触发搜索事件 |
| `reset` | 无 | undefined | 重置搜索条件 |
| `verify` | callback(valid) | undefined | 验证搜索表单 |
| `getFormData` | 无 | Object | 获取搜索数据 |
| `setFormData` | data: Object | undefined | 设置搜索数据 |

## 6. 组件事件

| 事件名 | 参数 | 说明 |
|-------|------|------|
| `search` | model: Object | 搜索按钮点击时触发，返回搜索数据 |
| `reset` | 无 | 重置按钮点击时触发 |
| `change` | (prop, value) | 字段值变化时触发 |

## 7. 插槽

| 插槽名 | 说明 | 作用域 |
|-------|------|--------|
| `btns` | 按钮区域插槽 | 无 |
| `custom[Prop]` | 自定义字段插槽 | scope: { model, col, form } |

## 8. 完整示例

### 8.1 基本用法

```vue
<template>
  <div>
    <bw-search 
      :cols="searchCols" 
      :model="searchModel"
      :foldNum="3"
      @search="handleSearch"
      @reset="handleReset"
      ref="bwSearch"
    />
  </div>
</template>

<script>
export default {
  data() {
    return {
      searchModel: {
        keyword: '',
        status: '',
        startDate: '',
        endDate: ''
      },
      searchCols: [
        {
          prop: 'keyword',
          label: '关键词',
          type: 'text',
          place: '请输入关键词'
        },
        {
          prop: 'status',
          label: '状态',
          type: 'select',
          select: [
            { label: '全部', value: '' },
            { label: '启用', value: 1 },
            { label: '禁用', value: 0 }
          ],
          place: '请选择状态'
        },
        {
          prop: 'startDate',
          label: '开始日期',
          type: 'date',
          place: '请选择开始日期'
        },
        {
          prop: 'endDate',
          label: '结束日期',
          type: 'date',
          place: '请选择结束日期'
        }
      ]
    }
  },
  methods: {
    handleSearch(model) {
      console.log('搜索条件:', model)
      // 执行搜索逻辑
    },
    handleReset() {
      console.log('重置搜索条件')
      // 执行重置逻辑
    },
    triggerSearch() {
      this.$refs.bwSearch.search()
    }
  }
}
</script>
```

### 8.2 高级用法（包含自定义按钮和插槽）

```vue
<template>
  <div>
    <bw-search 
      :cols="searchCols" 
      :model="searchModel"
      @search="handleSearch"
    >
      <template #btns>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="handleReset">重置</el-button>
        <el-button type="info" @click="handleAdvancedSearch">高级搜索</el-button>
      </template>
      <template #customType="{ model, col, form }">
        <el-select
          v-model="model.type"
          placeholder="请选择类型"
          style="width: 100%"
        >
          <el-option label="类型1" value="1" />
          <el-option label="类型2" value="2" />
          <el-option label="类型3" value="3" />
        </el-select>
      </template>
    </bw-search>
  </div>
</template>

<script>
export default {
  data() {
    return {
      searchModel: {
        keyword: '',
        type: ''
      },
      searchCols: [
        {
          prop: 'keyword',
          label: '关键词',
          type: 'text',
          place: '请输入关键词'
        },
        {
          prop: 'type',
          label: '类型',
          type: 'custom',
          place: '请选择类型'
        }
      ]
    }
  },
  methods: {
    handleSearch() {
      console.log('搜索条件:', this.searchModel)
    },
    handleReset() {
      this.searchModel = {
        keyword: '',
        type: ''
      }
    },
    handleAdvancedSearch() {
      console.log('高级搜索')
    }
  }
}
</script>
```

## 9. 常见问题及解决方案

### 9.1 搜索事件不触发

**问题**：点击搜索按钮后搜索事件不触发

**解决方案**：
- 确保添加了 `@search` 事件监听器
- 检查是否有自定义按钮插槽，如果有，需要手动触发搜索
- 验证表单验证是否通过

### 9.2 字段折叠功能不工作

**问题**：字段不会自动折叠

**解决方案**：
- 确保设置了 `foldNum` 属性
- 检查字段数量是否超过 `foldNum`
- 验证字段配置是否正确

### 9.3 日期选择器格式问题

**问题**：日期选择器的值格式不符合预期

**解决方案**：
- 在 `cols` 配置中设置 `format` 属性
- 例如：`format: 'yyyy-MM-dd'`

### 9.4 自定义插槽不显示

**问题**：自定义插槽内容不显示

**解决方案**：
- 确保插槽名称与字段的 `prop` 属性一致
- 检查插槽作用域变量是否正确使用
- 确保插槽内容语法正确

## 10. 性能优化

1. **减少不必要的字段**：只配置需要的搜索字段
2. **合理设置 foldNum**：根据页面空间合理设置默认显示的字段数量
3. **使用合适的字段类型**：根据搜索需求选择合适的字段类型
4. **优化下拉选项**：对于大量选项的下拉框，考虑使用虚拟滚动
5. **避免复杂计算**：在字段变化时避免进行复杂计算

## 11. 浏览器兼容性

- 支持所有现代浏览器（Chrome, Firefox, Safari, Edge）
- 支持 IE 11（需要 polyfill）

## 12. 版本历史

| 版本 | 日期 | 变更内容 |
|------|------|----------|
| 1.0.0 | 2023-01-01 | 初始版本 |
| 1.1.0 | 2023-03-15 | 增加字段折叠功能 |
| 1.2.0 | 2023-06-20 | 优化响应式布局 |
| 1.3.0 | 2023-09-10 | 增加自定义插槽支持 |

## 13. 相关组件

- BwForm - 表单组件
- BwTable - 表格组件
- BwPopup - 弹窗组件

## 14. 代码仓库

- **组件位置**：`src/components/system/BwSearch/index.vue`
- **公共方法**：`src/components/system/BwSearch/public/index.js`
- **样式文件**：`src/components/system/BwSearch/public/search.scss`