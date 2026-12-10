# BwUpload 组件文档

## 1. 组件概述

BwUpload 是一个基于 Element UI 的文件上传组件，支持多种存储后端和上传方式，用于处理文件上传需求。

**主要功能**：
- 支持多种上传方式（本地、阿里云、华为云OBS、MinIO）
- 支持文件夹上传
- 支持文件预览
- 支持上传进度显示
- 支持文件删除
- 支持拖拽上传
- 支持多文件上传

**适用场景**：
- 图片上传
- 文档上传
- 视频上传
- 附件上传
- 批量文件上传

## 2. 组件属性

| 属性名 | 类型 | 默认值 | 说明 |
|-------|------|-------|------|
| `value`/`v-model` | Array | [] | 已上传文件列表 |
| `type` | String | 'localUpload' | 上传类型，可选值：'localUpload', 'aliUpload', 'obsUpload', 'minioUpload', 'uploadFolder' |
| `mainId` | String/Number | '' | 关联的主ID，用于文件关联 |
| `limit` | Number | 0 | 最大上传文件数，0表示无限制 |
| `size` | Number | 0 | 单个文件大小限制（MB），0表示无限制 |
| `accept` | String | '' | 接受的文件类型，例如：'.jpg,.png' |
| `multiple` | Boolean | true | 是否支持多文件上传 |
| `disabled` | Boolean | false | 是否禁用上传 |
| `autoUpload` | Boolean | true | 是否自动上传 |
| `showFileList` | Boolean | true | 是否显示文件列表 |
| `listType` | String | 'text' | 文件列表类型，可选值：'text', 'picture', 'picture-card' |
| `previewFileFun` | Function | null | 自定义文件预览函数 |
| `fileType` | String | '' | 文件类型分类 |
| `apiUrl` | String | '' | 上传接口地址（本地上传） |
| `action` | String | '' | 上传地址（阿里云等） |
| `data` | Object | {} | 上传额外参数 |
| `headers` | Object | {} | 上传请求头 |

## 3. 组件事件

| 事件名 | 参数 | 说明 |
|-------|------|------|
| `change` | fileList: Array | 文件列表变化时触发 |
| `onSuccess` | (response, file, fileList) | 上传成功时触发 |
| `onError` | (error, file, fileList) | 上传失败时触发 |
| `onRemove` | (file, fileList) | 文件删除时触发 |
| `onProgress` | (event, file, fileList) | 上传进度变化时触发 |
| `onPreview` | file: Object | 文件预览时触发 |
| `onExceed` | (files, fileList) | 超过文件数量限制时触发 |

## 4. 组件方法

| 方法名 | 参数 | 返回值 | 说明 |
|-------|------|-------|------|
| `delFileById` | id: String/Number | Promise | 根据ID删除文件 |
| `clearFiles` | 无 | undefined | 清空所有文件 |
| `handleClick` | 无 | undefined | 触发文件选择 |
| `submitUpload` | 无 | undefined | 手动触发上传 |
| `abort` | file: Object | undefined | 中止上传 |

## 5. 支持的上传类型

| 类型 | 说明 | 适用场景 |
|------|------|----------|
| `localUpload` | 本地服务器上传 | 通用文件上传 |
| `aliUpload` | 阿里云OSS上传 | 云存储场景 |
| `obsUpload` | 华为云OBS上传 | 云存储场景 |
| `minioUpload` | MinIO上传 | 私有云存储场景 |
| `uploadFolder` | 文件夹上传 | 批量文件上传 |

## 6. 完整示例

### 6.1 基本用法（本地上传）

```vue
<template>
  <div>
    <bw-upload 
      v-model="fileList"
      :type="'localUpload'"
      :mainId="mainId"
      :limit="5"
      :size="10"
      accept=".jpg,.png,.pdf"
      @change="handleFileChange"
      @onSuccess="handleUploadSuccess"
      @onRemove="handleRemove"
    >
      <el-button size="small" type="primary">选择文件</el-button>
    </bw-upload>
  </div>
</template>

<script>
export default {
  data() {
    return {
      fileList: [],
      mainId: '123'
    }
  },
  methods: {
    handleFileChange(fileList) {
      console.log('文件列表变化:', fileList)
    },
    handleUploadSuccess(response, file, fileList) {
      console.log('上传成功:', response)
    },
    handleRemove(file, fileList) {
      console.log('删除文件:', file)
    }
  }
}
</script>
```

### 6.2 图片上传（带预览）

