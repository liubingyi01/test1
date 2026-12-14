# -*- coding: utf-8 -*-
"""缺陷登记落盘器＝缺陷文件路径、命名、序号与字段骨架的唯一事实源（格式随 --help 演进，文字口径不再另立）。

落点与命名（本脚本＝唯一定义处）：一条缺陷一个文件，落 <仓库根>/docs/itest/bug/<slug>/<前缀>-<mNN>-<序号>.md
  - 前缀＝根因归属，取值 code|test|require。本脚本只校验取值合法，**不判定归属**：
    三档语义与 require 档处理的正本＝技能 `bwitest-design-and-script`「缺陷登记格式」节（人的判断，不在本脚本复制）。
  - 序号＝同一分支目录内「同前缀＋同模块」从 01 自增（也可 --seq 指定）。
  - 字段骨架＝本脚本 new 落盘的骨架，未填处一律 `TODO`，见 --help。

用法：
  python -X utf8 docs/itest/itestcases/_gen/_bug.py new --repo <仓库根> --branch <交付分支名> \\
      --m <mNN> --prefix <code|test|require> --title <标题> [--seq <NN>] [--dry-run]
  python -X utf8 docs/itest/itestcases/_gen/_bug.py check --repo <仓库根> --branch <交付分支名> [--json]
  python -X utf8 docs/itest/itestcases/_gen/_bug.py set --repo <仓库根> --branch <交付分支名> \\
      --file <缺陷文件名> --status <open|confirmed|fixed|closed> [--when <ISO8601>] [--note <一行>]
  python -X utf8 docs/itest/itestcases/_gen/_bug.py close --repo <仓库根> --branch <交付分支名> \\
      --file <缺陷文件名> --when <ISO8601> --round <R<N>> [--archive <docs/itest/result/时间戳>|-]

纪律：只允许写 <仓库根>/docs/itest/bug/、只读 <仓库根>/docs/itest/，不碰 docs/itest/ 之外任何路径；
不执行 git（提交与推送由人按推送白名单做）；check 完全只读，不写任何文件。
写者限定：new 由发现方（接口测试专家／接口执行探针）执行；set／close 只由编排岗（接口测试管家）在
回归结论到手后执行（状态机与处置流程正本＝技能 bwitest-orchestrate §四-A），其它角色改状态＝越权改判。
已存在＝退出码非 0 且不覆盖：同分支目录内「同前缀＋同模块＋同标题」＝重复登记（复用原文件或改标题）；
同名文件已存在（--seq 撞号）＝换序号或复用原文件。
历史模块级台账 docs/itest/itestcases/bug/<mNN>.md 只读不动＝本脚本不读不写不统计。

退出码：0＝成功／check 全合规；1＝check 发现不合规文件；2＝参数非法（前缀非法、分支名为空、模块号不合法等）；
3＝文件已存在（重复登记或撞号），未创建任何文件。
"""
import argparse
import io
import json
import os
import re
import sys

PREFIXES = ("code", "test", "require")
SEVERITIES = ("致命", "严重", "一般", "建议")
STATUSES = ("open", "confirmed", "fixed", "closed", "waived")
NAME_RE = re.compile(r"^(code|test|require)-(m\d{2})-(\d{2,})\.md$")
M_RE = re.compile(r"^m\d{2}$")
TITLE_RE = re.compile(r"^- 标题：(.*)$", re.M)
STATUS_RE = re.compile(r"^- 状态：\s*(.*)$", re.M)
SOLVED_RE = re.compile(r"^- 解决时间：\s*(.*)$", re.M)
CLOSED_RE = re.compile(r"^- 关闭时间：\s*(.*)$", re.M)
ROUND_RE = re.compile(r"^- 回归轮次：\s*(.*)$", re.M)
ARCHIVE_RE = re.compile(r"^- 回归归档：\s*(.*)$", re.M)
EVIDENCE_RE = re.compile(r"^- 关单证据：\s*(.*)$", re.M)
WAIVE_RE = re.compile(r"^- 豁免署名：\s*(.*)$", re.M)
RECORD_RE = re.compile(r"^- 回归记录：\s*(.*)$", re.M)
EMPTY = ("", "-", "—", "TODO")
NAME_FMT = "<%s>-mNN-<序号>.md（例 code-m05-01.md）" % "|".join(PREFIXES)


