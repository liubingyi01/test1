# test-biz（业务模块）

`test-biz` 是 `test1` 下的业务实现模块，被应用模块 [`test`](../test/pom.xml) 依赖并打进可执行 jar，与平台装配代码（启动类、初始化器、外部配置）分离。

- 打包方式：`jar`，不单独启动（启动类仍是 `com.bw.Application`）
- 根包：`com.bw.biz`
- 依赖：`bw-core`（`BaseModel` / `IBaseDao` / `BaseServiceImpl` / `BaseController`，并传递引入 MyBatis、Spring Web、Jackson）与 `bw-spring-boot-starter`

## 目录结构

```text
test-biz/
├── pom.xml
└── src/main/
    ├── java/com/bw/biz/                     # 业务代码根包（按业务域再分子包）
    │   └── package-info.java
    └── resources/
        └── mybatis/sqlmap/                  # Mapper XML 根目录（.gitkeep 占位）
            └── <业务域>/m/*.xml             # m=MySQL，o=Oracle，dm=达梦
```

## 新增一个业务域

以 `techProject`（科技项目）为例：

1. **实体** `com.bw.biz.tech.model.TechProject`：继承 `com.bw.core.model.BaseModel`（已含 `id`、分页、`qcStr`/`upStr` 等公共字段），
   内部包名以 `model` 结尾，才能命中 `mybatis.type-aliases-package=com.bw.**.model`。
2. **DAO** `com.bw.biz.tech.dao.TechProjectDao`：继承 `com.bw.core.dao.impl.BaseDaoImpl<TechProject>`，
   默认 Mapper 命名空间为 `nameSpace_TechProject`，即 XML 的 `namespace="nameSpace_TechProject"`。
3. **Service** `com.bw.biz.tech.service.TechProjectService`：继承 `com.bw.core.service.impl.BaseServiceImpl<TechProject>`
   并实现 `getBaseDao()`，即可复用增删改查与分页方法。
4. **Controller** `com.bw.biz.tech.controller.TechProjectController`：继承 `com.bw.core.controller.BaseController`
   （基类已带 `@DecryptRequest` / `@EncryptResponse`），按前端约定暴露 `/techProject/add.do`、`update.do`、`delete.do`、
   `detail.do`、`page.do` 等 POST 接口；前端接口定义见 `web/src/api/business/techProject.js`。
5. **Mapper XML**：`src/main/resources/mybatis/sqlmap/tech/m/TechProjectMapper.xml`，
   `namespace` 与第 2 步一致，需提供 `insert`、`updateByPrimaryKeySelective`、`deleteByPrimaryKey`、
   `deleteByPrimaryKeys`、`selectByPrimaryKey`、`selectByPrimaryKeys`、`selectByExample`、`countByExample`、
   `selectByPage`、`deleteByExample`、`batchInsert`、`batchUpdateByPrimaryKeySelective` 等 `BaseDaoImpl` 约定的 statement。
6. **菜单/按钮与初始化 SQL**：菜单、按钮资源及 `META-INF/initsql` 脚本仍在 `test` 模块维护；
   建表 SQL 可直接放入 `test/src/main/resources/META-INF/initsql/bw_test_m.sql`。

## 注意事项

- 数据库方言目录名与 `bwapp.sys.mybatis.mapdir` 一致（默认 `m`）。达梦部署时需同步提供 `dm` 目录的 XML。
- 全局 SQL 安全拦截已开启（`bwapp.sys.safeSql.enable=true`）：无条件 `UPDATE`/`DELETE` 会被拒绝，
  如确需放行，在 `bwapp.sys.safeSql.excludeMethod` 中按 `namespace_实体.方法名` 配置。
- 不在此模块放置 `application.yml`、`logback-spring.xml`、启动类等平台装配文件，避免与 `test` 冲突。
- 编译校验：在 `test1` 下执行 `mvn -o -pl test-biz -am compile`。