```vue
<template>
  <div>
    <bw-upload 
      v-model="imageList"
      :type="'localUpload'"
      listType="picture-card"
      accept=".jpg,.jpeg,.png,.gif"
      :size="5"
      :limit="3"
      @onSuccess="handleImageUpload"
    >
      <i class="el-icon-plus"></i>
    </bw-upload>
  </div>
</template>

<script>
export default {
  data() {
    return {
      imageList: []
    }
  },
  methods: {
    handleImageUpload(response, file, fileList) {
      console.log('图片上传成功:', response)
    }
  }
}
</script>
```

### 6.3 阿里云上传

```vue
<template>
  <div>
    <bw-upload 
      v-model="fileList"
      :type="'aliUpload'"
      :action="'https://your-bucket.oss-cn-hangzhou.aliyuncs.com'"
      :data="{
        OSSAccessKeyId: 'your-access-key',
        policy: 'your-policy',
        signature: 'your-signature'
      }"
      @onSuccess="handleUploadSuccess"
    >
      <el-button size="small" type="primary">上传到阿里云</el-button>
    </bw-upload>
  </div>
</template>

<script>
export default {
  data() {
    return {
      fileList: []
    }
  },
  methods: {
    handleUploadSuccess(response, file, fileList) {
      console.log('阿里云上传成功:', response)
    }
  }
}
</script>
```

### 6.4 文件夹上传

```vue
<template>
  <div>
    <bw-upload 
      v-model="fileList"
      :type="'uploadFolder'"
      :mainId="mainId"
      @onSuccess="handleFolderUpload"
    >
      <el-button size="small" type="primary">上传文件夹</el-button>
    </bw-upload>
  </div>
</template>

<script>
export default {
  data() {
    return {
      fileList: [],
      mainId: '456'
    }
  },
  methods: {
    handleFolderUpload(response, file, fileList) {
      console.log('文件夹上传成功:', response)
    }
  }
}
</script>
```

## 7. 常见问题及解决方案

### 7.1 上传失败

**问题**：文件上传失败

**解决方案**：
- 检查上传接口是否正确
- 验证文件大小是否超过限制
- 检查文件类型是否符合要求
- 查看网络连接是否正常
- 检查服务器是否正常运行

### 7.2 文件预览不工作

**问题**：点击文件无法预览

**解决方案**：
- 确保文件类型支持预览
- 检查文件URL是否正确
- 考虑使用 `previewFileFun` 自定义预览函数
- 验证浏览器是否支持该文件类型的预览

### 7.3 文件夹上传不支持

**问题**：无法上传文件夹

**解决方案**：
- 确保使用 `type: 'uploadFolder'`
- 检查浏览器是否支持文件夹上传
- 验证服务器是否支持接收文件夹上传

### 7.4 上传进度不显示

**问题**：上传进度条不显示

**解决方案**：
- 确保 `autoUpload: true`
- 检查服务器是否返回正确的进度信息
- 验证上传接口是否支持进度回调

## 8. 性能优化

1. **合理设置文件大小限制**：避免上传过大的文件影响性能
2. **限制上传文件数量**：根据实际需求设置合理的文件数量限制
3. **使用合适的上传方式**：根据存储需求选择合适的上传类型
4. **优化文件预览**：对于大文件，考虑延迟预览或缩略图预览
5. **使用分片上传**：对于大文件，使用分片上传提高成功率

## 9. 浏览器兼容性

- 支持所有现代浏览器（Chrome, Firefox, Safari, Edge）
- 支持 IE 11（部分功能可能受限）
- 文件夹上传仅支持现代浏览器

## 10. 版本历史

| 版本 | 日期 | 变更内容 |
|------|------|----------|
| 1.0.0 | 2023-01-01 | 初始版本 |
| 1.1.0 | 2023-03-15 | 增加阿里云上传支持 |
| 1.2.0 | 2023-06-20 | 增加华为云OBS上传支持 |
| 1.3.0 | 2023-09-10 | 增加MinIO上传支持 |
| 1.4.0 | 2023-12-01 | 增加文件夹上传功能 |

## 11. 相关组件

- BwForm - 表单组件
- BwPopup - 弹窗组件
- BwTable - 表格组件

## 12. 代码仓库

- **组件位置**：`src/components/system/BwUpload/index.vue`
- **本地上传**：`src/components/system/BwUpload/localUpload/`
- **阿里云上传**：`src/components/system/BwUpload/aliUpload/`
- **华为云OBS上传**：`src/components/system/BwUpload/obsUpload/`
- **MinIO上传**：`src/components/system/BwUpload/minioUpload/`
- **文件夹上传**：`src/components/system/BwUpload/uploadFolder/`