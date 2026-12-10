# BW Vue 框架组件详细文档

## 1. BwForm - 表单组件

### 基本用法

```vue
<bw-form :cols="formCols" :model="formModel" ref="bwForm" @change="handleChange">
  <template #btns>
    <!-- 自定义按钮区域 -->
  </template>
  <template #customProp>
    <!-- 自定义表单项插槽 -->
  </template>
</bw-form>
```

### cols 配置项

| 属性 | 类型 | 说明 |
|------|------|------|
| prop | String | 字段名称，对应 model 中的 key |
| label | String | 标签文本 |
| type | String | 字段类型 |
| required | Boolean | 是否必填 |
| validate | Function | 自定义验证函数 |
| select | Array | 下拉选项 [{label, value}] |
| disabled | Boolean | 是否禁用 |
| width | Number/String | 宽度 |

### type 字段类型

- `text` - 文本输入框
- `password` - 密码输入框
- `textarea` - 文本域
- `number` - 整数输入框
- `floatNum` - 小数输入框
- `date` - 日期选择器
- `month` - 月份选择器
- `year` - 年份选择器
- `select` - 下拉选择
- `virtualSelect` - 虚拟滚动下拉（大数据集）
- `file` - 文件上传
- `checkBox` - 复选框组
- `radio` - 单选框组
- `editor` - 富文本编辑器
- `custom` - 自定义插槽

### 方法

```javascript
// 验证表单
this.$refs.bwForm.verify((valid) => {
  if (valid) {
    console.log('验证通过')
  }
})

// 清除特定字段验证
this.$refs.bwForm.clearValidate('fieldName')

// 重置整个表单
this.$refs.bwForm.resetFields()
```

### 自定义验证示例

```javascript
export default {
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
}
```

---

## 2. BwTable - 表格组件

### 基本用法

```vue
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
>
  <template #customProp="scope">
    <el-button @click="handleAction(scope.row)">操作</el-button>
  </template>
</bw-table>
```

### cols 配置项

| 属性 | 类型 | 说明 |
|------|------|------|
| prop | String | 字段名称 |
| label | String | 列标题 |
| width | Number/String | 列宽度 |
| align | String | 对齐方式 (left/center/right) |
| fixed | Boolean/String | 固定列 (true/false/left/right) |
| sortable | Boolean | 是否可排序 |
| type | String | 列类型 (text/custom/merge) |
| headerSlot | String | 自定义表头插槽名 |

### 属性

| 属性 | 类型 | 说明 |
|------|------|------|
| url | String | 数据 API 端点 |
| where | Object | 查询参数 |
| data | Array | 本地数据（替代 url） |
| count | Number | 总条数（用于分页） |
| pageSize | Number | 每页条数 |
| select | Boolean | 显示选择复选框 |
| serial | Boolean | 显示序号列 |
| height | Number/String | 表格高度 |

### 方法

```javascript
// 刷新表格
this.$refs.bwTable.init(true) // true 表示重置分页

// 清除选择
this.$refs.bwTable.clearSelection()

// 手动选中某行
this.$refs.bwTable.echoActiveShow([rowData], true)
```

---

## 3. BwSearch - 搜索组件

### 基本用法

```vue
<bw-search
  :cols="searchCols"
  :model="searchModel"
  :foldNum="3"
  @search="handleSearch"
>
  <template #btns>
    <!-- 自定义按钮 -->
  </template>
</bw-search>
```

### 属性

| 属性 | 类型 | 说明 |
|------|------|------|
| cols | Array | 搜索字段配置 |
| model | Object | 搜索表单数据 |
| foldNum | Number | 默认显示的字段数量 |

### 方法

```javascript
// 触发搜索
this.$refs.bwSearch.search()

// 重置搜索条件
this.$refs.bwSearch.reset()

// 验证搜索表单
this.$refs.bwSearch.verify()
```

---

## 4. BwPopup - 弹窗组件

### 基本用法

```vue
<bw-popup
  :show="showPopup"
  @update:show="val => showPopup = val"
  :title="popupTitle"
  :width="60"
  :showBtn="true"
  :fullType="true"
  @confirm="handleConfirm"
  @cancel="handleCancel"
  :beforeClose="beforeClose"
>
  <!-- 弹窗内容 -->
</bw-popup>
```

### 属性

| 属性 | 类型 | 说明 |
|------|------|------|
| show | Boolean | 显示/隐藏弹窗 |
| title | String | 弹窗标题 |
| width | Number/String | 宽度 (百分比或像素) |
| showBtn | Boolean | 显示默认按钮 |
| fullType | Boolean | 启用全屏 |
| beforeClose | Function | 关闭前回调 |

### 事件

- `confirm` - 确认按钮点击
- `cancel` - 取消按钮点击
- `update:show` - 显示状态变化

---

## 5. BwUpload - 上传组件

### 基本用法

```vue
<bw-upload
  v-model="fileList"
  :type="'localUpload'"
  :mainId="mainId"
  @change="handleFileChange"
  @onSuccess="handleUploadSuccess"
  @onRemove="handleRemove"
>
  <el-button size="small" type="primary">选择文件</el-button>
</bw-upload>
```

### 属性

| 属性 | 类型 | 说明 |
|------|------|------|
| type | String | 上传类型 |
| mainId | String/Number | 关联的主ID |
| previewFileFun | Function | 自定义预览函数 |

### 上传类型

- `localUpload` - 本地上传
- `aliUpload` - 阿里云 OSS
- `obsUpload` - 华为云 OBS
- `minioUpload` - MinIO
- `uploadFolder` - 文件夹上传

### 方法

```javascript
// 通过ID删除文件
this.$refs.upload.delFileById(id)

// 清除所有文件
this.$refs.upload.clearFiles()

// 触发文件选择
this.$refs.upload.handleClick()
```

---

## 6. BwBtn - 权限按钮

### 基本用法

```vue
<bw-btn
  :permission="'user:add'"
  type="primary"
  size="small"
  @click="handleClick"
>
  新增用户
</bw-btn>
```

### 属性

- `permission` - 权限编码，控制按钮显示隐藏

---

## 7. BwVirtual - 虚拟列表组件

### 基本用法

```vue
<bw-virtual
  :data="listData"
  :height="400"
  :itemHeight="50"
>
  <template #default="{ item, index }">
    <div class="list-item">{{ item.name }}</div>
  </template>
</bw-virtual>
```

### 属性

| 属性 | 类型 | 说明 |
|------|------|------|
| data | Array | 列表数据 |
| height | Number | 容器高度 |
| itemHeight | Number | 项高度 |

---

## 8. BwVirtualTable - 虚拟表格组件

### 基本用法

```vue
<bw-virtual-table
  :cols="tableCols"
  :data="tableData"
  :height="400"
>
  <template #customProp="scope">
    <!-- 自定义列内容 -->
  </template>
</bw-virtual-table>
```

适用于大数据集（万级以上）的表格渲染优化。
