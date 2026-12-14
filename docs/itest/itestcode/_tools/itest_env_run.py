#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""itest_env_run.py — 被测服务「跑前起、跑完立即关」的唯一执行入口。

归属：skill `bwitest-orchestrate` §六（全 lane 唯一正本）。
**本脚本不含任何项目实值**：环境名、注入变量、仓库路径全部由调用方传入或运行时探测。

用法：
  # 环境名显式（推荐）
  python -X utf8 scripts/itest_env_run.py --env <环境名> --out-env <变量名> \\
      -- <被测命令>

  # 环境名自动探测（.multica/environments.toml 里恰好一个环境时）
  python -X utf8 scripts/itest_env_run.py --env auto --out-env <变量名> -- <被测命令>

  # 列出当前仓库声明了哪些环境（不启动）
  python -X utf8 scripts/itest_env_run.py --list

  # 只清理 / 只断言
  python -X utf8 scripts/itest_env_run.py --stop-all [--prefix <前缀>]
  python -X utf8 scripts/itest_env_run.py --check

退出码：被测命令的退出码（透传）；清理失败＝90；启动失败＝3；无法取数＝91。
读数：
  ENV-START <name> url=<url> port=<port>          （stderr）
  ENV-CLEAN PASS running=0 stopped=N
  ENV-CLEAN FAIL running=N running_names=.. ports=..