def _utf8():
    for s in (sys.stdout, sys.stderr):
        try:
            s.reconfigure(encoding="utf-8", errors="replace")
        except Exception:
            pass


def fail(tag, msg):
    """一行式失败读数（stderr）＋非 0 退出。"""
    sys.stderr.write("%s FAIL %s\n" % (tag, msg))
    return 1


def norm_repo(repo):
    return os.path.abspath(repo)


def under(path, parent):
    a = os.path.normcase(os.path.abspath(path))
    b = os.path.normcase(os.path.abspath(parent))
    return a == b or a.startswith(b + os.sep)


def resolve(repo):
    """<仓库根> → (根, docs/itest/, docs/itest/bug/)；防把 docs/itest/ 本身当根。"""
    root = norm_repo(repo)
    if os.path.normcase(os.path.basename(root)) == "itest":
        return None, "--repo 须＝仓库根（含 docs/itest/ 的那一层），不要传 docs/itest/ 本身"
    suite = os.path.join(root, "docs", "itest")
    if not under(suite, root):
        return None, "docs/itest/ 落点异常：%s" % suite
    return root, None


LANE_PREFIX = "itest/"


def slug(branch):
    """分支名 → 库内目录名：去掉 lane 前缀、其余 / 换 -；无 / 的存量旧式原样返回。"""
    b = branch[len(LANE_PREFIX):] if branch.startswith(LANE_PREFIX) else branch
    return b.replace("/", "-")


def valid_branch(branch, tag):
    if branch is None or branch.strip() == "":
        return None, fail(tag, "分支名为空：--branch <交付分支名> 必填（＝单内交付分支名，不空不猜）")
    if branch != branch.strip():
        return None, fail(tag, "分支名首尾含空白字符：%r" % branch)
    if re.search(r'[\s\\:*?"<>|]', branch) or ".." in branch:
        return None, fail(tag, "分支名含空白或非法字符：%s（只允许 itest/<父单号>-<范围>，或存量单层旧式名）" % branch)
    if branch.count("/") > 1 or ("/" in branch and not branch.startswith(LANE_PREFIX)):
        return None, fail(tag, "分支名只允许一个 itest/ 前缀：%s（如 itest/ABC-123-8mod；若分支名合法仍被拒，检查 _bug.py 是否为含 slug() 的版本）" % branch)
    if branch.startswith(LANE_PREFIX) and (not slug(branch) or slug(branch).startswith(".")):
        return None, fail(tag, "itest/ 前缀后缺 <父单号>-<范围>，或目录名以 . 开头：%s" % branch)
    return branch, None


def bug_dir(root, branch):
    return os.path.join(root, "docs", "itest", "bug", slug(branch))


def rel(root, path):
    return os.path.relpath(path, root).replace(os.sep, "/")


def read(path):
    try:
        return io.open(path, encoding="utf-8").read()
    except (OSError, UnicodeDecodeError):
        return ""


def skeleton(no, prefix, title):
    return "\n".join([
        "# %s %s" % (no, title),
        "",
        "- 编号：%s" % no,
        "- 级别：TODO",
        "- 类别：TODO",
        "- 根因归属：%s" % prefix,
        "- 标题：%s" % title,
        "- 取证来源（文档小节 ↔ 代码位置）：TODO",
        "- 预期（文档口径）：TODO",
        "- 实际（实测）：TODO",
        "- 复现步骤：",
        "  1. TODO",
        "- 状态：open",
        "- 解决时间：—",
        "- 回归轮次：—",
        "- 回归归档：—",
        "- 回归记录：—",
        "- 关闭时间：—",
        "- 关单证据：—",
        "- 豁免署名：—",
        "",
        "<!-- 级别取值＝%s；状态取值＝%s。三档归属语义与 require 档处理＝技能 bwitest-design-and-script"
        "「缺陷登记格式」节（正本）；本件＝docs/itest/itestcases/_gen/_bug.py new 落盘，文件名与序号禁手改，"
        "字段未填处须补齐后交付。 -->" % ("/".join(SEVERITIES), "/".join(STATUSES)),
        "",
    ])


