---
name: "web-permission-scanner"
description: "Scans Vue files for button permissions, generates v-permission codes and collects request info. Invoke when user asks to configure button permissions or scan pages for permission codes."
---

# 按钮权限扫描与配置

本 Skill 用于扫描指定目录下的 Vue 文件，自动识别业务按钮、生成权限编码、添加 v-permission 属性，并收集按钮和页面请求信息生成 JSON 配置文件。

## 使用方式

用户执行本 Skill 时，**必须指定目标目录**。例如：

- "对 src/views/techProject 目录执行权限扫描"
- "扫描 src/views/orderManage 下的页面权限"
- "给 src/views/systemPage/user 目录配置按钮权限"

如果用户未指定目录，则**必须询问用户**要扫描的目标目录路径。

## 目录指定规则

1. 用户指定的目录路径为**相对于项目根目录**的路径，例如 `src/views/techProject`
2. 扫描范围仅限于用户指定的目录及其子目录下的 `.vue` 文件
3. 如果指定目录下包含 `systemPage` 或 `example` 子目录，**仍然忽略这些子目录**
4. 如果用户指定的目录本身就是 `systemPage` 或 `example`，需提醒用户确认是否继续

## 权限编码格式

```
v-permission="页面编码_按钮中文转英文_三位随机英文编码"
```

### 编码规则说明

- **页面编码**：对应路由配置中的 `code` 字段，按以下优先级查找确认：
  1. **优先查找路由文件**：在 `src/router/` 目录下查找对应页面的路由配置
  2. **路径推断**：如果找不到路由文件，可根据目录名称推断（如下级目录名 `techProject`）
  3. **自定义配置**：可查看 `src/views/自定义目录名/index.vue` 对应的父级目录作为页面编码
- **按钮中文转英文**：将按钮的中文文本翻译为简洁明了的英文单词，映射关系如下：

| 中文 | 英文 |
|------|------|
| 新增 | add |
| 编辑 | edit |
| 删除 | delete / remove |
| 导入 | import |
| 导出 | export |
| 搜索 | search |
| 重置 | reset |
| 保存 | save |
| 提交 | submit |
| 审核 | audit |
| 审批 | approve |
| 拒绝 | reject |
| 启用 | enable |
| 禁用 | disable |
| 详情 | detail |
| 查看 | view |
| 下载 | download |
| 上传 | upload |
| 刷新 | refresh |
| 同步 | sync |
| 复制 | copy |
| 打印 | print |

- **三位随机编码**：使用小写英文字母生成（如 `abc`、`xyz`、`kqx`），**必须保证在同一页面内唯一**，不同按钮不能使用相同的随机编码

### 示例

- 页面编码：`techProject`
- 按钮中文：`新增` → 英文：`add`
- 随机编码：`abc`
- 最终权限编码：`techProject_add_abc`

## 执行步骤

### 第一步：确认目标目录

1. 获取用户指定的目标目录路径
2. 验证目录是否存在
3. 列出目录下将被扫描的 Vue 文件清单，供用户确认

### 第二步：扫描 Vue 文件

1. 扫描目标目录下所有 `.vue` 文件
2. 识别文件中的业务按钮元素（`el-button`、`a-button` 等）
3. 提取按钮文本或功能描述
4. 查找路由配置文件，获取页面编码（`code` 字段）

### 第三步：生成权限编码并添加 v-permission

1. 为每个按钮生成权限编码
2. 在按钮元素上添加 `v-permission` 属性，值为生成的权限编码
3. 实现示例：
```vue
<el-button type="primary" v-permission="'techProject_add_abc'">新增</el-button>
```

### 第四步：收集请求信息

1. **按钮请求**：分析按钮绑定的点击事件，追踪函数调用链，收集所有 API 请求
   - 首先找到按钮的 `@click` 或 `@[click]` 绑定的方法名（如 `add`、`remove`、`save`）
   - 在 Vue 文件的 `<script>` 部分的 `methods` 中查找该方法定义
   - 从方法中提取所有 `await xxx()` 或 `xxx()` 的 API 调用
