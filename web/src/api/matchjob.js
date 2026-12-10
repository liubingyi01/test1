import request from '@/utils/request'

/**
 * 标准作业条目匹配 —— 接口封装（设计 03 §5.1 / §6.3 数据源绑定）
 *
 * 后端：com.bw.test.matchjob.controller.SwJobMatchController   （run / match load / unmatched / candidates / summary）
 *       com.bw.test.matchjob.controller.SwStdJobRefController  （stdJob index / load）
 * 说明：全部为 POST + JSON 提交；本模块无文件流接口（导出归 06 模块）。
 */

/**
 * 触发作业匹配（设计 §5.2.1）
 * @param {Object} data { projectId, mode }
 * @returns {Promise} BwResult<MatchRunResp>，含 matchedCount / unmatchedCount /
 *   multiCandidateCount / status / failReason
 */
export const runMatch = (data) => request({
  url: '/matchjob/run.do',
  method: 'post',
  params: data
})

/**
 * 匹配结果初始化（下拉选项，设计 §5.2.3 / §6.3）
 * 返回的 data.dicItems 需写入 selectUpdate：sourceType、matchStatus
 * @param {Object} data 查询条件（可为空对象）
 * @returns {Promise} BwResult<Map>
 */
export const initSwJobMatchIndex = (data) => request({
  url: '/matchjob/match/index.do',
  method: 'post',
  data
})

/**
 * 匹配结果分页查询（设计 §5.2.2）
 * @param {Object} data { projectId, sourceType, matchStatus, sourceCode, sourceName,
 *   candidateMoreThanOne, pageNo, pageSize }
 * @returns {Promise} BwResult<PageResp>
 */
export const loadSwJobMatch = (data) => request({
  url: '/matchjob/match/load.do',
  method: 'post',
  data
})

/**
 * 未匹配条目清单（设计 §5.2.4）
 * @param {Object} data { projectId, sourceType }
 * @returns {Promise} BwResult<List<UnmatchedVO>>，含 sourceType / sourceCode /
 *   sourceName / unmatchReason / dataIssue
 */
export const loadUnmatched = (data) => request({
  url: '/matchjob/match/unmatched.do',
  method: 'post',
  params: data
})

/**
 * 候选条目查看（设计 §5.2.5）
 * @param {Object} data { matchId }
 * @returns {Promise} BwResult<List<CandidateVO>>，含 jobId / jobCode / jobName /
 *   voltageLevel / deviceType / 四维基准 / selected
 */
export const loadCandidates = (data) => request({
  url: '/matchjob/match/candidates.do',
  method: 'post',
  params: data
})

/**
 * 匹配汇总（设计 §5.2.6）
 * @param {Object} data { projectId }
 * @returns {Promise} BwResult<MatchSummaryVO>，含 quotaTotal / quotaMatched /
 *   quotaUnmatched / proposalTotal / proposalMatched / proposalUnmatched /
 *   multiCandidateCount
 */
export const loadMatchSummary = (data) => request({
  url: '/matchjob/summary.do',
  method: 'post',
  params: data
})

/**
 * 标准作业条目初始化（下拉选项，设计 §5.2.7）
 * 该场景无下拉字段（全部为单行文本，设计 §6.2 场景 4），dicItems 为空；
 * 仍调用以保持与框架通用接口的链路一致
 * @param {Object} data 查询条件（可为空对象）
 * @returns {Promise} BwResult<Map>
 */
export const initSwStdJobIndex = (data) => request({
  url: '/matchjob/stdJob/index.do',
  method: 'post',
  data
})

/**
 * 标准作业条目分页查询（设计 §5.2.7）
 * @param {Object} data { jobCode, jobName, quotaCode, voltageLevel, deviceType, pageNo, pageSize }
 * @returns {Promise} BwResult<PageResp>
 */
export const loadSwStdJob = (data) => request({
  url: '/matchjob/stdJob/load.do',
  method: 'post',
  data
})
