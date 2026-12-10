# BwTable 组件文档

## 1. 组件概述

BwTable 是一个基于 Element UI 的增强型表格组件，支持分页、排序、选择、自定义列等功能，用于展示和管理数据列表。

**主要功能**：
- 数据表格展示
- 分页功能
- 排序功能
- 行选择功能
- 自定义列内容
- 列宽调整
- 列排序记忆
- 支持虚拟滚动（大数据集）
- 响应式布局

**适用场景**：
- 数据列表展示
- 数据管理界面
- 报表展示
- 后台管理系统

## 2. 组件属性

| 属性名 | 类型 | 默认值 | 说明 |
|-------|------|-------|------|
| `cols` | Array | [] | 表格列配置数组 |
| `url` | String | '' | 数据接口地址 |
| `where` | Object | {} | 查询参数 |
| `data` | Array | [] | 本地数据（优先于url） |
| `count` | Number | 0 | 总数据条数 |
| `pageSize` | Number | 10 | 每页显示条数 |
| `currentPage` | Number | 1 | 当前页码 |
| `select` | Boolean | false | 是否显示选择框 |
| `serial` | Boolean | false | 是否显示序号列 |
| `height` | String/Number | '' | 表格高度 |
| `maxHeight` | String/Number | '' | 表格最大高度 |
| `border` | Boolean | true | 是否显示边框 |
| `stripe` | Boolean | true | 是否显示斑马纹 |
| `loading` | Boolean | false | 是否显示加载状态 |
| `highlightCurrentRow` | Boolean | false | 是否高亮当前行 |
| `rowKey` | String | 'id' | 行数据的唯一标识 |
| `defaultSort` | Object | {} | 默认排序 |
| `dragSort` | Boolean | false | 是否支持列拖拽排序 |
| `showSummary` | Boolean | false | 是否显示合计行 |
| `summaryMethod` | Function | null | 合计行计算方法 |
| `ref` | String | - | 表格引用，用于调用表格方法 |

## 3. 列配置 (cols) 属性

| 属性名 | 类型 | 说明 | 示例 |
|-------|------|------|------|
| `prop` | String | 列字段名 | `'name'` |
| `label` | String | 列标题 | `'姓名'` |
| `width` | String/Number | 列宽度 | `180` 或 `'180px'` |
| `minWidth` | String/Number | 列最小宽度 | `100` 或 `'100px'` |
| `maxWidth` | String/Number | 列最大宽度 | `300` 或 `'300px'` |
| `align` | String | 对齐方式 | `'center'` |
| `fixed` | String/Boolean | 固定列 | `'left'` 或 `true` |
| `sortable` | Boolean/String | 是否可排序 | `true` 或 `'custom'` |
| `type` | String | 列类型 | `'text'` 或 `'custom'` |
| `formatter` | Function | 单元格格式化函数 | `(row, column, cellValue) => {}` |
| `headerSlot` | String | 表头自定义插槽名 | `'headerSlot'` |
| `slot` | String | 单元格自定义插槽名 | `'action'` |
| `showOverflowTooltip` | Boolean | 内容超出时显示tooltip | `true` |
| `resizable` | Boolean | 是否可调整列宽 | `true` |

## 4. 组件方法

| 方法名 | 参数 | 返回值 | 说明 |
|-------|------|-------|------|
| `init` | bool: Boolean | undefined | 刷新表格数据，bool为true时重置页码 |
| `clearSelection` | 无 | undefined | 清除选择 |
| `echoActiveShow` | data: Array, state: Boolean | undefined | 手动设置选择状态 |
| `toggleRowSelection` | row: Object, selected: Boolean | undefined | 切换行选择状态 |
| `setCurrentRow` | row: Object | undefined | 设置当前行 |
| `getSelectionRows` | 无 | Array | 获取选中行 |
| `getCheckedIds` | 无 | Array | 获取选中行的ID |
| `refresh` | 无 | undefined | 刷新当前页数据 |
| `resetSort` | 无 | undefined | 重置排序 |
| `doLayout` | 无 | undefined | 重新计算布局 |

## 5. 组件事件

| 事件名 | 参数 | 说明 |
|-------|------|------|
| `select` | (ids, rows) | 选择变化时触发，ids为选中ID数组，rows为选中行数据 |
| `row-click` | (row, event, column) | 行点击时触发 |
| `row-dblclick` | (row, event) | 行双击时触发 |
| `sort-change` | (sort) | 排序变化时触发 |
| `page-change` | (page) | 页码变化时触发 |
| `size-change` | (size) | 每页条数变化时触发 |
| `column-width-change` | (column, width, oldWidth) | 列宽变化时触发 |
| `column-visibility-change` | (columns) | 列显示/隐藏变化时触发 |

## 6. 插槽

| 插槽名 | 说明 | 作用域 |
|-------|------|--------|
| `header` | 表格头部插槽 | 无 |
| `footer` | 表格底部插槽 | 无 |
| `[prop]` | 单元格自定义插槽 | scope: { row, column, $index } |
| `header-[prop]` | 表头自定义插槽 | scope: { column } |

## 7. 完整示例

### 7.1 基本用法