2. **表格请求**：从表格组件的 `url` 属性中收集（如 `url="/techProject/list.do"`）
   - 识别 `<bw-table>` 或 `<el-table>` 组件的 `url` 属性
   - 同时检查 `:url` 动态绑定的数据源
3. **页面请求**：收集页面初始化、生命周期钩子（`mounted`、`created`、`onMounted`）中的请求
4. **嵌套请求**：如果按钮调用的方法内部还调用了其他方法，需递归追踪直到找到最终的 API 请求

**为什么要追踪请求**：收集完整的请求信息有助于后端配置对应的权限接口，实现前后端统一的权限控制。

### 第五步：生成 JSON 配置文件

1. JSON 文件生成在**用户指定的目标目录下**，文件名为 `webPermissionClaude.json`
2. 例如用户指定目录为 `src/views/techProject`，则 JSON 文件路径为 `src/views/techProject/webPermissionClaude.json`
3. 如果用户指定目录为 `src/views/orderManage/orderList`，则 JSON 文件路径为 `src/views/orderManage/orderList/webPermissionClaude.json`

### 第六步：生成权限配置报告

向用户输出扫描结果摘要，包括：
- 扫描的文件数量
- 识别的按钮数量
- 生成的权限编码列表
- JSON 文件路径

## JSON 输出格式

```json
{
  "scanDirectory": "src/views/techProject",
  "scanTime": "2026-04-13T10:00:00Z",
  "pages": [
    {
      "page": "techProject",
      "filePath": "src/views/techProject/index.vue",
      "pageRequests": [
        {
          "url": "/api/techProject/list.do",
          "method": "post",
          "type": "table"
        }
      ],
      "buttons": [
        {
          "name": "新增",
          "permission": "techProject_add_abc",
          "requests": [
            {
              "url": "/api/techProject/add.do",
              "method": "post",
              "function": "add"
            }
          ]
        },
        {
          "name": "删除",
          "permission": "techProject_delete_jkl",
          "requests": [
            {
              "url": "/api/techProject/delete.do",
              "method": "post",
              "function": "remove"
            }
          ]
        }
      ]
    }
  ]
}
```

### JSON 字段说明

| 字段 | 说明 |
|------|------|
| `scanDirectory` | 用户指定的扫描目录路径 |
| `scanTime` | 扫描执行时间 |
| `pages` | 页面数组 |
| `pages[].page` | 页面编码（对应路由 code 字段） |
| `pages[].filePath` | Vue 文件相对路径 |
| `pages[].pageRequests` | 页面级请求（表格请求、初始化请求等） |
| `pages[].pageRequests[].url` | 请求 URL |
| `pages[].pageRequests[].method` | 请求方法 |
| `pages[].pageRequests[].type` | 请求类型（table / init / other） |
| `pages[].buttons` | 按钮数组 |
| `pages[].buttons[].name` | 按钮中文名称 |
| `pages[].buttons[].permission` | 权限编码 |
| `pages[].buttons[].requests` | 按钮触发的请求数组 |
| `pages[].buttons[].requests[].url` | 请求 URL |
| `pages[].buttons[].requests[].method` | 请求方法 |
| `pages[].buttons[].requests[].function` | 触发函数名 |

## 注意事项

1. 页面编码应与路由配置中的 `code` 字段保持一致，需主动查找路由文件确认
2. 中文转英文应使用简洁明了的英文单词，优先使用上方映射表中的标准翻译
3. 三位随机英文编码应保证在同一页面内唯一性
4. 不修改 `systemPage` 和 `example` 目录下的文件（除非用户明确指定并确认）
5. 如果按钮已有 `v-permission` 属性，不重复添加，但需在 JSON 中记录现有权限编码
6. 生成的 JSON 文件放在用户指定的目标目录下，而非项目根目录
7. 每个函数方法都要有注释和入参说明（遵循项目编码规范）
