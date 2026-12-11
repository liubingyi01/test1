import request from '@/utils/request';

/**
 * 对比成果输出 —— 接口封装（设计 06 §5.1 接口清单 / §6.3 数据源绑定）
 *
 * 后端：com.bw.test.result.controller.SwResultController
 *       （index / compare load / material load / exportableProjects / exportBatch / exportOne / exportProgress）
 * 说明：全部为 POST + JSON 体；两个导出接口为文件流（responseType: 'blob'），
 * 经 request.js 响应拦截器（第 68~123 行）包装后返回 { blob, fileName }，
 * 异步任务场景下 blob 内是 JSON 对象而非 Blob（详见 exportSwResultBatch 注释）。
 */

/**
 * 成果页初始化：下拉选项 + 工程状态（设计 §5.2.6）
 * @param {Object} data { projectId }
 * @returns {Promise} BwResult<ResultIndexVO>：
 *   dicItems —— 数组（BwDicItems 形态），元素 { name, values }，
 *     name 取值 thresholdFlag / hitDimension / costFileType / matchStatus / processStatus，
 *     页面按 compare/detail 页既有 idiom 遍历写入 selectUpdate[name]；
 *   projectStatus / projectStatusName / failReason / progress —— 工程处理状态；
 *   canViewReport —— 是否可展示报表（false 时两个页签不请求数据）；
 *   canExport —— 是否可导出（false 时两个导出按钮置灰）
 */
export const initSwResultIndex = (data) => request({
  url: '/result/index.do',
  method: 'post',
  data
});

/**
 * 作业对比汇总表中分页查询（设计 §5.2.1，只查不算，BR-002）
 * @param {Object} data { projectId, thresholdFlag, hitDimension, costFileType, pageSize, pageOffset }
 *   分页参数由 bw-table 的 payload 原样透传（pageOffset 即页码；后端同时接受 pageNo，前端不改名）
 * @returns {Promise} BwResult<PageResp<ResultCompareVO>>（data.items / data.count）
 */
export const loadSwResultCompare = (data) => request({
  url: '/result/compare/load.do',
  method: 'post',
  data
});

/**
 * 装置性材料明细分页查询（设计 §5.2.2）
 * @param {Object} data { projectId, matchStatus, materialName, pageSize, pageOffset }
 *   分页参数同上，由 bw-table payload 原样透传
 * @returns {Promise} BwResult<PageResp<ResultMaterialVO>>（data.items / data.count）
 */
export const loadSwResultMaterial = (data) => request({
  url: '/result/material/load.do',
  method: 'post',
  data
});

/**
 * 可导出工程清单（设计 §5.2.7，批量导出弹窗「手工勾选」数据源）
 * @param {Object} data { projectName, pageSize, pageOffset } 工程名模糊，分页同上透传
 * @returns {Promise} BwResult<PageResp<ExportableProjectVO>>，
 *   行含 projectId / projectName / processStatus / matchedJobCount / selectable
 *   （selectable = 已完成 且 已匹配作业数>0，false 的行前端置灰不可勾选）
 */
export const queryExportableProjects = (data) => request({
  url: '/result/exportableProjects.do',
  method: 'post',
  data
});

/**
 * 批量导出（文件流，设计 §5.2.3）
 * @param {Object} data { exportScope, projectIds, filterThresholdFlag, filterHitDimension, filterCostFileType }
 *   exportScope：ALL 全部已完成工程 / FILTERED 当前筛选结果 / MANUAL 手工勾选
 * @returns {Promise} 双语义返回（均为 request.js 拦截器 blob 分支的既有行为，非后端新契约）：
 *   1) 同步出文件 → { blob: Blob, fileName: 响应头文件名 }，asyncExport 直接落盘；
 *   2) 工程数 > 50 转后台 → HTTP 200 + JSON {"code":"0", data: ExportProgressVO}，
 *      拦截器仍走下载分支，blob 字段里是【已解析的 JSON 对象】、fileName 为 undefined，
 *      页面据此识别异步任务并开始轮询 querySwResultProgress；
 *   3) 校验失败（HTTP 200 + code:"1"）→ 拦截器已弹错并 reject，页面 catch 兜住即可；
 *   4) 导出异常（HTTP 500）→ 拦截器已弹错，页面拿到 falsy / 无 blob 字段的值，判空直接返回
 */
export const exportSwResultBatch = (data) => request({
  url: '/result/exportBatch.do',
  method: 'post',
  data,
  responseType: 'blob'
});

/**
 * 单工程导出（文件流，设计 §5.2.5）
 * @param {Object} data { projectId, exportContents, filterThresholdFlag, filterHitDimension, filterMatchStatus }
 *   exportContents：COMPARE / MATERIAL 的数组，至少一项（BR-006：未勾选的表不生成 Sheet）
 * @returns {Promise} 同 exportSwResultBatch 的双语义说明（本接口按契约为同步文件流，
 *   空数据仍出文件，文件名带「_无对比数据」标记，见设计 §7.2）
 */
export const exportSwResultOne = (data) => request({
  url: '/result/exportOne.do',
  method: 'post',
  data,
  responseType: 'blob'
});

/**
 * 导出任务进度查询（设计 §5.2.4，异步导出轮询用）
 * @param {Object} data { taskId }
 * @returns {Promise} BwResult<ExportProgressVO>：
 *   taskId / status(RUNNING|DONE|FAILED) / total / done / percent /
 *   fileName / downloadUrl / attId / message；
 *   DONE 后取 attId 走 downloadExportFile 从框架附件接口取文件
 */
export const querySwResultProgress = (data) => request({
  url: '/result/exportProgress.do',
  method: 'post',
  data
});

/**
 * 异步导出完成后的附件下载（设计 §5.2.4：后台任务完成后落库 bw_attr_file，
 * 走框架公共附件下载接口 /sys/att/download.do，authConfig.xml:31 白名单）
 *
 * 走法与 BwUpload 的既有 idiom 一致（bwUpload.vue downFile）：
 * url 前缀取 config/index.js:94 的 uploadUrl（`${apis}/sys/att/`）。
 * @param {String} attId 附件 ID（ExportProgressVO.attId）
 * @returns {Promise} { blob, fileName }（request.js 拦截器 download.do 分支的包装结构）
 */
export const downloadExportFile = (attId) => request({
  url: '/sys/att/download.do',
  method: 'post',
  data: { id: attId },
  responseType: 'blob'
});
