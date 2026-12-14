# -*- coding: utf-8 -*-
"""套件共享配置（test1 接口测试）。由 bwitest-suite-init 技能生成。

取值口径（技能红线）：本模板不携带任何项目实值——环境参数一律是 {{...}} 占位符，
运行/首次开工前必须提供，来源三选一：① `docs/itest/测试文档/全局数据.md` 登记值（初始化时自动注入）
② 环境变量 BWTEST_*（优先级最高）③ 无登记项（SM2 公钥/探针路径/表前缀）由实测提取补填。
交付判据：本文件不得残留 `{{`，残留＝未提供，禁带占位符或沿用其他项目取值交付。
运行时 token/票据严禁写入本文件。

SM2 公钥与只读探针路径无法从登记表推导＝由执行者自行探索：从被测系统前端
（app.*.js config / 登录页脚本）实测提取，并以「登录端点实测拿到 token ＋
PROBE_PATH 探针 200 且 code==0」验证取对，在本文件注释注明来源。
"""
import os

# ---- 未填占位符总闸（fail-closed，必须放在任何取值/类型转换之前）----
# 落盘后仍残留 {{...}} 且没有对应的 BWTEST_* 环境变量覆盖＝该项目的环境参数没提供齐：直接停。
# 旧行为是保留字面量 "{{BASE_URL}}"，不报错、静默连一个不存在的地址——假绿的源头之一。
_PLACEHOLDER_ENV = {
    "BASE_URL": "BWTEST_BASE_URL", "LOGIN_PATH": "BWTEST_LOGIN_URL",
    "USER": "BWTEST_USER", "PASSWORD": "BWTEST_PASSWORD",
    "SM2_KEY": "BWTEST_SM2_KEY",
    "DB_HOST": "BWTEST_DB_HOST", "DB_PORT": "BWTEST_DB_PORT",
    "DB_USER": "BWTEST_DB_USER", "DB_PASSWORD": "BWTEST_DB_PASSWORD",
    "DB_NAME": "BWTEST_DB_NAME",
    "PROBE_PATH": "BWTEST_PROBE", "TABLE_PREFIX": "BWTEST_TABLE_PREFIX",
}
with open(__file__, encoding="utf-8") as _f:
    _SRC = _f.read()
_UNFILLED = sorted({
    m.group(1) for m in __import__("re").finditer(r"\{\{([A-Z_]+)\}\}", _SRC)
    # 有对应环境变量覆盖的，占位符会被 getenv 挡掉，不算未填
    if m.group(1) != "PROJECT_NAME" and not os.getenv(_PLACEHOLDER_ENV.get(m.group(1), "\0"))
})
if _UNFILLED:
    raise RuntimeError(
        "config.py 仍有未填占位符 %s：请按 docs/itest/测试文档/全局数据.md 登记后重跑 "
        "bwitest-suite-init 的 init.py，或用 itest_env_run.py 注入。" % ",".join(_UNFILLED)
    )

# ---- 被测系统（测试环境，全局数据.md 登记） ----
BASE_URL = os.getenv("BWTEST_BASE_URL", "{{BASE_URL}}").rstrip("/")
API_PREFIX = os.getenv("BWTEST_API_PREFIX", "/api")
LOGIN_URL = os.getenv("BWTEST_LOGIN_URL", BASE_URL + "/api/doLogin.do")
LOGIN_USER = os.getenv("BWTEST_USER", "{{USER}}")
LOGIN_PASSWORD = os.getenv("BWTEST_PASSWORD", "{{PASSWORD}}")
# SM2 公钥＝从被测系统前端实测提取（勿用任何技能/他项目默认公钥）
SM2_PUBLIC_KEY = os.getenv("BWTEST_SM2_KEY", "{{SM2_KEY}}")

# ---- 测试系统数据库（全局数据.md 登记四要素；DB 直连仅用于基线核对、造数与还原） ----
DB_HOST = os.getenv("BWTEST_DB_HOST", "{{DB_HOST}}")
DB_PORT = int(os.getenv("BWTEST_DB_PORT", "3306") or "3306")
DB_USER = os.getenv("BWTEST_DB_USER", "{{DB_USER}}")
DB_PASSWORD = os.getenv("BWTEST_DB_PASSWORD", "{{DB_PASSWORD}}")
DB_NAME = os.getenv("BWTEST_DB_NAME", "{{DB_NAME}}")

# ---- 闸门1只读探针（登录后该路径 200 且 code==0 才算就绪；首次开工实测确定） ----
PROBE_PATH = os.getenv("BWTEST_PROBE", "{{PROBE_PATH}}")

# 业务表前缀（P4 种子概览 LIKE 前缀）
TABLE_PREFIX = os.getenv("BWTEST_TABLE_PREFIX", "{{TABLE_PREFIX}}")

# ---- ISC 单点登录（可选：被测系统走国网 SGCC ISC SSO 时才登记；SSM 环境留空即可） ----
# isc_key 从被测系统前端 JS（index.js / index-*.js / app.*.js）实测提取，勿用技能默认公钥。
# 账号缺省回落到上面的 LOGIN_USER/LOGIN_PASSWORD。
ISC_HOST = os.getenv("BWTEST_ISC_HOST", "")
ISC_PORT = os.getenv("BWTEST_ISC_PORT", "22001")
ISC_SERVER_IP = os.getenv("BWTEST_ISC_SERVER_IP", "")
ISC_SERVER_PORT = os.getenv("BWTEST_ISC_SERVER_PORT", "")
ISC_WEB_NAME = os.getenv("BWTEST_ISC_WEB_NAME", "")
ISC_WEB_DO_LOGIN = os.getenv("BWTEST_ISC_WEB_DO_LOGIN", "/api/doLogin.do")
ISC_SM2_KEY = os.getenv("BWTEST_ISC_SM2_KEY", "")

# 请求超时（秒）
TIMEOUT = int(os.getenv("BWTEST_TIMEOUT", "60"))
