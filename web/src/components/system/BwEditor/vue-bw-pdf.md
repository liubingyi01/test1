# vue-bw-pdf 组件使用文档

> 基于 PDF.js 的 Vue 2 PDF 预览组件，提供完整的 PDF 文档查看、导航、缩放、搜索等功能

## 1. 安装

```bash
npm install vue-bw-pdf@0.1.7
# 或
pnpm add vue-bw-pdf@0.1.7
```

---

## 2. 组件概述

`vue-bw-pdf` 是一个基于 Mozilla PDF.js 的 Vue 2 PDF 预览组件，封装了完整的 PDF 查看功能，提供开箱即用的解决方案。

### 核心功能

- 📄 **PDF 预览**：支持在线预览 PDF 文件
- 🔍 **内容检索**：支持关键字搜索和高亮显示
- 📌 **信息标注**：支持批量标注和区域标记
- 🔎 **缩放控制**：支持放大、缩小、重置视图
- 💾 **文件导出**：支持下载和打印 PDF 文件
- 🛡️ **安全解析**：支持忽略 PDF 中的脚本执行

### 适用场景

- 文档管理系统中的文件预览
- 合同、报告等文档的在线查看
- 需要标注和批注的文档审阅
- 电子书阅读器开发
---

## 3. 快速开始

```vue
<template>
  <div>
    <vue-bw-pdf :pdf="pdfUrl" ref="pdfPreview"></vue-bw-pdf>
  </div>
</template>

<script>
import vueBwPdf from 'vue-bw-pdf'

export default {
  components: {
    vueBwPdf
  },
  data() {
    return {
      pdfUrl: 'https://example.com/document.pdf'
    }
  }
}
</script>
```

---

## 4. API 参考

### 4.1 组件属性

| 属性名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `pdf` | `String \| ArrayBuffer` | `''` | PDF 文件地址或 ArrayBuffer 数据 |
| `config` | `Object` | `{}` | 工具栏显示规则配置 |
| `theme` | `String` | `'light'` | 主题模式：`'light'` 或 `'dark'`，会自动回退到缓存主题或系统主题 |
| `fileName` | `String` | `''` | 下载时的文件名，会覆盖 PDF.js 默认的文件名 |
| `pageScale` | `Number` | `-` | 默认缩放比例，通过 `AppOptions.set("defaultZoomValue", pageScale)` 设置 |
| `pageNumber` | `Number` | `-` | 初始页码，页面渲染完成后自动跳转到该页 |
| `isEvalSupported` | `Boolean` | `true` | 是否允许解析 PDF 内容中的脚本，建议设为 `false` 以提高安全性 |

### 4.2 组件事件

| 事件名 | 参数 | 说明 | 触发时机 |
|--------|------|------|----------|
| `open` | `pdfApp: Object` | PDF 应用实例对象 | PDF 文件加载完成时触发 |
| `pages-rendered` | `pdfApp: Object` | PDF 应用实例对象 | 所有页面渲染完成后触发 |

### 4.3 实例方法

通过 `this.$refs.pdfPreview.businessUtils()` 获取工具实例：

```javascript
const utils = this.$refs.pdfPreview.businessUtils()
```

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `batchLabelingFn` | `(page: Number, rects: Array, callBack?: Function)` | `void` | 批量标注功能，在指定页码的指定坐标区域添加标注 |
| `goToPageFn` | `(page: Number)` | `void` | 跳转到指定页码 |
| `goToPageDestFn` | `(dest: Object)` | `void` | 根据目录 dest 对象跳转到对应位置 |
| `searchTargetPageTextFn` | `(page: Number, strList: Array, beforeCallBack?: Function)` | `void` | 跳转到指定页码并匹配关键字，高亮显示匹配内容 |
| `clearAllSpanMarksFn` | `(container: HTMLElement)` | `void` | 清空所有关键字匹配的高亮标记 |

#### 方法详细说明

##### batchLabelingFn