"""
import argparse
import json
import os
import re
import subprocess
import sys

CONFIG_PATH = os.path.join(".multica", "environments.toml")
ENV_HEADER = re.compile(r"^\s*\[environments\.([A-Za-z0-9_-]+)\]\s*$", re.M)


def cli():
    return os.environ.get("MULTICA_CLI_PATH") or "multica"


def find_config(start=None):
    """从 start（默认 cwd）向上查找 .multica/environments.toml。"""
    d = os.path.abspath(start or os.getcwd())
    while True:
        p = os.path.join(d, CONFIG_PATH)
        if os.path.isfile(p):
            return p
        parent = os.path.dirname(d)
        if parent == d:
            return None
        d = parent


def declared_names(path):
    """只抓 [environments.X] 段头——不解析 TOML（零依赖），解析工作交给 daemon。"""
    try:
        with open(path, encoding="utf-8", errors="replace") as fh:
            return ENV_HEADER.findall(fh.read())
    except OSError:
        return []


def resolve_env_name(spec):
    """'auto' → 从配置里探测；恰好一个才成立。"""
    if spec != "auto":
        return spec, ""
    p = find_config()
    if not p:
        return None, "未找到 %s（从 cwd 向上查找），先跑 itest_env_init.py" % CONFIG_PATH
    names = declared_names(p)
    if not names:
        return None, "%s 里没有 [environments.*] 段" % p
    if len(names) > 1:
        return None, "配置里有 %d 个环境（%s），请显式 --env <名字>" % (len(names), ", ".join(names))
    return names[0], ""


def env_list():
    try:
        p = subprocess.run([cli(), "env", "list", "--output", "json"],
                           capture_output=True, text=True,
                           encoding="utf-8", errors="replace")
    except OSError as e:
        return None, "spawn-failed: %s" % e
    if p.returncode != 0:
        return None, "rc=%d %s" % (p.returncode, (p.stderr or "").strip()[:300])
    try:
        data = json.loads(p.stdout)
    except ValueError:
        return None, "unparsable-json"
    return (data if isinstance(data, list) else None), ""


def running(envs, names=None):
    return [e for e in (envs or [])
            if e.get("state") == "running"
            and (names is None or e.get("name") in names)]


def start(name):
    """起环境。优先 daemon 托管（有 TTL / 跨 run 可见）；不支持则回退本地进程组。"""
    p = subprocess.run([cli(), "env", "start", name, "--output", "json"],
                       capture_output=True, text=True,
                       encoding="utf-8", errors="replace")
    if p.returncode == 0:
        try:
            i, j = p.stdout.find("{"), p.stdout.rfind("}")
            return json.loads(p.stdout[i:j + 1]), ""
        except ValueError:
            return None, "unparsable start output"
    blob = ((p.stderr or "") + (p.stdout or "")).strip()
    # 抽 JSON 的 "detail" 字段，避免把半个 JSON 当错误信息
    m = re.search(r'"detail"\s*:\s*"([^"]*)"', blob)
    if m:
        blob = m.group(1)
    # start 失败一律先尝试回退（daemon 不支持 env 子命令／旧版 CLI／非 run 环境／
    # 载体里根本没有这个环境，都可能走到这里）。回退也失败时把两条原因一起报。
    view, err2 = _start_local(name)
    if view is not None:
        return view, ""
    return None, "daemon: %s | local-fallback: %s" % (blob[-260:] or "rc=%d" % p.returncode, err2)


_ENV_UNSUPPORTED_HINTS = (
    "unknown command", "unknown flag", "not supported",
    "环境不可用", "unsupported", "is not a multica command",
)


def _env_unsupported(blob):
    low = (blob or "").lower()
    return any(h in low for h in _ENV_UNSUPPORTED_HINTS)


def _local_state_dir():
    """本地进程组模式的落点（仓库外，按 issue/任务隔离）。"""
    base = os.environ.get("ITEST_ENV_STATE") or os.path.join(
        os.path.expanduser("~"), ".cache", "itest-env")
    os.makedirs(base, exist_ok=True)
    return base


def _start_local(name):
    """回退模式：按载体定义直接起，进程组隔离，PID 落盘供 --stop-all 收。

    与 daemon 托管的能力差异（必须在评论里如实标注）：
      · 无 TTL 自动回收 —— 只有 wrapper 的 finally 或 --stop-all 能收
      · 跨 run 不可见 —— 状态文件按任务隔离
    因此回退模式**禁止**使用 A 兜底（A 依赖跨 run 可见）。
    """
    cfg = find_config()
    if not cfg:
        return None, "回退模式需要 %s，但未找到" % CONFIG_PATH
    defs = _parse_env_defs(cfg)
    d = defs.get(name)
    if not d:
        return None, "载体里没有 [environments.%s]（可选：%s）" % (name, ", ".join(defs) or "-")
    port = _pick_free_port_block()
    env = dict(os.environ)
    env["MULTICA_PORT"] = str(port)
    env["MULTICA_ENVIRONMENT"] = name
    logdir = _local_state_dir()
    log = os.path.join(logdir, "%s-%d.log" % (name, port))
    fh = open(log, "ab")
    repo_root = os.path.dirname(os.path.dirname(os.path.abspath(cfg)))
    proc = subprocess.Popen(["/bin/sh", "-c", d["start"]], cwd=repo_root,
                            env=env, stdout=fh, stderr=subprocess.STDOUT,
                            start_new_session=True)   # ＝新进程组，便于整组收
    pidfile = os.path.join(logdir, "%s.pid" % name)
    with open(pidfile, "w") as f:
        f.write("%d\n%s\n%d\n" % (proc.pid, name, port))
    # 与 daemon 语义对齐：url 缺省＝http://localhost:$MULTICA_PORT
    # （模板只写 ready 不写 url 时，这里必须补缺省，否则 --out-env 注入空串）
    url = _expand_port(d.get("url") or "http://localhost:$MULTICA_PORT", port)
    ready = _expand_port(d.get("ready") or "", port) or url
    view = {"key": "local:%d" % proc.pid, "name": name, "port": port,
            "url": url, "state": "starting", "detail": "",
            "log_path": log, "source": "local-fallback"}
    ok = _wait_ready(proc, ready, url, timeout=_ready_timeout())
    if not ok:
        _stop_local(name)
        tail = _tail(log, 12)
        return None, "回退模式启动未就绪（%s）；日志末行：\n%s" % (ready or url, tail)
    view["state"] = "running"
    print("ENV-START-WARN %s 回退本地进程组（无 TTL 自动回收，收口必须 --check）" % name,
          file=sys.stderr)
    return view, ""


def _ready_timeout():
    try:
        return int(os.environ.get("ITEST_ENV_READY_TIMEOUT", "600"))
    except ValueError:
        return 600


def _wait_ready(proc, ready, url, timeout=600):
    """等就绪：优先 ready 端点（任何 <500 都算就绪，含 401/404）；无 URL 则只等进程活着。"""
    import time
    import urllib.error
    import urllib.request
    target = ready or url
    deadline = time.time() + timeout
    while time.time() < deadline:
        if proc.poll() is not None:
            return False                      # 进程自己退了
        if not target:
            return True                       # 无 URL 的环境：进程活着即就绪
        try:
            with urllib.request.urlopen(target, timeout=3) as r:
                if r.status < 500:
                    return True
        except urllib.error.HTTPError as e:
            if e.code < 500:
                return True
        except (urllib.error.URLError, OSError):
            pass
        time.sleep(1)
    return False


def _tail(path, n=10):
    try:
        with open(path, "rb") as f:
            f.seek(0, os.SEEK_END)
            size = f.tell()
            f.seek(max(0, size - 4096))
            return f.read().decode("utf-8", "replace").strip().splitlines()[-n:]
    except OSError:
        return []


def _parse_env_defs(cfg_path):
    """极简 TOML 子集解析：只认 [environments.X] 的 start/url/ready/ttl。

    完整解析交给本技能 `itest_env_init.py`；这里只为回退模式取 start 命令。
    """
    repo = os.path.dirname(os.path.dirname(os.path.abspath(cfg_path)))
    out, cur = {}, None
    try:
        text = open(cfg_path, encoding="utf-8", errors="replace").read()
    except OSError:
        return {"__repo__": repo}
    for line in text.splitlines():
        m = re.match(r"^\s*\[environments\.([A-Za-z0-9_-]+)\]\s*$", line)
        if m:
            cur = m.group(1)
            out[cur] = {}
            continue
        if cur is None:
            continue
        m = re.match(r"^\s*(start|url|ready|ttl)\s*=\s*(.+)$", line)
        if m:
            val = m.group(2).strip()
            if val.startswith('"""'):
                val = val[3:]
                if val.endswith('"""'):
                    val = val[:-3]
            elif val.startswith('"') and val.endswith('"'):
                val = val[1:-1]
            out[cur][m.group(1)] = val
    # 多行 start 的合并（简单状态机）
    blocks, cur, buf = {}, None, []
    for line in text.splitlines():
        m = re.match(r"^\s*\[environments\.([A-Za-z0-9_-]+)\]\s*$", line)
        if m:
            if cur and buf:
                blocks.setdefault(cur, []).append("\n".join(buf))
            cur, buf = m.group(1), []
            continue
        if cur is None:
            continue
        s = line.strip()
        if s.startswith("start") and '"""' in s:
            buf = [s.split('"""', 1)[1]]
            continue
        if buf:
            if '"""' in line:
                buf.append(line.split('"""', 1)[0])
                blocks.setdefault(cur, []).append("\n".join(buf))
                buf = []
            else:
                buf.append(line)
    if cur and buf:
        blocks.setdefault(cur, []).append("\n".join(buf))
    for k, v in blocks.items():
        out.setdefault(k, {})["start"] = v[0]
    for k, d in out.items():
        if k != "__repo__" and "start" in d and not d.get("url"):
            d["url"] = "http://localhost:$MULTICA_PORT"
    out["__repo__"] = repo
    return out


