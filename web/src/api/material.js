import request from '@/utils/request';

/**
 * 装置性材料匹配 —— 接口封装（设计 04 §5.1 / §6.3 数据源绑定）
 *
 * 后端：com.bw.test.material.controller.SwMaterialItemController（run / item / summary / candidates）
 *       com.bw.test.material.controller.SwMaterialPriceRefController（price index / load）
 * 说明：全部为 POST + JSON 提交；本模块无文件流接口（导出归 06 模块）。
 */

/**
 * 触发材料识别与匹配（设计 §5.2.1）
 * @param {Object} data { projectId, mode }
 * @returns {Promise} BwResult<MaterialRunResp>，含 identifiedCount / matchedCount /
 *   unmatchedCount / level2MatchedCount / excludedCount / status / failReason
 */
export const runMaterial = (data) => request({
  url: '/material/run.do',
  method: 'post',
  params: data
});

/**
 * 材料明细初始化（下拉选项，设计 §5.2.3 / §6.3）
 * 返回的 data.dicItems 需写入 selectUpdate：matchStatus / sourceTable
 * @param {Object} data 查询条件（可为空对象）
 * @returns {Promise} BwResult<Map>
 */
export const initSwMaterialItemIndex = (data) => request({
  url: '/material/item/index.do',
  method: 'post',
  data: data || {}
});

/**
 * 材料明细分页查询（设计 §5.2.2）
 * @param {Object} data { projectId, matchStatus, sourceTable, materialName, matchedName,
 *   pageNo, pageSize }
 * @returns {Promise} BwResult<PageResp>
 */
export const loadSwMaterialItem = (data) => request({
  url: '/material/item/load.do',
  method: 'post',
  data
});

/**
 * 未匹配材料清单（设计 §5.2.4）
 * @param {Object} data { projectId }
 * @returns {Promise} BwResult<List<MaterialUnmatchedVO>>，含 materialName / unit / quantity /
 *   reason / dataIssue
 */
export const loadMaterialUnmatched = (data) => request({
  url: '/material/item/unmatched.do',
  method: 'post',
  params: data
});

/**
 * 材料匹配汇总（设计 §5.2.5）
 * @param {Object} data { projectId }
 * @returns {Promise} BwResult<MaterialSummaryVO>，含 totalRows / matchedRows / unmatchedRows /
 *   level2Rows / engineerTotal / stdTotal / priceDiffTotal
 */
export const loadMaterialSummary = (data) => request({
  url: '/material/summary.do',
  method: 'post',
  params: data
});

/**
 * 材料候选查看（设计 §5.2.6）
 * @param {Object} data { itemId }
 * @returns {Promise} BwResult<List<MaterialCandidateVO>>，含 matchedName / specModel / unit /
 *   stdPrice / selected
 */
export const loadMaterialCandidates = (data) => request({
  url: '/material/item/candidates.do',
  method: 'post',
  params: data
});

/**
 * 价格库初始化（下拉选项，设计 §5.2.7）
 * 该场景三个筛选字段均为文本输入，dicItems 为空；仍调用以保持链路一致
 * @param {Object} data 查询条件（可为空对象）
 * @returns {Promise} BwResult<Map>
 */
export const initSwMaterialPriceIndex = (data) => request({
  url: '/material/price/index.do',
  method: 'post',
  data: data || {}
});

/**
 * 价格库分页查询（只读，设计 §5.2.7）
 * @param {Object} data { categoryL1, categoryL2, specModel, materialName, pageNo, pageSize }
 * @returns {Promise} BwResult<PageResp>
 */
export const loadSwMaterialPrice = (data) => request({
  url: '/material/price/load.do',
  method: 'post',
  data
});
