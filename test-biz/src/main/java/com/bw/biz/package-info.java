/**
 * test-biz 业务实现模块根包。
 *
 * <p>本模块只放业务实现，不放平台装配代码与Controller层代码：启动类、初始化器、外部配置、安全等仍在 test 模块；dto、txn、controller 等面向前端的接口层代码统一放在 test 模块的com.bw.test.{业务域} 下（见该包 package-info）。
 * 业务代码按业务域放在 com.bw.biz.{业务域}，与 test 侧同名业务域一一对应；test 启动类 com.bw.Application 扫描 com.bw，无需额外注册。</p>
 *
 * <p>每个业务域约定如下：</p>
 * <ul>
 *     <li>实体：com.bw.biz.{业务域}.model，继承 com.bw.core.model.BaseModel 并实现com.bw.core.model.IBaseModel；
 *     BaseModel 已提供分页、排序、qcStr/qcParam、upStr/upParam 等公共字段，业务字段（含 id）由实体自行定义。包名以 model 结尾，与 mybatis.type-aliases-package=com.bw.**.model 对应。</li>
 *     <li>持久层：com.bw.biz.{业务域}.dao，标注 @Repository 并继承 com.bw.core.dao.impl.BaseDaoImpl&lt;T&gt;；默认 Mapper 命名空间为 nameSpace_{实体简单类名}。</li>
 *     <li>服务接口：com.bw.biz.{业务域}.service，继承 com.bw.core.service.IBaseService&lt;T&gt;。</li>
 *     <li>服务接口实现：com.bw.biz.{业务域}.service.impl，标注 @Service 并继承com.bw.core.service.impl.BaseServiceImpl&lt;T&gt;，实现对应的服务接口与 getBaseDao()。</li>
 *     <li>Mapper XML：src/main/resources/mybatis/sqlmap/{业务域}/{方言}/*.xml，方言目录与bwapp.sys.mybatis.mapdir 一致（默认 m 表示 MySQL，达梦为 dm）；
 *     statement 需与 BaseDaoImpl 约定一致，由 mybatis.mapper-locations 统一加载，namespace 与持久层约定一致。</li>
 * </ul>
 *
 * <p>调用关系：test 模块的 controller 调用 txn，由 txn 通过 @Transactional 控制事务边界并组合调用本模块同一业务域的 Service；本模块代码不涉及 Spring MVC，不放置 Controller、DTO、拦截器或平台装配配置。</p>
 *
 * @author 平台组
 */
package com.bw.biz;