def _pick_free_port_block():
    import socket
    for base in range(41000, 48990, 10):
        free = True
        for p in range(base, base + 10):
            s = socket.socket()
            try:
                s.bind(("127.0.0.1", p))
            except OSError:
                free = False
                break
            finally:
                s.close()
        if free:
            return base
    raise RuntimeError("no free port block")


def _expand_port(s, port):
    return (s or "").replace("${MULTICA_PORT}", str(port)).replace("$MULTICA_PORT", str(port))


def stop(name, rounds=3):
    """先停本地回退实例，再停 daemon 托管（同名多实例时 stop 只杀一个，故循环）。"""
    _stop_local(name)
    for _ in range(rounds):
        subprocess.run([cli(), "env", "stop", name], capture_output=True, text=True)
        envs, _ = env_list()
        if envs is None or not running(envs, {name}):
            return not _local_alive(name)
    return False


def _stop_local(name):
    """收掉回退模式起的进程组（整组 SIGTERM，超时 SIGKILL）。"""
    pidfile = os.path.join(_local_state_dir(), "%s.pid" % name)
    if not os.path.isfile(pidfile):
        return
    try:
        pid = int(open(pidfile).read().split("\n")[0])
    except (OSError, ValueError):
        os.unlink(pidfile)
        return
    import signal, time
    for sig in (signal.SIGTERM, getattr(signal, "SIGKILL", signal.SIGTERM)):
        try:
            os.killpg(os.getpgid(pid), sig)
        except ProcessLookupError:
            break
        except OSError:
            try:
                os.kill(pid, sig)
            except OSError:
                break
        time.sleep(0.5)
        try:
            os.killpg(os.getpgid(pid), 0)
        except (ProcessLookupError, OSError):
            break
    try:
        os.unlink(pidfile)
    except OSError:
        pass