EVIDENCE_FMT = "<仓库相对路径>::<key=value[,key=value]>（例：docs/itest/itestcases/_gen/m01.json::coverage.strategy>=16）"


def _dig(obj, path):
    """点分路径取值（支持 a.b 与 a[0].b）；缺失＝None。"""
    cur = obj
    for seg in str(path or "").split("."):
        if not seg:
            continue
        m = re.match(r"^(\w+)\[(\d+)\]$", seg)
        if m:
            key, idx = m.group(1), int(m.group(2))
            cur = (cur or {}).get(key) if isinstance(cur, dict) else None
            cur = cur[idx] if isinstance(cur, list) and len(cur) > idx else None
        else:
            cur = cur.get(seg) if isinstance(cur, dict) else None
        if cur is None:
            return None
    return cur


def check_evidence(root, branch, spec):
    """关单证据机检＝(ok, msg)。spec 形如 `路径::key>=N`。

    支持三类断言（够用即可，禁把本器做成通用表达式引擎）：
      - `<path>::<key>=<v>`           精确相等（v 自动按 int/true/false 解析）
      - `<path>::<key>>=N` / `<=N`    数值下/上界
      - `<path>::exists:<rel>`        文件存在
      - `<path>::grep:<text>`         文件文本包含
    path 相对于仓库根；`<rel>` 相对 path 所在目录。
    """
    spec = (spec or "").strip()
    if not spec:
        return False, "关单证据为空（closed 必须带可机检证据；拿不出证据＝记 waived 并署名）"
    path, _, expr = spec.partition("::")
    path, expr = path.strip(), expr.strip()
    if not path or not expr:
        return False, "关单证据格式不合规（应为 %s）：%r" % (EVIDENCE_FMT, spec)
    full = os.path.join(root, path.replace("/", os.sep))
    if not os.path.isfile(full):
        return False, "关单证据指向的文件不在盘：%s" % path
    if expr.startswith("exists:"):
        tgt = os.path.join(os.path.dirname(full), expr[len("exists:"):].strip())
        return (os.path.exists(tgt), "exists 断言：%s" % expr)
    if expr.startswith("grep:"):
        text = read(full)
        needle = expr[len("grep:"):].strip()
        return (needle in text, "grep 断言 %r %s" % (needle, "命中" if needle in text else "未命中"))
    m = re.match(r"^([\w.\[\]]+)\s*(>=|<=|==|=)\s*(.+)$", expr)
    if not m:
        return False, "关单证据断言不合法：%r（支持 =、>=、<=、exists:、grep:）" % expr
    key, op, want = m.group(1), m.group(2), m.group(3).strip()
    try:
        with io.open(full, encoding="utf-8-sig") as f:
            data = json.load(f)
    except (ValueError, OSError) as e:
        return False, "关单证据文件不可解析为 JSON：%s（%s）" % (path, e)
    got = _dig(data, key)
    if got is None:
        return False, "关单证据路径不存在：%s 里的 %s" % (path, key)
    if op in ("=", "=="):
        try:
            want_v = int(want)
        except ValueError:
            want_v = {"true": True, "false": False}.get(want.lower(), want)
        # 容器类断言：列表/字典按长度比较（`coverage.strategy`>=16 的常用形态）
        a = len(got) if isinstance(got, (list, dict, str)) else got
        b = len(want_v) if isinstance(want_v, (list, dict)) else want_v
        return (a == b, "断言 %s=%s 实际=%s" % (key, b, a))
    try:
        a = len(got) if isinstance(got, (list, dict, str)) else float(got)
        b = float(want)
    except (TypeError, ValueError):
        return False, "关单证据数值断言不合法：%s %s %s" % (key, op, want)
    ok = a >= b if op == ">=" else a <= b
    return (ok, "断言 %s %s %s 实际=%s" % (key, op, want, a))


