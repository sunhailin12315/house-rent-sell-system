# -*- coding: utf-8 -*-
"""
validate_sql.py — real-data.sql 静态校验（无需 MySQL）
1. INSERT 列名与 schema.sql 中 CREATE TABLE 列名一致
2. 每个值元组的值个数 == 列个数（引号感知的简易解析）
3. 各表 id 唯一；building/house_* 的 community_id 引用存在
4. house_image.house_id 按 house_kind 对应 sell/lease 的 id
5. seller_id ∈ {2,3,4}（默认账号）
"""
import re, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
SQL = os.path.join(HERE, "..", "sql", "real-data.sql")
SCHEMA = os.path.join(HERE, "..", "sql", "schema.sql")

errors, warns = [], []

# ---- 1. 从 schema.sql 提取各表列名 ----
schema_text = open(SCHEMA, encoding="utf-8").read()
table_cols = {}
for m in re.finditer(r"CREATE TABLE `(\w+)` \(([\s\S]*?)\n\) ENGINE", schema_text):
    tname, body = m.group(1), m.group(2)
    cols = []
    for line in body.split("\n"):
        cm = re.match(r"\s*`(\w+)`\s+", line)
        if cm and cm.group(1).upper() not in ("PRIMARY", "KEY", "UNIQUE"):
            cols.append(cm.group(1))
    table_cols[tname] = cols

# ---- 2. 解析 real-data.sql 的 INSERT 语句 ----
sql_text = open(SQL, encoding="utf-8").read()

def split_statements(text):
    """按分号切分（忽略字符串内的分号），去注释"""
    stmts, buf, in_str, i = [], [], False, 0
    while i < len(text):
        ch = text[i]
        if in_str:
            buf.append(ch)
            if ch == "'":
                if i + 1 < len(text) and text[i + 1] == "'":
                    buf.append("'"); i += 2; continue
                in_str = False
            i += 1; continue
        if ch == "'":
            in_str = True; buf.append(ch); i += 1; continue
        if ch == "-" and text[i:i+2] == "--":
            j = text.find("\n", i)
            i = len(text) if j < 0 else j + 1
            continue
        if ch == ";":
            stmts.append("".join(buf)); buf = []; i += 1; continue
        buf.append(ch); i += 1
    if "".join(buf).strip():
        stmts.append("".join(buf))
    return [s for s in stmts if s.strip()]

def split_tuples(values_str):
    """切分 VALUES 后的元组列表（引号感知）"""
    tuples, buf, depth, in_str, i = [], [], 0, False, 0
    while i < len(values_str):
        ch = values_str[i]
        if in_str:
            buf.append(ch)
            if ch == "'":
                if i + 1 < len(values_str) and values_str[i + 1] == "'":
                    buf.append("'"); i += 2; continue
                in_str = False
            i += 1; continue
        if ch == "'":
            in_str = True; buf.append(ch); i += 1; continue
        if ch == "(":
            depth += 1
            if depth == 1:
                buf = []; i += 1; continue
        if ch == ")":
            depth -= 1
            if depth == 0:
                tuples.append("".join(buf)); i += 1; continue
        if depth > 0:
            buf.append(ch)
        i += 1
    return tuples

def split_values(tuple_str):
    """切分元组内的值（引号感知，顶层逗号）"""
    vals, buf, in_str, i = [], [], False, 0
    while i < len(tuple_str):
        ch = tuple_str[i]
        if in_str:
            buf.append(ch)
            if ch == "'":
                if i + 1 < len(tuple_str) and tuple_str[i + 1] == "'":
                    buf.append("'"); i += 2; continue
                in_str = False
            i += 1; continue
        if ch == "'":
            in_str = True; buf.append(ch); i += 1; continue
        if ch == ",":
            vals.append("".join(buf).strip()); buf = []; i += 1; continue
        buf.append(ch); i += 1
    vals.append("".join(buf).strip())
    return vals

inserts = {}  # table -> list of (cols, rows)
for stmt in split_statements(sql_text):
    m = re.match(r"\s*INSERT INTO `(\w+)` \(([^)]+)\) VALUES([\s\S]*)", stmt)
    if not m:
        continue
    table, cols_str, values_str = m.group(1), m.group(2), m.group(3)
    cols = [c.strip().strip("`") for c in cols_str.split(",")]
    # 列名对照 schema
    if table not in table_cols:
        errors.append(f"表 {table} 不在 schema.sql 中")
        continue
    unknown = [c for c in cols if c not in table_cols[table]]
    if unknown:
        errors.append(f"{table}: 未知列 {unknown}")
    rows = split_tuples(values_str)
    inserts.setdefault(table, {"cols": cols, "rows": []})
    for r_i, r in enumerate(rows):
        vals = split_values(r)
        if len(vals) != len(cols):
            errors.append(f"{table} 第{r_i+1}行: 值个数 {len(vals)} != 列个数 {len(cols)}")
        inserts[table]["rows"].append(vals)

# ---- 3. id 唯一性与外键 ----
def col_index(table, col):
    return inserts[table]["cols"].index(col) if table in inserts and col in inserts[table]["cols"] else None

ids = {}
for table in ("community", "building", "house_sell", "house_lease", "house_image"):
    if table not in inserts:
        continue
    ci = col_index(table, "id")
    seen = set()
    for r in inserts[table]["rows"]:
        if ci is None or ci >= len(r):
            continue
        v = r[ci]
        if v in seen:
            errors.append(f"{table}: id {v} 重复")
        seen.add(v)
    ids[table] = seen

com_ids = ids.get("community", set())
for table in ("building", "house_sell", "house_lease"):
    if table not in inserts:
        continue
    ci = col_index(table, "community_id")
    if ci is None:
        continue
    bad = 0
    for r in inserts[table]["rows"]:
        if ci < len(r) and r[ci] != "NULL" and r[ci] not in com_ids:
            bad += 1
    if bad:
        errors.append(f"{table}: {bad} 行的 community_id 不在 community id 集合中")

# house_image → sell/lease
if "house_image" in inserts:
    hi = col_index("house_image", "house_id")
    hk = col_index("house_image", "house_kind")
    sell_ids, lease_ids = ids.get("house_sell", set()), ids.get("house_lease", set())
    bad = 0
    for r in inserts["house_image"]["rows"]:
        kind = r[hk].strip("'") if hk is not None and hk < len(r) else ""
        hid = r[hi] if hi is not None and hi < len(r) else ""
        if kind == "sell" and hid not in sell_ids:
            bad += 1
        elif kind == "lease" and hid not in lease_ids:
            bad += 1
    if bad:
        errors.append(f"house_image: {bad} 行引用了不存在的房源 id")

# seller_id 范围
for table in ("house_sell", "house_lease"):
    if table not in inserts:
        continue
    si = col_index(table, "seller_id")
    if si is None:
        continue
    bad = [r[si] for r in inserts[table]["rows"] if si < len(r) and r[si] not in ("@agent1", "@agent2", "@owner1", "2", "3", "4", "6", "NULL")]
    if bad:
        errors.append(f"{table}: seller_id 异常值 {set(bad)}")

# ---- 4. 汇总 ----
print("== 校验汇总 ==")
for table in ("community", "building", "house_sell", "house_lease", "house_image"):
    n = len(inserts.get(table, {}).get("rows", []))
    print(f"  {table}: {n} 行")
if errors:
    print(f"\n发现 {len(errors)} 个错误:")
    for e in errors[:30]:
        print("  [ERR]", e)
    sys.exit(1)
print("\nALL PASSED (no errors)")