def _local_all_alive():
    """回退模式下仍在跑的本地实例名清单（daemon 不可用时这是唯一判据）。"""
    d = _local_state_dir()
    out = []
    try:
        entries = os.listdir(d)
    except OSError:
        return out
    for f in entries:
        if f.endswith(".pid"):
            n = f[:-4]
            if _local_alive(n):
                out.append(n)
    return out


def _local_alive(name):
    pidfile = os.path.join(_local_state_dir(), "%s.pid" % name)
    if not os.path.isfile(pidfile):
        return False
    try:
        pid = int(open(pidfile).read().split("\n")[0])
        os.kill(pid, 0)
        return True
    except (OSError, ValueError):
        return False


def report(envs, expect=0, stopped=0):
    live = running(envs)
    if len(live) == expect:
        print("ENV-CLEAN PASS running=%d stopped=%d" % (len(live), stopped))
        return True
    print("ENV-CLEAN FAIL running=%d expected=%d running_names=%s ports=%s" % (
        len(live), expect,
        ",".join(e.get("name", "?") for e in live) or "-",
        ",".join(str(e.get("port")) for e in live if e.get("port")) or "-"))
    return False


def do_build(repo=".", module="", cache=None):
    """按 HEAD sha 构建并缓存 jar。flock 串行，命中即跳过。零项目实值。"""
    import fcntl
    repo = os.path.abspath(repo)
    code, sha = _sh(["git", "-C", repo, "rev-parse", "HEAD"])
    if code != 0 or not sha.strip():
        print("ENV-BUILD FAIL reason=no-git-sha", file=sys.stderr)
        return 3
    sha = sha.strip()[:12]
    # 工作区脏＝源码与 HEAD 不符：缓存键必须带上 diff 摘要，否则会复用旧 jar
    code_d, dirty = _sh(["git", "-C", repo, "status", "--porcelain"])
    if dirty.strip():
        import hashlib
        code_dd, diff = _sh(["git", "-C", repo, "diff", "HEAD"])
        h = hashlib.sha256(diff.encode("utf-8", "replace")).hexdigest()[:8]
        sha = "%s-dirty%s" % (sha, h)
        print("ENV-BUILD WARN dirty-worktree key=%s" % sha, file=sys.stderr)
    cache = cache or os.environ.get("ITEST_JAR_CACHE") or os.path.join(
        os.path.expanduser("~"), ".cache", "itest-build")
    os.makedirs(cache, exist_ok=True)
    jar = os.path.join(cache, sha + ".jar")
    lockp = os.path.join(cache, sha + ".lock")
    with open(lockp, "w") as lockf:
        fcntl.flock(lockf, fcntl.LOCK_EX)
        if os.path.isfile(jar):
            print("ENV-BUILD CACHED %s" % jar)
            return 0
        if not module:
            module = _detect_boot_module(repo) or ""
        args = ["mvn", "-o", "-q", "-DskipTests", "package"]
        if module:
            args = ["mvn", "-o", "-q", "-DskipTests", "-pl", module, "-am", "package"]
        print("ENV-BUILD RUN %s" % " ".join(args), file=sys.stderr)
        r = subprocess.run(args, cwd=repo)
        if r.returncode != 0:
            print("ENV-BUILD FAIL reason=mvn-rc-%d" % r.returncode, file=sys.stderr)
            return 3
        produced = _find_jar(repo, module)
        if not produced:
            print("ENV-BUILD FAIL reason=no-jar-produced", file=sys.stderr)
            return 3
        import shutil
        shutil.copy2(produced, jar)
        print("ENV-BUILD OK %s（src=%s）" % (jar, os.path.relpath(produced, repo)))
        return 0