批量标注功能，用于在指定页码的指定坐标区域添加标注框。

**参数说明：**
- `page` (Number)：页码，从 1 开始
- `rects` (Array)：坐标数组，每个元素为 `[x1, y1, x2, y2]`，表示标注区域的左上角和右下角坐标
- `callBack` (Function, 可选)：标注完成后的回调函数

**示例：**
```javascript
utils.batchLabelingFn(1, [[100, 100, 200, 300], [200, 200, 300, 300]], () => {
  console.log('标注完成')
})
```

##### goToPageFn

跳转到指定页码。

**参数说明：**
- `page` (Number)：目标页码，从 1 开始

**示例：**
```javascript
utils.goToPageFn(5) // 跳转到第 5 页
```

##### goToPageDestFn

根据目录 dest 对象跳转到对应位置。

**参数说明：**
- `dest` (Object)：目录对象，通常从 `getOutline()` 获取

**示例：**
```javascript
const outline = await this.pdfRef.pdfDocument.getOutline()
utils.goToPageDestFn(outline[0].dest)
```

##### searchTargetPageTextFn

跳转到指定页码并匹配关键字，高亮显示匹配内容。

**参数说明：**
- `page` (Number)：目标页码，从 1 开始
- `strList` (Array)：关键字数组，需要匹配的关键字列表
- `beforeCallBack` (Function, 可选)：匹配前的回调函数

**示例：**
```javascript
utils.searchTargetPageTextFn(1, ['关键字1', '关键字2'], () => {
  console.log('开始匹配')
})
```

##### clearAllSpanMarksFn

清空所有关键字匹配的高亮标记。

**参数说明：**
- `container` (HTMLElement)：对应的 DOM 容器元素

**示例：**
```javascript
const container = document.getElementById('viewerContainer')
utils.clearAllSpanMarksFn(container)
```

---

## 5. 使用示例

### 5.1 基础用法

最简单的 PDF 预览场景：

```vue
<template>
  <vue-bw-pdf :pdf="pdfUrl" ref="pdfPreview"></vue-bw-pdf>
</template>

<script>
import vueBwPdf from 'vue-bw-pdf'

export default {
  components: {
    vueBwPdf
  },
  data() {
    return {
      pdfUrl: 'https://example.com/document.pdf'
    }
  }
}
</script>
```

### 5.2 完整用法

包含所有配置项和事件监听的完整示例：

```vue
<template>
  <vue-bw-pdf 
    :pdf="pdfUrl"
    :pageNumber="currentPage"
    :page-scale="scale"
    :is-eval-supported="false"
    :file-name="fileName"
    :theme="theme"
    ref="pdfPreview"
    @open="onPdfOpen"
    @pages-rendered="onPagesRendered"
  ></vue-bw-pdf>
</template>

<script>
import vueBwPdf from 'vue-bw-pdf'

export default {
  components: {
    vueBwPdf
  },
  data() {
    return {
      pdfRef: null,
      pdfUrl: 'https://example.com/document.pdf',
      currentPage: 1,
      scale: 1.0,
      fileName: 'document.pdf',
      theme: 'light'
    }
  },
  methods: {
    onPdfOpen(pdfApp) {
      this.pdfRef = pdfApp
      console.log('PDF 已加载，总页数:', pdfApp.pagesCount)
    },

    onPagesRendered(pdfApp) {
      console.log('页面渲染完成')
    }
  }
}
</script>
```

### 5.3 批量标注

在 PDF 指定区域添加标注框：

```vue
<template>
  <div>
    <vue-bw-pdf :pdf="pdfUrl" ref="pdfPreview"></vue-bw-pdf>
    <button @click="addLabels">添加标注</button>
  </div>
</template>

<script>
import vueBwPdf from 'vue-bw-pdf'

export default {
  components: {
    vueBwPdf
  },
  data() {
    return {
      pdfUrl: 'https://example.com/document.pdf'
    }
  },
  methods: {
    addLabels() {
      const utils = this.$refs.pdfPreview.businessUtils()
      if (!utils) return

      const page = 1
      const rects = [
        [100, 100, 200, 300],
        [200, 200, 300, 300]
      ]

      utils.batchLabelingFn(page, rects, () => {
        console.log('标注完成')
      })
    }
  }
}
</script>
```

