/**
 * test 业务接口层根包。
 *
 * <p>本模块为应用装配与启动模块，除平台装配代码（启动类、初始化器、外部配置、安全与低代码配置等）外， 
 * 面向前端的业务接口代码统一放在 com.bw.test.{业务域} 下；{业务域} 与 test-biz 中 com.bw.biz.{业务域} 业务实现包保持同名、一一对应。启动类 com.bw.Application 扫描 com.bw，无需额外注册。</p>
 *
 * <p>每个业务域固定使用以下三个子包：</p>
 * <ul>
 *     <li>com.bw.test.{业务域}.dto：接口层数据传输对象。
 *     定义 Controller 的请求/响应对象、查询条件、列表与详情视图对象（如 XxxRequest、XxxResponse、XxxDto），仅承载数据与字段校验，不含业务逻辑；不直接向前端暴露 test-biz 中的实体 model。</li>
 *     <li>com.bw.test.{业务域}.txn：应用服务（事务）层，类名以 AppService 结尾并标注 @Service。
 *     负责编排一个完整业务用例：在 @Transactional 中组合调用 test-biz 同一业务域的多个 Service，承接事务边界、参数校验与对象转换；需要复用通用增删改查时可继承com.bw.core.txn.BaseAppServiceImpl&lt;T&gt; 
 *     并实现 getBaseService()。本层不依赖 Spring MVC，不直接访问 DAO/Mapper。</li>
 *     <li>com.bw.test.{业务域}.controller：REST 接口层，标注 @RestController 并继承com.bw.core.controller.BaseController（基类已带 @DecryptRequest / @EncryptResponse）；
 *     需要通用增删改查接口时可继承 com.bw.core.controller.ExtendController&lt;T&gt; 并实现 getBaseAppService()。
 *     只负责参数接收与校验、调用 txn、返回 com.bw.framework.dto.BwResult，不写业务逻辑，不直接调用 test-biz 的 Service 或 DAO。</li>
 * </ul>
 *
 * <p>调用链：controller -&gt; txn -&gt; service（test-biz）-&gt; dao -&gt; Mapper XML。实体 model、DAO、Service 接口及实现仍在 test-biz 的 com.bw.biz.{业务域} 下维护，本包不重复定义。</p>
 *
 * <p>示例（科技项目 techProject）：com.bw.test.techProject.dto、com.bw.test.techProject.txn、com.bw.test.techProject.controller， 对应 test-biz 的 com.bw.biz.techProject。</p>
 * 
 * @author 平台组
 */
package com.bw.test;