def _sh(args):
    p = subprocess.run(args, capture_output=True, text=True,
                       encoding="utf-8", errors="replace")
    return p.returncode, p.stdout or ""


def _detect_boot_module(repo):
    """含 spring-boot-maven-plugin 的 Maven 模块（排除 docs/ 与产物目录）。"""
    hits = []
    for base, dirs, files in os.walk(repo):
        dirs[:] = [d for d in dirs if d not in
                   (".git", "node_modules", "target", "dist", ".scratch", "docs")]
        if "pom.xml" in files:
            try:
                txt = open(os.path.join(base, "pom.xml"), encoding="utf-8",
                           errors="replace").read()
            except OSError:
                continue
            if "spring-boot-maven-plugin" in txt:
                hits.append(os.path.relpath(base, repo))
    if not hits:
        return None
    hits.sort(key=lambda p: p.count(os.sep), reverse=True)
    return hits[0] if hits[0] != "." else ""


def _find_jar(repo, module):
    base = os.path.join(repo, module, "target") if module else os.path.join(repo, "target")
    if not os.path.isdir(base):
        return None
    best = None
    for f in os.listdir(base):
        if f.endswith(".jar") and not f.endswith("-sources.jar") and not f.endswith("-javadoc.jar"):
            p = os.path.join(base, f)
            if best is None or os.path.getsize(p) > os.path.getsize(best):
                best = p
    return best