def _status_of(path):
    """读缺陷文件的「- 状态：」当前值；缺失或非法＝open（不阻断清点）。"""
    m = STATUS_RE.search(read(path))
    st = (m.group(1).strip() if m else "") or "open"
    return st if st in STATUSES else "open"


def _field(text, rx):
    """取骨架某字段当前值；缺失＝空串。"""
    m = rx.search(text)
    return m.group(1).strip() if m else ""


def _set_field(text, rx, label, value):
    """把 `- <label>：` 行的值替换为 value；字段不存在则在「- 状态：」前插入。"""
    if rx.search(text):
        return rx.sub("- %s：%s" % (label, value), text, count=1)
    # 旧骨架无该字段：插在本组字段（状态/解决时间/回归…/关闭时间）末行之后，保持骨架字段序
    ends = [m.end() for m in (STATUS_RE.search(text), SOLVED_RE.search(text), ROUND_RE.search(text),
                              ARCHIVE_RE.search(text), RECORD_RE.search(text), CLOSED_RE.search(text))
            if m]
    line = "- %s：%s\n" % (label, value)
    if ends:
        i = text.find("\n", max(ends))
        i = len(text.rstrip("\n")) if i < 0 else i + 1
        return text[:i] + line + text[i:]
    return text.rstrip("\n") + "\n" + line


def _target(ddir, name):
    """缺陷文件名 → 绝对路径；只接受本脚本命名式且必须存在。"""
    if not NAME_RE.match(name or ""):
        return None, "文件名不合命名式：%s（应为 %s）" % (name, NAME_FMT)
    p = os.path.join(ddir, name)
    if not os.path.isfile(p):
        return None, "文件不存在：%s" % name
    return p, None


def scan(ddir, prefix=None, module=None):
    """分支目录 → 合规文件条目列表 [(name, prefix, module, seq)]，按名排序。"""
    if not os.path.isdir(ddir):
        return []
    out = []
    for name in sorted(os.listdir(ddir)):
        p = os.path.join(ddir, name)
        if not os.path.isfile(p):
            continue
        m = NAME_RE.match(name)
        if not m:
            continue
        if prefix and m.group(1) != prefix:
            continue
        if module and m.group(2) != module:
            continue
        out.append((name, m.group(1), m.group(2), int(m.group(3))))
    return out


