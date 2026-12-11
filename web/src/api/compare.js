import request from '@/utils/request';

/**
 * 作业对比分析 —— 接口封装（设计 05 §5.1 / §6.3 数据源绑定）
 *
 * 后端：com.bw.test.compare.controller.SwCompareDetailController
 *       （run / detail load / detail index / detail saveReason / threshold / detail overThreshold）
 *       com.bw.test.compare.controller.SwCompareSummaryController（summary index / load）
 * 说明：全部为 POST；本模块无文件流接口（导出归 06 模块）。
 */

/**
 * 触发对比分析与阈值标记（设计 §5.2.1）
 * @param {Object} data { projectId, threshold }
 * @returns {Promise} BwResult<CompareRunResp>，含 detailCount / overThresholdCount /
 *   insufficientCount / summaryRows / thresholdUsed / thresholdFallback / status / message
 */
export const runCompare = (data) => request({
  url: '/compare/run.do',
  method: 'post',
  params: data
});

/**
 * 对比明细初始化（下拉选项，设计 §5.2.3 / §6.3）
 * 返回的 data.dicItems 需写入 selectUpdate：thresholdFlag / hitDimension
 * @param {Object} data 查询条件（可为空对象）
 * @returns {Promise} BwResult<Map>
 */
export const initSwCompareDetailIndex = (data) => request({
  url: '/compare/detail/index.do',
  method: 'post',
  data: data || {}
});

/**
 * 对比明细分页查询（设计 §5.2.2）
 * @param {Object} data { projectId, thresholdFlag, hitDimension, jobName, quotaCode,
 *   pageNo, pageSize }
 * @returns {Promise} BwResult<PageResp<CompareDetailVO>>
 */
export const loadSwCompareDetail = (data) => request({
  url: '/compare/detail/load.do',
  method: 'post',
  data
});

/**
 * 保存差异原因（设计 §5.2.6，乐观锁）
 * @param {Object} data { id, diffReason, version }
 * @returns {Promise} BwResult<CompareDetailVO>（最新行数据，含新 version）；
 *   失败时 code 为 SW_DETAIL_NOT_FOUND / SW_NOT_OVER_THRESHOLD / SW_REASON_TOO_LONG /
 *   SW_REASON_BLANK / SW_REASON_VERSION_CONFLICT
 */
export const saveCompareReason = (data) => request({
  url: '/compare/detail/saveReason.do',
  method: 'post',
  data
});

/**
 * 阈值配置读取（设计 §5.2.7）
 * @returns {Promise} BwResult<ThresholdVO>，含 threshold / fallback / message
 */
export const loadCompareThreshold = () => request({
  url: '/compare/threshold.do',
  method: 'post'
});

/**
 * 超阈值明细清单（设计 §5.2.8）
 * @param {Object} data { projectId }
 * @returns {Promise} BwResult<List<CompareDetailVO>>；无超阈值记录时为空数组
 */
export const loadCompareOverThreshold = (data) => request({
  url: '/compare/detail/overThreshold.do',
  method: 'post',
  params: data
});

/**
 * 成本汇总初始化（下拉选项，设计 §5.2.5 / §6.3）
 * 返回的 data.dicItems 需写入 selectUpdate：summaryType
 * @param {Object} data 查询条件（可为空对象）
 * @returns {Promise} BwResult<Map>
 */
export const initSwCompareSummaryIndex = (data) => request({
  url: '/compare/summary/index.do',
  method: 'post',
  data: data || {}
});

/**
 * 成本汇总分页查询（设计 §5.2.4）
 * @param {Object} data { projectId, summaryType, projectName, pageNo, pageSize }
 * @returns {Promise} BwResult<PageResp<CostSummaryVO>>
 */
export const loadSwCompareSummary = (data) => request({
  url: '/compare/summary/load.do',
  method: 'post',
  data
});
