# 页面模板与最佳实践

## 标准页面结构

### 1. 搜索 + 表格 + 弹窗模式

```vue
<template>
  <div class="page-container">
    <!-- 搜索区域 -->
    <div class="search-area">
      <bw-search
        :cols="searchCols"
        :model="searchModel"
        @search="handleSearch"
      >
        <template #btns>
          <el-button type="primary" size="small" @click="handleAdd">
            <i class="el-icon-plus"></i> 新增
          </el-button>
          <el-button size="small" @click="handleImport">
            <i class="el-icon-upload2"></i> 导入
          </el-button>
          <el-button size="small" @click="handleExport">
            <i class="el-icon-download"></i> 导出
          </el-button>
        </template>
      </bw-search>
    </div>

    <!-- 表格区域 -->
    <div class="table-area">
      <bw-table
        :cols="tableCols"
        :url="apiUrl"
        :where="searchModel"
        :count="total"
        :select="true"
        :serial="true"
        @select="handleSelect"
        ref="bwTable"
      >
        <!-- 自定义操作列 -->
        <template #action="scope">
          <el-button size="mini" type="text" @click="handleView(scope.row)">
            查看
          </el-button>
          <el-button size="mini" type="text" @click="handleEdit(scope.row)">
            编辑
          </el-button>
          <el-button size="mini" type="text" class="danger" @click="handleDelete(scope.row)">
            删除
          </el-button>
        </template>
      </bw-table>
    </div>

    <!-- 新增/编辑弹窗 -->
    <bw-popup
      :show="showPopup"
      @update:show="val => showPopup = val"
      :title="popupTitle"
      width="70"
      :showBtn="true"
      @confirm="handleConfirm"
      @cancel="handleCancel"
    >
      <bw-form
        :cols="formCols"
        :model="formModel"
        ref="bwForm"
      />
    </bw-popup>
  </div>
</template>

<script>
/**
 * 页面名称
 * 功能描述
 */
export default {
  name: 'PageName',
  data() {
    return {
      // 搜索配置
      searchModel: {},
      searchCols: [
        { prop: 'name', label: '名称', type: 'text', place: '请输入名称' },
        { prop: 'status', label: '状态', type: 'select', select: [
          { label: '启用', value: 1 },
          { label: '禁用', value: 0 }
        ]},
        { prop: 'dateRange', label: '日期范围', type: 'daterange' }
      ],

      // 表格配置
      tableCols: [
        { prop: 'name', label: '名称', width: 180 },
        { prop: 'status', label: '状态', width: 100,
          formatter: (row) => row.status === 1 ? '启用' : '禁用' },
        { prop: 'createTime', label: '创建时间', width: 180 },
        { prop: 'action', label: '操作', width: 200, type: 'custom', fixed: 'right' }
      ],
      apiUrl: '/api/data/list',
      total: 0,
      selectedRows: [],

      // 弹窗配置
      showPopup: false,
      popupTitle: '',
      formModel: {},
      formCols: [
        { prop: 'name', label: '名称', type: 'text', required: true },
        { prop: 'status', label: '状态', type: 'select', select: [
          { label: '启用', value: 1 },
          { label: '禁用', value: 0 }
        ], required: true },
        { prop: 'remark', label: '备注', type: 'textarea', width: 100 }
      ]
    }
  },
  mounted() {
    // 初始化自定义验证
    this.initCustomValidate()
  },
  methods: {
    /**
     * 初始化自定义验证规则
     */
    initCustomValidate() {
      const col = this.formCols.find(item => item.prop === 'name')
      if (col) {
        col.validate = this.validateName
      }
    },
    /**
     * 名称验证
     * @param {Object} model - 表单数据
     * @param {Object} rule - 验证规则
     * @param {String} value - 字段值
     * @param {Function} callback - 回调函数
     */
    validateName(model, rule, value, callback) {
      if (!value) {
        callback(new Error('请输入名称'))
        return
      }
      if (value.length > 50) {
        callback(new Error('名称不能超过50个字符'))
        return
      }
      callback()
    },
    /**
     * 搜索处理
     * @param {Object} model - 搜索表单数据
     */
    handleSearch(model) {
      this.searchModel = { ...model }
      this.$refs.bwTable.init(true)
    },
    /**
     * 选择变化处理
     * @param {Array} ids - 选中行ID数组
     * @param {Array} rows - 选中行数据
     */
    handleSelect(ids, rows) {
      this.selectedRows = rows
    },
    /**
     * 新增处理
     */
    handleAdd() {
      this.popupTitle = '新增数据'
      this.formModel = {}
      this.showPopup = true
      this.$nextTick(() => {
        this.$refs.bwForm.clearValidate()
      })
    },
    /**
     * 编辑处理
     * @param {Object} row - 行数据
     */
    handleEdit(row) {
      this.popupTitle = '编辑数据'
      this.formModel = { ...row }
      this.showPopup = true
    },
    /**
     * 查看处理
     * @param {Object} row - 行数据
     */
    handleView(row) {
      this.popupTitle = '查看详情'
      this.formModel = { ...row, _readonly: true }
      this.showPopup = true
    },
    /**
     * 删除处理
     * @param {Object} row - 行数据
     */
    handleDelete(row) {
      this.$confirm('确定删除该数据吗？', '警告', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.deleteData(row.id)
      }).catch(() => {})
    },
    /**
     * 删除数据请求
     * @param {Number|String} id - 数据ID
     */
    deleteData(id) {
      request({ url: `/api/data/${id}`, method: 'delete' }).then(() => {
        this.$message.success('删除成功')
        this.$refs.bwTable.init()
      })
    },
    /**
     * 确认提交
     */
    handleConfirm() {
      this.$refs.bwForm.verify((valid) => {
        if (valid) {
          const url = this.formModel.id ? '/api/data/update' : '/api/data/add'
          const method = this.formModel.id ? 'put' : 'post'
          request({ url, method, data: this.formModel }).then(() => {
            this.$message.success('保存成功')
            this.showPopup = false
            this.$refs.bwTable.init()
          })
        }
      })
    },
    /**
     * 取消处理
     */
    handleCancel() {
      this.showPopup = false
    },
    /**
     * 导入处理
     */
    handleImport() {
      // 导入逻辑
    },
    /**
     * 导出处理
     */
    handleExport() {
      // 导出逻辑
    }
  }
}
</script>

<style lang="scss" scoped>
.page-container {
  padding: 20px;
  background-color: #f5f7fa;

  .search-area {
    background-color: #fff;
    padding: 20px;
    border-radius: 4px;
    margin-bottom: 20px;
    box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  }

  .table-area {
    background-color: #fff;
    padding: 20px;
    border-radius: 4px;
    box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  }

  .danger {
    color: #F56C6C;
  }
}
</style>
```

## 最佳实践

### 1. 组件注册

所有系统组件已全局注册，直接使用无需导入。

### 2. 表单验证

- 使用 `required` 属性进行必填验证
- 使用 `validate` 属性进行自定义验证
- 在 `mounted()` 中绑定自定义验证函数

### 3. Vue 2.0 兼容性

- 使用 `:show` + `@update:show` 替代 `v-model:show`
- 表单验证使用回调风格 `verify((valid) => {})`

### 4. 性能优化

- 大数据集（>1000条）使用 `BwVirtualTable` 或 `BwVirtual`
- 使用 `virtualSelect` 替代普通 `select` 处理大选项集

### 5. 权限控制

- 使用 `BwBtn` 包装需要权限控制的按钮
- 权限编码遵循 `模块:操作` 格式，如 `user:add`

### 6. 样式规范

- 使用 `scoped` 样式避免全局污染
- 遵循项目统一的样式规范

### 7. 代码注释

- 每个方法添加 JSDoc 注释
- 复杂逻辑添加行内注释