### 5.4 关键字搜索

在指定页面搜索并高亮关键字：

```vue
<template>
  <div>
    <vue-bw-pdf :pdf="pdfUrl" ref="pdfPreview"></vue-bw-pdf>
    <button @click="searchKeywords">搜索关键字</button>
    <button @click="clearHighlights">清除高亮</button>
  </div>
</template>

<script>
import vueBwPdf from 'vue-bw-pdf'

export default {
  components: {
    vueBwPdf
  },
  data() {
    return {
      pdfUrl: 'https://example.com/document.pdf'
    }
  },
  methods: {
    searchKeywords() {
      const utils = this.$refs.pdfPreview.businessUtils()
      if (!utils) return

      const page = 1
      const keywords = ['关键字1', '关键字2']

      utils.searchTargetPageTextFn(page, keywords, () => {
        console.log('开始匹配关键字')
      })
    },

    clearHighlights() {
      const utils = this.$refs.pdfPreview.businessUtils()
      if (!utils) return

      const container = document.getElementById('viewerContainer')
      utils.clearAllSpanMarksFn(container)
    }
  }
}
</script>
```

---

## 6. 常见问题

### 6.1 如何获取 PDF 总页数？

```javascript
async onPdfOpen(pdfApp) {
  const totalPages = pdfApp.pagesCount
  console.log('总页数:', totalPages)
}
```

### 6.2 如何跳转到指定页码？

**方法一：使用 businessUtils**
```javascript
const utils = this.$refs.pdfPreview.businessUtils()
utils.goToPageFn(pageNumber)
```

**方法二：直接设置 page 属性**
```javascript
this.pdfRef.pdfThumbnailViewer.linkService.page = pageNumber
```

### 6.3 如何实现缩放功能？

```javascript
methods: {
  zoomIn() {
    this.pdfRef.eventBus._listeners.zoomin.at(-1).listener()
  },

  zoomOut() {
    this.pdfRef.eventBus._listeners.zoomout.at(-1).listener()
  },

  resetZoom() {
    this.pdfRef.eventBus._listeners.zoomreset.at(-1).listener()
  }
}
```

### 6.4 如何获取 PDF 目录/大纲？

```javascript
async getOutline() {
  const outline = await this.pdfRef.pdfDocument.getOutline()
  return outline
}
```

### 6.5 如何跳转到目录中的某个位置？

```javascript
async goToDestination(dest) {
  this.pdfRef.pdfThumbnailViewer.linkService.goToDestination(dest)
}
```

### 6.6 如何打开搜索功能？

```javascript
openSearch() {
  if (!this.pdfRef.findBar.opened) {
    this.pdfRef.findBar.open()
  }
}
```

### 6.7 如何下载 PDF？

```javascript
downloadPdf() {
  this.pdfRef.eventBus._listeners.download.at(-1).listener()
}
```

### 6.8 如何监听页面滚动？

```javascript
initScrollListener() {
  const viewerContainer = document.getElementById('viewerContainer')
  viewerContainer.onscroll = () => {
    console.log('当前页码:', this.pdfRef.page)
  }
}
```

---

## 7. 注意事项

### 7.1 安全性建议

- 建议将 `isEvalSupported` 设置为 `false`，以防止 PDF 中的恶意脚本执行
- 对于来自外部源的 PDF 文件，务必进行安全验证

### 7.2 兼容性

- 组件基于 Vue 2.x 开发
- 需要浏览器支持 PDF.js 所需的现代 JavaScript 特性
- 建议在 Chrome、Firefox、Edge 等现代浏览器中使用

---