def cmd_new(a):
    tag = "BUG_NEW"
    root, err = resolve(a.repo)
    if err:
        return fail(tag, err)
    branch, rc = valid_branch(a.branch, tag)
    if rc:
        return rc
    if a.prefix not in PREFIXES:
        return fail(tag, "前缀非法：%s（只允许 %s；三档语义判定＝bwitest-design-and-script「缺陷登记格式」节，"
                         "判不准归 require，不在本脚本）" % (a.prefix, "|".join(PREFIXES)))
    m = a.m.strip().lower()
    if not M_RE.match(m):
        return fail(tag, "模块编号不合法：%s（须 mNN 两位数字，例 m05）" % a.m)
    title = (a.title or "").strip()
    if not title:
        return fail(tag, "标题为空：--title <一句话标题> 必填")
    if "\n" in title or "\r" in title:
        return fail(tag, "标题含换行，一条缺陷一文件＝标题须单行")

    ddir = bug_dir(root, branch)
    if not under(ddir, os.path.join(root, "docs", "itest", "bug")):
        return fail(tag, "写域越界：%s（只允许写 docs/itest/bug/）" % ddir)
    peers = scan(ddir, a.prefix, m)
    for name, _, _, _ in peers:
        t = TITLE_RE.search(read(os.path.join(ddir, name)))
        if t and t.group(1).strip() == title:
            fail(tag, "重复登记：%s 内已有同前缀＋同模块＋同标题的 %s（未创建文件）"
                       "＝复用原文件或改标题后重跑" % (rel(root, ddir), name))
            return 3
    if a.seq:
        if not re.match(r"^\d{1,3}$", a.seq):
            return fail(tag, "序号不合法：%s（须数字，例 01）" % a.seq)
        seq = int(a.seq)
    else:
        seq = max([s for _, _, _, s in peers], default=0) + 1
    no = "%s-%s-%02d" % (a.prefix, m, seq)
    dst = os.path.join(ddir, no + ".md")
    if os.path.exists(dst):
        fail(tag, "文件已存在，不覆盖：%s＝换序号（--seq）或复用原文件" % rel(root, dst))
        return 3
    if a.dry_run:
        print("%s DRYRUN path=%s title=%s" % (tag, rel(root, dst), title))
        return 0
    os.makedirs(ddir, exist_ok=True)
    io.open(dst, "w", encoding="utf-8", newline="\n").write(skeleton(no, a.prefix, title))
    print("%s OK path=%s title=%s" % (tag, rel(root, dst), title))
    return 0


def _write(path, text, tag):
    tmp = path + ".tmp"
    io.open(tmp, "w", encoding="utf-8", newline="\n").write(text)
    os.replace(tmp, path)
    print("%s OK path=%s" % (tag, path))


def cmd_set(a):
    tag = "BUG_SET"
    root, err = resolve(a.repo)
    if err:
        return fail(tag, err)
    branch, rc = valid_branch(a.branch, tag)
    if rc:
        return rc
    p, err = _target(bug_dir(root, branch), a.file)
    if err:
        return fail(tag, err)
    if a.status not in STATUSES:
        return fail(tag, "状态非法：%s（只允许 %s；状态机正本＝bwitest-orchestrate §四-A）"
                         % (a.status, "|".join(STATUSES)))
    text = read(p)
    cur = _status_of(p)
    if a.status == "closed":
        return fail(tag, "禁跳过回归直接关闭：置 closed 请用 close 子命令（须 --round 与 --when）")
    if a.status == "fixed" and not (a.when or "").strip():
        return fail(tag, "置 fixed 必带 --when <ISO8601> 解决时间")
    text = _set_field(text, STATUS_RE, "状态", a.status)
    if (a.when or "").strip():
        text = _set_field(text, SOLVED_RE, "解决时间", a.when.strip())
    if (a.note or "").strip():
        old = _field(text, RECORD_RE)
        val = a.note.strip() if old in ("", "—") else "%s；%s" % (old, a.note.strip())
        text = _set_field(text, RECORD_RE, "回归记录", val)
    _write(p, text, tag)
    print("%s DETAIL %s：%s → %s" % (tag, a.file, cur, a.status))
    return 0