```vue
<template>
  <div>
    <bw-table 
      :cols="tableCols" 
      :url="apiUrl"
      :where="searchParams"
      :count="total"
      :select="true"
      :serial="true"
      @select="handleSelect"
      @row-click="handleRowClick"
      ref="bwTable"
    />
  </div>
</template>

<script>
export default {
  data() {
    return {
      apiUrl: '/api/data/list',
      total: 0,
      searchParams: {
        keyword: ''
      },
      tableCols: [
        {
          prop: 'name',
          label: '姓名',
          width: 180,
          sortable: true
        },
        {
          prop: 'age',
          label: '年龄',
          width: 100,
          align: 'center',
          sortable: true
        },
        {
          prop: 'gender',
          label: '性别',
          width: 100,
          align: 'center',
          formatter: (row) => {
            return row.gender === 'male' ? '男' : '女'
          }
        },
        {
          prop: 'email',
          label: '邮箱',
          minWidth: 200
        }
      ]
    }
  },
  methods: {
    handleSelect(ids, rows) {
      console.log('选中行ID:', ids)
      console.log('选中行数据:', rows)
    },
    handleRowClick(row, event, column) {
      console.log('点击行:', row)
    },
    refreshTable() {
      this.$refs.bwTable.init()
    }
  }
}
</script>
```

### 7.2 高级用法（包含自定义列）

```vue
<template>
  <div>
    <bw-table 
      :cols="tableCols" 
      :url="apiUrl"
      :where="searchParams"
      :count="total"
      @select="handleSelect"
      ref="bwTable"
    >
      <template #action="{ row, $index }">
        <el-button size="small" @click="handleEdit(row)">编辑</el-button>
        <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
      </template>
      <template #header-status="{ column }">
        <span>{{ column.label }} <el-tooltip content="状态说明"><i class="el-icon-question"></i></el-tooltip></span>
      </template>
    </bw-table>
  </div>
</template>

<script>
export default {
  data() {
    return {
      apiUrl: '/api/data/list',
      total: 0,
      searchParams: {},
      tableCols: [
        {
          prop: 'name',
          label: '姓名',
          width: 180
        },
        {
          prop: 'status',
          label: '状态',
          width: 120,
          align: 'center',
          headerSlot: 'header-status',
          formatter: (row) => {
            return row.status === 1 ? '启用' : '禁用'
          }
        },
        {
          prop: 'action',
          label: '操作',
          width: 150,
          align: 'center',
          type: 'custom'
        }
      ]
    }
  },
  methods: {
    handleSelect(ids, rows) {
      console.log('选中行:', rows)
    },
    handleEdit(row) {
      console.log('编辑:', row)
    },
    handleDelete(row) {
      this.$confirm('确定删除吗？', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        // 删除逻辑
      }).catch(() => {})
    }
  }
}
</script>
```

## 8. 常见问题及解决方案

### 8.1 表格数据不刷新

**问题**：调用 `init()` 方法后表格数据不刷新

**解决方案**：
- 确保 `url` 属性正确设置
- 检查 `where` 参数是否正确传递
- 验证接口返回的数据格式是否符合要求
- 对于本地数据，确保 `data` 属性已更新

### 8.2 选择功能不工作

**问题**：选择框不显示或选择事件不触发

**解决方案**：
- 确保设置了 `select: true`
- 确保 `rowKey` 属性设置正确，且每行数据都有唯一的ID
- 检查是否有 `@select` 事件监听器

### 8.3 排序功能不工作

**问题**：点击表头排序无反应

**解决方案**：
- 确保列配置中设置了 `sortable: true`
- 对于自定义排序，设置 `sortable: 'custom'` 并监听 `sort-change` 事件
- 检查接口是否支持排序参数

### 8.4 自定义插槽不显示

**问题**：自定义插槽内容不显示

**解决方案**：
- 确保插槽名称与列配置中的 `slot` 或 `headerSlot` 属性一致
- 检查插槽作用域变量是否正确使用
- 确保插槽内容语法正确

## 9. 性能优化

1. **使用虚拟滚动**：对于大数据集，考虑使用 BwVirTable 组件
2. **合理设置列宽**：避免过多的自适应列宽
3. **减少复杂计算**：避免在 formatter 中进行复杂计算
4. **使用分页**：合理设置每页条数，避免一次性加载过多数据
5. **优化接口**：确保接口返回数据速度快，减少前端等待时间
6. **使用缓存**：对于不经常变化的数据，可以考虑使用缓存

## 10. 浏览器兼容性

- 支持所有现代浏览器（Chrome, Firefox, Safari, Edge）
- 支持 IE 11（需要 polyfill）

## 11. 版本历史

| 版本 | 日期 | 变更内容 |
|------|------|----------|
| 1.0.0 | 2023-01-01 | 初始版本 |
| 1.1.0 | 2023-03-15 | 增加列拖拽排序功能 |
| 1.2.0 | 2023-06-20 | 优化分页性能 |
| 1.3.0 | 2023-09-10 | 增加合计行功能 |

## 12. 相关组件

- BwSearch - 搜索表单组件
- BwPopup - 弹窗组件
- BwVirTable - 虚拟滚动表格组件

## 13. 代码仓库

- **组件位置**：`src/components/system/BwTable/index.vue`
- **公共方法**：`src/components/system/BwTable/public/index.js`
- **样式文件**：`src/components/system/BwTable/public/bwTable.scss`