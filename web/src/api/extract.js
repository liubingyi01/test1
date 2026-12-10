import request from '@/utils/request'

/**
 * 工程造价信息提取 —— 接口封装（设计 02 §5.1 / §6.3 数据源绑定）
 *
 * 后端：com.bw.test.extract.controller.SwExtractController   （run / overview）
 *       com.bw.test.extract.controller.SwQuotaController    （quota index / load / unmatchedCode）
 *       com.bw.test.extract.controller.SwProposalController （proposal index / load）
 * 说明：全部为 POST + JSON 提交；本模块无文件流接口（导出归 06 模块）。
 */

/**
 * 触发工程信息提取（设计 §5.2.1）
 * @param {Object} data { projectId, mode }
 * @returns {Promise} BwResult<ExtractRunResp>，含 quotaRowCount / proposalRowCount /
 *   unmatchedCodeCount / status / failReason
 */
export const runExtract = (data) => request({
  url: '/extract/run.do',
  method: 'post',
  data
})

/**
 * 提取概览与 50% 阈值警示（设计 §5.2.7）
 * @param {Object} data { projectId }
 * @returns {Promise} BwResult<ExtractOverviewVO>，含 unmatchedRatio / showYellowWarning /
 *   warningText / hasTechPlan
 */
export const extractOverview = (data) => request({
  url: '/extract/overview.do',
  method: 'post',
  data
})

/**
 * 定额条目初始化（下拉选项，设计 §5.2.3 / §6.3）
 * 返回的 data.dicItems 需写入 selectUpdate：sourceTable
 * @param {Object} data 查询条件（可为空对象）
 * @returns {Promise} BwResult<Map>
 */
export const initSwQuotaIndex = (data) => request({
  url: '/extract/quota/index.do',
  method: 'post',
  data
})

/**
 * 定额条目分页查询（设计 §5.2.2）
 * @param {Object} data { projectId, sourceTable, quotaCode, itemName, pageNo, pageSize }
 * @returns {Promise} BwResult<PageResp>
 */
export const loadSwQuota = (data) => request({
  url: '/extract/quota/load.do',
  method: 'post',
  data
})

/**
 * 未取到定额编码的行清单（设计 §5.2.4）
 * @param {Object} data { projectId }
 * @returns {Promise} BwResult<List<UnmatchedCodeVO>>，含 rowNo / sourceTable / itemName / reason
 */
export const loadUnmatchedCode = (data) => request({
  url: '/extract/quota/unmatchedCode.do',
  method: 'post',
  data
})

/**
 * 工作量条目初始化（下拉选项，设计 §5.2.6）
 * 该场景无下拉字段，dicItems 为空；仍调用以保持链路一致
 * @param {Object} data 查询条件（可为空对象）
 * @returns {Promise} BwResult<Map>
 */
export const initSwProposalIndex = (data) => request({
  url: '/extract/proposal/index.do',
  method: 'post',
  data
})

/**
 * 工作量条目分页查询（设计 §5.2.5）
 * @param {Object} data { projectId, workItem, pageNo, pageSize }
 * @returns {Promise} BwResult<PageResp>
 */
export const loadSwProposal = (data) => request({
  url: '/extract/proposal/load.do',
  method: 'post',
  data
})