def cmd_close(a):
    tag = "BUG_CLOSE"
    root, err = resolve(a.repo)
    if err:
        return fail(tag, err)
    branch, rc = valid_branch(a.branch, tag)
    if rc:
        return rc
    p, err = _target(bug_dir(root, branch), a.file)
    if err:
        return fail(tag, err)
    when = (a.when or "").strip()
    rnd = (a.round or "").strip()
    arc = (a.archive or "").strip()
    if not when:
        return fail(tag, "关闭必带 --when <ISO8601>（关闭时间）")
    if not re.match(r"^R\d+$", rnd):
        return fail(tag, "回归轮次不合法：%r（须 R<数字>，例 R1；test／require 档无回归＝--round R0）" % rnd)
    if not arc:
        return fail(tag, "回归归档必填：code 档＝docs/itest/result/<运行时间戳>；test／require 档凭 G5 放行留痕＝写 `-`")
    prefix = NAME_RE.match(a.file).group(1)
    if prefix == "code" and arc == "-":
        return fail(tag, "code 档缺陷必须带回归归档目录（禁无回归证据关闭）：%s" % a.file)
    if arc != "-":
        adir = os.path.join(root, arc.replace("/", os.sep))
        if not under(adir, os.path.join(root, "docs", "itest", "result")):
            return fail(tag, "回归归档落点越界：%s（只允许 docs/itest/result/ 下目录）" % arc)
        if not os.path.isdir(adir):
            return fail(tag, "回归归档目录不存在：%s（先跑回归全量 run 再关闭）" % arc)
    text = read(p)
    cur = _status_of(p)
    if cur != "fixed":
        return fail(tag, "禁跳档关闭：%s 当前状态＝%s，须先 `set --status fixed --when <解决时间>` 再 close"
                         "（状态机 open→confirmed→fixed→closed，正本＝bwitest-orchestrate §四-A）" % (a.file, cur))
    evidence = (getattr(a, "evidence", "") or "").strip()
    if prefix in ("test", "require"):
        # test／require 档无回归，关单必须给「问题真的改了」的机检证据；给不出＝走 waive 署名
        ok, msg = check_evidence(root, branch, evidence)
        if not ok:
            return fail(tag, "%s（%s 档禁裸关单）" % (msg, prefix))
        print("%s EVIDENCE %s 成立：%s" % (tag, a.file, msg))
    text = _set_field(text, STATUS_RE, "状态", "closed")
    if _field(text, SOLVED_RE) in EMPTY:
        text = _set_field(text, SOLVED_RE, "解决时间", when)
    text = _set_field(text, ROUND_RE, "回归轮次", rnd)
    text = _set_field(text, ARCHIVE_RE, "回归归档", arc)
    text = _set_field(text, CLOSED_RE, "关闭时间", when)
    if evidence:
        text = _set_field(text, EVIDENCE_RE, "关单证据", evidence)
    _write(p, text, tag)
    print("%s DETAIL %s：%s → closed round=%s archive=%s" % (tag, a.file, cur, rnd, arc))
    return 0


def cmd_waive(a):
    """waived＝人工接受风险（非「已修好」）：必须署名，且不参与 closed 计数。

    与 closed 的语义分界：
      - closed＝问题已消除，附机检证据（test/require 档）或回归归档（code 档）
      - waived＝问题仍在，明确接受；须写谁接受、为什么、何时复审
    waived 在 check 读数里单独计数（waived=N），父任务收口判据要求「unclosed=0 或逐条 waived 已署名」。
    """
    tag = "BUG_WAIVE"
    root, err = resolve(a.repo)
    if err:
        return fail(tag, err)
    branch, rc = valid_branch(a.branch, tag)
    if rc:
        return rc
    p, err = _target(bug_dir(root, branch), a.file)
    if err:
        return fail(tag, err)
    who = (getattr(a, "by", "") or "").strip()
    why = (getattr(a, "reason", "") or "").strip()
    until = (getattr(a, "review_by", "") or "").strip()
    if not who or not why:
        return fail(tag, "waive 必带 --by <署名人> 与 --reason <接受理由>（无署名＝不放行）")
    when = (a.when or "").strip()
    if not when:
        return fail(tag, "waive 必带 --when <ISO8601>（豁免时间）")
    text = read(p)
    cur = _status_of(p)
    if cur == "closed":
        return fail(tag, "已 closed 的条目不转 waived：%s" % a.file)
    sign = "%s（%s）%s" % (who, when, why)
    if until:
        sign += "；复审 %s" % until
    text = _set_field(text, WAIVE_RE, "豁免署名", sign)
    text = _set_field(text, STATUS_RE, "状态", "waived")
    if _field(text, SOLVED_RE) in EMPTY:
        text = _set_field(text, SOLVED_RE, "解决时间", "—")
    _write(p, text, tag)
    print("%s DETAIL %s：%s → waived by=%s" % (tag, a.file, cur, who))
    return 0


