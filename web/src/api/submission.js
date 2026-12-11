import request from '@/utils/request'

/**
 * 送审资料导入 —— 接口封装（设计 01 §5.1 / §6.3）
 *
 * 后端：com.bw.test.submission.controller.SwImportController
 *       com.bw.test.submission.controller.SwProjectController
 * 说明：上传类接口使用 form-data，故 headers 显式声明 multipart/form-data；
 *   batchProgress / batchDetail / project reprocess 后端为 {@code @RequestParam} 形参，
 *   参数走 query 通道（axios {@code params}）；其余查询与框架继承端点走 JSON body 提交。
 */

/**
 * 批量导入送审资料（设计 §5.2.1）
 * @param {FormData} data 含 files（多文件）与 remark
 * @returns {Promise} BwResult<BatchImportResp>，含 batchId / batchNo / status
 */
export const batchImport = (data) => request({
  url: '/submission/batchImport.do',
  method: 'post',
  data,
  headers: { 'Content-Type': 'multipart/form-data' },
  timeout: 600000
})

/**
 * 单工程导入（设计 §5.2.2）
 * @param {FormData} data 含 files 与 projectName
 * @returns {Promise} BwResult<SingleImportResp>
 */
export const singleImport = (data) => request({
  url: '/submission/singleImport.do',
  method: 'post',
  data,
  headers: { 'Content-Type': 'multipart/form-data' },
  timeout: 600000
})

/**
 * 查询导入批次进度（设计 §5.2.3）
 * @param {Object} data { batchId }，后端 @RequestParam 接收，走 query 通道上送
 * @returns {Promise} BwResult<BatchProgressResp>
 */
export const batchProgress = (data) => request({
  url: '/submission/batchProgress.do',
  method: 'post',
  params: data
})

/**
 * 查看批次结果明细（设计 §5.2.9）
 * @param {Object} data { batchId }，后端 @RequestParam 接收，走 query 通道上送
 * @returns {Promise} BwResult<BatchDetailResp>
 */
export const batchDetail = (data) => request({
  url: '/submission/batchDetail.do',
  method: 'post',
  params: data
})

/**
 * 工程列表初始化（下拉选项，设计 §5.2.5 / §6.3）
 * 返回的 data.dicItems 需写入 selectUpdate：costFileType / processStatus
 * @param {Object} data 空对象
 * @returns {Promise} BwResult<Map>
 */
export const initSwProjectIndex = (data) => request({
  url: '/submission/project/index.do',
  method: 'post',
  data
})

/**
 * 工程列表分页查询（设计 §5.2.4）
 * @param {Object} data 查询条件 + 分页参数
 * @returns {Promise} BwResult<PageResp>
 */
export const loadSwProject = (data) => request({
  url: '/submission/project/load.do',
  method: 'post',
  data
})

/**
 * 电压等级选项查询（设计 §5.2.6）
 * 该字段是动态业务数据而非字典，故独立成接口，返回 data[] 字符串数组
 * @param {Object} data 空对象
 * @returns {Promise} BwResult<List<String>>
 */
export const queryVoltageOptions = (data) => request({
  url: '/submission/project/voltageOptions.do',
  method: 'post',
  data
})

/**
 * 删除工程（设计 §5.2.7）
 * @param {Object} data { id }
 * @returns {Promise} BwResult<Void>
 */
export const deleteSwProject = (data) => request({
  url: '/submission/project/delete.do',
  method: 'post',
  data
})

/**
 * 重新处理失败的工程（设计 §5.2.8）
 * @param {Object} data { projectId }，后端 @RequestParam 接收，走 query 通道上送
 * @returns {Promise} BwResult<Void>
 */
export const reprocessSwProject = (data) => request({
  url: '/submission/project/reprocess.do',
  method: 'post',
  params: data
})