def main():
    ap = argparse.ArgumentParser(add_help=True)
    ap.add_argument("--env", action="append", default=[],
                    help="环境名，可重复；按给定顺序启动、逆序关闭。'auto'＝从配置探测（恰好一个时）")
    ap.add_argument("--out-env", action="append", default=[],
                    help="把对应环境的 URL 注入该变量名（与 --env 一一对应）")
    ap.add_argument("--list", action="store_true", help="列出当前仓库声明的环境名后退出")
    ap.add_argument("--stop-all", action="store_true", help="循环 stop 到 running=0")
    ap.add_argument("--prefix", default="", help="--stop-all 只处理该前缀的环境名")
    ap.add_argument("--check", action="store_true", help="只断言 running==0")
    ap.add_argument("--max-rounds", type=int, default=9)
    ap.add_argument("--build", action="store_true",
                    help="先按当前 HEAD sha 构建 jar 到缓存（flock 串行，命中即跳过）")
    ap.add_argument("--module", default="", help="--build 时的 Maven 模块路径（默认自动探测）")
    ap.add_argument("--repo", default=".", help="仓库根（默认 cwd）")
    ap.add_argument("cmd", nargs=argparse.REMAINDER)
    a = ap.parse_args()

    if a.list:
        p = find_config(a.repo if a.repo not in (".", "") else None)
        if not p:
            print("ENV-LIST FAIL reason=no-config path=%s" % CONFIG_PATH)
            return 2
        names = declared_names(p)
        print("ENV-LIST config=%s names=%s" % (p, ",".join(names) or "-"))
        return 0

    if a.stop_all:
        stopped = 0
        for _ in range(a.max_rounds):
            envs, err = env_list()
            if envs is None:
                print("ENV-CLEAN FAIL reason=env-list-unavailable detail=%s" % err)
                return 91
            live = [e for e in running(envs) if e.get("name", "").startswith(a.prefix)]
            if not live:
                break
            for e in live:
                if stop(e["name"]):
                    stopped += 1
        envs, err = env_list()
        if envs is None:
            print("ENV-CLEAN FAIL reason=env-list-unavailable detail=%s" % err)
            return 91
        return 0 if report(envs, 0, stopped) else 1

    if a.check:
        envs, err = env_list()
        locals_alive = _local_all_alive()
        if envs is None:
            # daemon 不可用（回退模式／非 run 环境）：只能核本地进程组
            if locals_alive:
                print("ENV-CLEAN FAIL running=%d source=local running_names=%s"
                      % (len(locals_alive), ",".join(locals_alive)))
                return 1
            print("ENV-CLEAN PASS running=0 source=local-only（daemon 不可用）")
            return 0
        if locals_alive:
            print("ENV-CLEAN FAIL running=%d source=local running_names=%s"
                  % (len(locals_alive), ",".join(locals_alive)))
            return 1
        return 0 if report(envs) else 1

    if a.build:
        rc = do_build(a.repo, a.module)
        if rc != 0:
            print("ENV-BUILD FAIL rc=%d" % rc)
            return rc
        if not (a.cmd and (a.cmd[0] == "--" or a.cmd)):
            print("ENV-BUILD DONE jar-cache=%s" % (
                os.path.join(os.environ.get("ITEST_JAR_CACHE") or
                             os.path.join(os.path.expanduser("~"), ".cache", "itest-build"), "*.jar")))
            return 0

    cmd = a.cmd[1:] if a.cmd and a.cmd[0] == "--" else a.cmd
    if not cmd:
        print("ENV-CLEAN FAIL reason=no-command（用 -- 分隔被测命令）")
        return 2
    if not a.env:
        print("ENV-CLEAN FAIL reason=no-env（用 --env <名字> 或 --env auto）")
        return 2
    if a.out_env and len(a.out_env) > len(a.env):
        print("ENV-CLEAN FAIL reason=out-env-more-than-env")
        return 2

    names = []
    for spec in a.env:
        n, err = resolve_env_name(spec)
        if n is None:
            print("ENV-CLEAN FAIL reason=%s" % err)
            return 3
        names.append(n)

    started, urls, rc = [], [], 3
    try:
        for name in names:
            view, err = start(name)
            if view is None:
                print("ENV-START %s FAILED: %s" % (name, err), file=sys.stderr)
                break
            started.append(name)
            urls.append(view.get("url") or "")
            print("ENV-START %s url=%s port=%s" % (name, view.get("url") or "-", view.get("port")),
                  file=sys.stderr)
        else:
            child = dict(os.environ)
            for key, url in zip(a.out_env, urls):
                child[key] = url
            rc = subprocess.run(cmd, env=child).returncode
    finally:
        failed = [n for n in reversed(started) if not stop(n)]
        envs, err = env_list()
        locals_alive = _local_all_alive()
        if failed or locals_alive or (envs is not None and running(envs)):
            if envs is not None:
                report(envs)
            if locals_alive:
                print("ENV-CLEAN FAIL running=%d source=local running_names=%s"
                      % (len(locals_alive), ",".join(locals_alive)))
            rc = 90
        elif envs is None:
            print("ENV-CLEAN PASS running=0 stopped=%d source=local-only%s"
                  % (len(started), "" if started else " note=服务未启动，被测命令未执行"))
        else:
            print("ENV-CLEAN PASS running=0 stopped=%d%s"
                  % (len(started), "" if started else " note=服务未启动，被测命令未执行"))
    return rc


if __name__ == "__main__":
    sys.exit(main())