def cmd_check(a):
    tag = "BUG_LEDGER"
    root, err = resolve(a.repo)
    if err:
        return fail(tag, err)
    branch, rc = valid_branch(a.branch, tag)
    if rc:
        return rc
    ddir = bug_dir(root, branch)
    exists = os.path.isdir(ddir)
    good, bad = [], []
    if exists:
        for name in sorted(os.listdir(ddir)):
            p = os.path.join(ddir, name)
            if not os.path.isfile(p):
                continue
            mt = NAME_RE.match(name)
            if mt:
                good.append((name, mt.group(1), mt.group(2), int(mt.group(3))))
            else:
                bad.append(name)
    counts = {p: 0 for p in PREFIXES}
    for _, p, _, _ in good:
        counts[p] += 1
    total = len(good)
    states, unclosed, waived_unsigned = {}, [], []
    for name, p, mm, s in good:
        st = _status_of(os.path.join(ddir, name))
        states[st] = states.get(st, 0) + 1
        if st == "waived":
            sign = _field(read(os.path.join(ddir, name)), WAIVE_RE)
            if sign in EMPTY:
                waived_unsigned.append(name)
            continue
        if st != "closed":
            unclosed.append((name, st))
    status = "PASS" if not bad else "FAIL"
    if a.json:
        print(json.dumps({
            "ok": not bad, "status": status, "branch": branch, "dir": rel(root, ddir),
            "dir_exists": exists, "total": total,
            "prefix": counts,
            "status_counts": states,
            "waived_count": states.get("waived", 0),
            "waived_unsigned": waived_unsigned,
            "unclosed_count": len(unclosed),
            "unclosed": [{"name": n, "status": s} for n, s in unclosed],
            "files": [{"name": n, "prefix": p, "module": mm, "seq": "%02d" % s} for n, p, mm, s in good],
            "bad": [{"name": n, "path": "%s/%s" % (rel(root, ddir), n)} for n in bad],
            "name_format": NAME_FMT,
        }, ensure_ascii=False, indent=1))
    else:
        print("%s %s branch=%s total=%d code=%d test=%d require=%d unclosed=%d waived=%d"
              % (tag, status, branch, total, counts["code"], counts["test"], counts["require"],
                 len(unclosed), states.get("waived", 0)))
        for n, s in unclosed:
            print("%s UNCLOSED %s（%s）＝父任务收口硬判据未过：未关条目禁写成「遗留项」"
                  % (tag, n, s))
        for n in waived_unsigned:
            print("%s FAIL waived 未署名：%s（waive 必须 --by/--reason，禁匿名豁免）" % (tag, n))
        if not exists:
            print("%s NOTE 目录不存在：%s（＝该分支无缺陷登记，非读数缺口）" % (tag, rel(root, ddir)))
        for n in bad:
            print("%s FAIL 不符合命名式：%s/%s（应为 %s）" % (tag, rel(root, ddir), n, NAME_FMT))
    return 0 if not bad else 1


def main():
    _utf8()
    ap = argparse.ArgumentParser(
        prog="_bug.py",
        description="缺陷登记落盘器：缺陷文件路径/命名/序号/字段骨架的唯一事实源（三档归属语义不在本脚本，"
                    "正本＝bwitest-design-and-script「缺陷登记格式」节）。",
        epilog="落点与命名：<仓库根>/docs/itest/bug/<slug>/<前缀>-<mNN>-<序号>.md（slug＝分支名去 itest/ 前缀、其余 /→-；前缀取值＝%s，"
               "序号＝同分支目录内「同前缀＋同模块」从 01 自增）。\n"
               "字段骨架（new 落盘，未填处＝TODO）：编号｜级别（%s）｜类别｜根因归属｜标题｜"
               "取证来源（文档小节 ↔ 代码位置）｜预期（文档口径）｜实际（实测）｜复现步骤｜状态（%s）｜"
               "解决时间｜回归轮次｜回归归档｜回归记录｜关闭时间。\n"
               "退出码：0 成功／1 check 不合规／2 参数非法／3 文件已存在。"
               % ("|".join(PREFIXES), "/".join(SEVERITIES), "/".join(STATUSES)),
        formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest="cmd")
    p1 = sub.add_parser("new", help="登记一条缺陷（创建 docs/itest/bug/<slug>/<前缀>-<mNN>-<序号>.md）")
    p1.add_argument("--repo", default=".", help="仓库根（含 docs/itest/ 的那一层），缺省当前目录")
    p1.add_argument("--branch", required=True, help="交付分支名（＝单内交付分支名原值，如 itest/ABC-123-8mod；目录名由 slug() 换算）")
    p1.add_argument("--m", required=True, help="模块编号 mNN（例 m05）")
    p1.add_argument("--prefix", required=True, help="根因归属前缀：%s（只校验取值，不判归属）" % "|".join(PREFIXES))
    p1.add_argument("--title", required=True, help="缺陷标题（单行）")
    p1.add_argument("--seq", help="指定序号（两位起，缺省＝同前缀＋同模块自增）")
    p1.add_argument("--dry-run", action="store_true", help="只算落点不写盘")
    p3 = sub.add_parser("set", help="改缺陷状态（只由编排岗在回归/放行结论后执行）")
    p3.add_argument("--repo", default=".")
    p3.add_argument("--branch", required=True)
    p3.add_argument("--file", required=True, help="缺陷文件名，如 code-m05-01.md")
    p3.add_argument("--status", required=True, help="%s（closed 请用 close 子命令）" % "|".join(STATUSES))
    p3.add_argument("--when", help="解决时间 ISO8601（置 fixed 必填）")
    p3.add_argument("--note", help="回归记录追加一行")
    p4 = sub.add_parser("close", help="回归通过后关闭一条缺陷（状态置 closed＋写回归轮次/归档/关闭时间）")
    p4.add_argument("--repo", default=".")
    p4.add_argument("--branch", required=True)
    p4.add_argument("--file", required=True)
    p4.add_argument("--when", required=True, help="关闭时间 ISO8601")
    p4.add_argument("--round", required=True, help="回归轮次 R<N>（test/require 档无回归＝R0）")
    p4.add_argument("--archive", required=True, help="回归归档目录 docs/itest/result/<时间戳>；test/require 档＝-")
    p4.add_argument("--evidence", default="",
                    help="关单证据（test/require 档必填，机检）：%s；给不出＝改用 waive 子命令署名豁免" % EVIDENCE_FMT)
    p5 = sub.add_parser("waive", help="人工接受风险（非已修好）：署名豁免，不参与 closed 计数")
    p5.add_argument("--repo", default=".")
    p5.add_argument("--branch", required=True)
    p5.add_argument("--file", required=True)
    p5.add_argument("--by", required=True, help="接受人（署名，禁匿名豁免）")
    p5.add_argument("--reason", required=True, help="接受理由（为何本轮不修）")
    p5.add_argument("--when", required=True, help="豁免时间 ISO8601")
    p5.add_argument("--review-by", default="", help="复审时间（可选）")
    p2 = sub.add_parser("check", help="清点某交付分支目录的缺陷台账（只读）")
    p2.add_argument("--repo", default=".", help="仓库根（含 docs/itest/ 的那一层），缺省当前目录")
    p2.add_argument("--branch", required=True, help="交付分支名原值（目录名由 slug() 换算）")
    p2.add_argument("--json", action="store_true", help="输出 JSON（编排岗取数用）")
    a = ap.parse_args()
    if a.cmd == "new":
        return cmd_new(a)
    if a.cmd == "check":
        return cmd_check(a)
    if a.cmd == "set":
        return cmd_set(a)
    if a.cmd == "waive":
        return cmd_waive(a)
    if a.cmd == "close":
        return cmd_close(a)
    ap.print_help()
    return 2


if __name__ == "__main__":
    sys.exit(main())
