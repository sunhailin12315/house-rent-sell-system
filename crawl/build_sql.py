# -*- coding: utf-8 -*-
"""
build_sql.py — 将 crawl/raw/*.json 的房天下真实数据转换为 sql/real-data.sql
==========================================================================
真实数据：小区（名称/区域/商圈/地址/均价/物业/建筑类别/产权/开发商）、
          售房源（标题/总价/户型/面积/朝向/装修/图片）、
          租盘（租金/押金方式/户型/面积/朝向/装修/楼层/图片/小区年代户数物业费）
模拟数据（SQL 内均有注释说明）：楼栋行、门牌号、房东姓名、联系电话、发布时间、审核状态分布
确定性：所有伪随机以实体 ID 为种子，重复运行生成完全相同的 SQL
"""
import json, os, re, random
from datetime import datetime, timedelta

HERE = os.path.dirname(os.path.abspath(__file__))
RAW = os.path.join(HERE, "raw")
OUT = os.path.join(HERE, "..", "sql", "real-data.sql")
CRAWL_DATE = "2026-12-27"

DISTRICT_ORDER = ["和平", "沈河", "皇姑", "铁西", "大东", "于洪", "浑南", "沈北新区", "苏家屯"]
REGION_MAP = {"和平": "和平区", "沈河": "沈河区", "皇姑": "皇姑区", "铁西": "铁西区",
              "大东": "大东区", "于洪": "于洪区", "浑南": "浑南区", "沈北新区": "沈北新区",
              "苏家屯": "苏家屯区"}
CN_NUM = {"一": 1, "二": 2, "两": 2, "三": 3, "四": 4, "五": 5, "六": 6}
ORIENT_TOKENS = ["南北", "东南", "西南", "东西", "东北", "西北", "南", "东", "西", "北"]
SURNAMES = "王李张刘陈杨黄赵吴周徐孙马朱胡郭何林罗高"


def load(name, default=None):
    p = os.path.join(RAW, name)
    if not os.path.exists(p):
        return default
    with open(p, encoding="utf-8") as f:
        return json.load(f)


def esc(s):
    """SQL 字符串转义（MySQL 默认反斜杠转义 + 单引号）"""
    if s is None:
        return "NULL"
    s = str(s).replace("\\", "\\\\").replace("'", "''")
    s = re.sub(r"[\r\n\t]+", " ", s).strip()
    return f"'{s}'" if s != "" else "''"


def num(v, fmt="%.2f"):
    return "NULL" if v is None else fmt % v


def qint(v):
    if v is None:
        return "NULL"
    try:
        return str(int(float(str(v).replace(",", ""))))
    except ValueError:
        return "NULL"


def parse_orient(title):
    if not title:
        return None
    for t in ORIENT_TOKENS:
        if t in title:
            return t
    return None


def parse_decor(title):
    if not title:
        return None
    if "豪装" in title or "豪华装修" in title:
        return "豪装"
    if "精装" in title:
        return "精装"
    if "简装" in title or "简单装修" in title:
        return "简装"
    if "毛坯" in title:
        return "毛坯"
    return None


def norm_decor(v):
    if not v:
        return None
    v = v.strip()
    if "豪" in v:
        return "豪装"
    if "精" in v:
        return "精装"
    if "简" in v:
        return "简装"
    if "毛" in v or "裸" in v:
        return "毛坯"
    return v


def picsum(seed):
    return f"https://picsum.photos/seed/{seed}/800/600"


def main():
    coms = load("selected-communities.json", [])
    cards = load("kept-lease-cards.json", [])
    details = {d["house_id"]: d for d in load("lease-details.json", [])}
    if not coms:
        raise SystemExit("缺少 selected-communities.json，请先运行 scrape.py / supplement.py")

    # 小区 → 租盘详情里的小区信息（年代/楼栋/户数/物业费/绿化率等）
    cinfo = {}
    for d in details.values():
        cid = d.get("community_id")
        if cid and cid not in cinfo:
            cinfo[cid] = d

    # ---- 小区排序与编号 ----
    def dkey(c):
        d = c.get("district") or ""
        return (DISTRICT_ORDER.index(d) if d in DISTRICT_ORDER else 99, c.get("name") or "")
    coms_sorted = sorted(coms, key=dkey)

    sql = []
    ap = sql.append

    # ============ 文件头 ============
    ap(f"""-- ===================================================================
--  二手房租售管理系统 · 真实数据包（沈阳）
--  生成时间：{CRAWL_DATE}    生成脚本：crawl/build_sql.py（可重复运行，结果确定）
-- -------------------------------------------------------------------
--  数据来源：房天下（fang.com）沈阳站公开页面，{CRAWL_DATE} 抓取：
--    · 小区：fangjia.fang.com 小区房价详情页
--      （名称/行政区/商圈/地址/12月挂牌参考均价/环比同比/建筑类别/物业公司/产权/开发商）
--    · 售房源：小区页「在售房源」板块
--      （真实挂牌标题/总价/户型/面积/图片，朝向与装修从标题解析）
--    · 租盘：zu.fang.com 租房列表及详情页
--      （真实租金/押付方式/户型/面积/朝向/楼层/装修/设施/图片，
--        及小区建筑年代/总楼栋/总户数/物业费/绿化率/容积率）
--    · 房源图片为房天下 CDN 外链（soufunimg.com，实测无防盗链），长期可能失效
--  模拟部分（非爬取，已按真实数据合理推造，仅用于演示）：
--    · 楼栋行（building 表，房天下不提供楼栋级明细）
--    · 房源门牌号（楼栋/单元/房号）、房东姓名、联系电话（1384 段虚拟号）
--    · 发布时间（2026-07 ~ 2026-12 均匀分布）、审核状态（约 1/7 待审核）
--  导入顺序：schema.sql → data.sql → 本脚本（本脚本幂等，可重复执行）
--  ID 约定：业务数据自 101 起，与 data.sql 示例数据（1~3）不冲突；
--  seller_id 通过文件头 @agent1/@agent2/@owner1 变量按用户名解析
--  （不同库自增顺序可能不同；账号未创建时为 NULL，不影响导入）
-- ===================================================================

USE `house_rebuild`;

-- 清理旧的真实数据（幂等重跑）
DELETE FROM `house_image` WHERE `id` >= 101;
DELETE FROM `house_lease` WHERE `id` >= 101;
DELETE FROM `house_sell`  WHERE `id` >= 101;
DELETE FROM `building`    WHERE `id` >= 101;
DELETE FROM `community`   WHERE `id` >= 101;

-- 默认账号 ID（按用户名解析，agent1/agent2 经纪人 + owner1 房主轮转挂房源）
SET @agent1 = (SELECT `id` FROM `sys_user` WHERE `username` = 'agent1' AND `del_flag` = 0 LIMIT 1);
SET @agent2 = (SELECT `id` FROM `sys_user` WHERE `username` = 'agent2' AND `del_flag` = 0 LIMIT 1);
SET @owner1 = (SELECT `id` FROM `sys_user` WHERE `username` = 'owner1' AND `del_flag` = 0 LIMIT 1);
""")

    base_time = datetime(2026, 7, 1, 8, 0, 0)

    def spread_time(idx):
        t = base_time + timedelta(days=(idx * 97) % 179, hours=(idx * 7) % 12, minutes=(idx * 13) % 60)
        return t.strftime("%Y-%m-%d %H:%M:%S")

    # ============ 小区 + 楼栋 ============
    ap("-- ---------------- 小区（真实数据） ----------------")
    com_rows, bld_rows = [], []
    bid = 100
    community_buildings = {}  # cid(fang) -> [ {id, building_no, unit_count, floor_count, households} ]
    for i, c in enumerate(coms_sorted):
        cid_num = 101 + i
        rng = random.Random(f"community-{c['id']}")
        district = c.get("district") or ""
        region = REGION_MAP.get(district, district + "区" if district else "")
        info = cinfo.get(c["id"], {})
        btype = c.get("建筑类别") or ""
        # 楼栋模拟：3~6 栋，楼层/单元数依建筑类别推造
        n_bld = 3 + rng.randint(0, 3)
        blds = []
        for b in range(n_bld):
            brng = random.Random(f"building-{c['id']}-{b}")
            if "板楼" in btype and "塔" not in btype:
                floors, units = 6 + brng.randint(0, 5), 2
            elif "塔楼" in btype or "塔" in btype:
                floors, units = 18 + brng.randint(0, 15), 3 + brng.randint(0, 1)
            else:
                floors, units = 11 + brng.randint(0, 15), 2 + brng.randint(0, 1)
            bid += 1
            households = floors * units * 2
            blds.append({"id": bid, "no": f"{b + 1}栋", "units": units, "floors": floors, "hh": households})
            bld_rows.append(
                f"({bid}, {cid_num}, '{blds[-1]['no']}', {units}, {floors}, {households}, "
                f"'{floors}层住宅，{units}单元', 'system', '{spread_time(bid)}', 'system', '{spread_time(bid)}', 0)")
        community_buildings[c["id"]] = blds
        # 小区真实字段
        real_buildings = qint(info.get("community_总楼栋数"))
        real_households = qint(info.get("community_总户数"))
        build_year = qint(info.get("community_建筑年代"))
        pm_fee = info.get("community_物业费")
        green = info.get("community_绿化率")
        ratio = info.get("community_容积率")
        sep = info.get("community_人车分流")
        facility_parts = []
        if pm_fee:
            facility_parts.append(f"物业费{pm_fee}")
        if green:
            facility_parts.append(f"绿化率{green}")
        if ratio:
            facility_parts.append(f"容积率{ratio}")
        if sep:
            facility_parts.append(f"人车分流:{sep}")
        if btype:
            facility_parts.append(btype)
        facility = "；".join(facility_parts)
        desc_parts = [f"位于{region}{c.get('biz_circle') or ''}板块"]
        if c.get("house_type"):
            desc_parts.append(f"{c['house_type']}社区")
        if c.get("开发公司"):
            desc_parts.append(f"开发商：{c['开发公司']}")
        if c.get("avg_price"):
            desc_parts.append(f"{CRAWL_DATE[5:7]}月挂牌参考均价{c['avg_price']:.0f}元/㎡")
        if c.get("产权结构"):
            desc_parts.append(c["产权结构"])
        description = "，".join(desc_parts) + "。"
        address = c.get("address") or info.get("community_address") or ""
        com_rows.append(
            f"({cid_num}, {esc(c['name'])}, {esc(address)}, {esc(region)}, NULL, NULL, "
            f"{real_buildings if real_buildings != 'NULL' else len(blds)}, {real_households}, "
            f"{esc(c.get('物业公司'))}, '', {esc(facility)}, {build_year}, {esc(description)}, "
            f"'system', '{spread_time(cid_num)}', 'system', '{spread_time(cid_num)}', 0)")
    ap("INSERT INTO `community` (`id`, `name`, `address`, `region`, `longitude`, `latitude`, "
       "`total_buildings`, `total_households`, `property_company`, `pm_contact`, `facility`, "
       "`build_year`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`) VALUES")
    ap(",\n".join(com_rows) + ";")
    ap("")
    ap("-- ---------------- 楼栋（模拟样例：房天下无楼栋级明细，按小区规模推造） ----------------")
    ap("INSERT INTO `building` (`id`, `community_id`, `building_no`, `unit_count`, `floor_count`, "
       "`total_households`, `description`, `create_by`, `create_time`, `update_by`, `update_time`, `del_flag`) VALUES")
    ap(",\n".join(bld_rows) + ";")
    ap("")

    # ============ 售房源 ============
    ap("-- ---------------- 售房源（真实挂牌：标题/总价/户型/面积/图片；门牌号与联系人模拟） ----------------")
    sell_rows, img_rows = [], []
    sid = 100
    iid = 100
    sell_count = 0
    for c in coms_sorted:
        blds = community_buildings.get(c["id"], [])
        for s in (c.get("sale_listings") or []):
            if not s.get("price_wan") or not s.get("size"):
                continue  # 信息不全的挂牌跳过
            sid += 1
            sell_count += 1
            cid_num = 101 + coms_sorted.index(c)
            title = s.get("title") or ""
            orient = parse_orient(title)
            decor = parse_decor(title)
            rng = random.Random(f"sell-{sid}")
            b = blds[rng.randrange(len(blds))] if blds else None
            if b:
                unit = 1 + rng.randrange(b["units"])
                floor = 1 + rng.randrange(b["floors"])
                address = f"{c['name']}{b['no']}{unit}单元{floor:02d}{unit:02d}"
            else:
                address = c["name"]
            owner = rng.choice(SURNAMES) + ("先生" if sid % 2 == 0 else "女士")
            seller = ["@agent1", "@agent2", "@owner1"][sid % 3]  # agent1 / agent2 / owner1 轮转
            mobile = f"138{4000000 + sid}"
            img = s.get("image") or picsum(f"sell{sid}")
            status = 0 if sid % 7 == 0 else 1  # 约 1/7 待审核（演示审核流程）
            remark = f"房天下在售房源（{CRAWL_DATE} 抓取）" + (f"：{s['url']}" if s.get("url") else "")
            desc = title if title else f"{s.get('layout') or ''}，{s['size']}㎡"
            sell_rows.append(
                f"({sid}, {cid_num}, {esc(address)}, {s['price_wan'] * 10000:.2f}, {s['size']:.2f}, "
                f"{esc(c.get('house_type') or '住宅')}, {esc(s.get('layout'))}, NULL, NULL, "
                f"{esc(orient)}, {esc(norm_decor(decor))}, {esc(owner)}, {seller}, '{mobile}', "
                f"{esc(img)}, {esc(desc)}, {esc(remark)}, {status}, 0, "
                f"'system', '{spread_time(sid)}', 'system', '{spread_time(sid)}', 0)")
            iid += 1
            img_rows.append(f"({iid}, {sid}, 'sell', {esc(img)}, 0, 'system', '{spread_time(sid)}', 'system', '{spread_time(sid)}', 0)")
    ap("INSERT INTO `house_sell` (`id`, `community_id`, `address`, `house_money`, `house_size`, "
       "`house_type`, `layout`, `floor`, `total_floor`, `orientation`, `decoration`, `house_owner`, "
       "`seller_id`, `mobile`, `image_url`, `description`, `remark`, `status`, `type`, "
       "`create_by`, `create_time`, `update_by`, `update_time`, `del_flag`) VALUES")
    ap(",\n".join(sell_rows) + ";")
    ap("")

    # ============ 租盘 ============
    ap("-- ---------------- 出租房源（真实租盘：租金/押付/户型/面积/朝向/装修/楼层/图片；门牌号与联系人模拟） ----------------")
    lease_rows = []
    lid = 100
    lease_count = 0
    card_by_id = {c["house_id"]: c for c in cards}
    # 按小区归组，保证同小区租盘挨着，便于阅读
    kept_sorted = sorted(
        [c for c in cards if c["house_id"] in details],
        key=lambda c: (dkey(next((x for x in coms_sorted if x["id"] == c["community_id"]), {"district": "", "name": ""})),
                       c["community_name"]))
    for card in kept_sorted:
        d = details[card["house_id"]]
        c = next((x for x in coms_sorted if x["id"] == card["community_id"]), None)
        if not c:
            continue
        rent = d.get("rent") or card.get("rent")
        if not rent:
            continue
        lease_count += 1
        lid += 1
        cid_num = 101 + coms_sorted.index(c)
        info_seg = [s.strip() for s in (card.get("info") or "").split("|") if s.strip()]
        lease_type = info_seg[0] if info_seg else ""
        size = None
        size_src = d.get("建筑面积")
        if size_src:
            m = re.search(r"([\d.]+)", size_src)
            size = float(m.group(1)) if m else None
        if size is None and len(info_seg) >= 3:
            m = re.search(r"([\d.]+)", info_seg[2])
            size = float(m.group(1)) if m else None
        layout = d.get("户型") or (info_seg[1] if len(info_seg) >= 2 else None)
        orient = d.get("朝向")
        if not orient and len(info_seg) >= 4:
            orient = re.sub(r"^朝", "", info_seg[3]) or None
        decor = norm_decor(d.get("装修"))
        total_floor = d.get("total_floor")
        floor_level = d.get("floor_level")
        pay_mode = d.get("pay_mode") or ""
        # 押金 = 租金 × 押月数（押一付三 → 1 个月）
        dep_months = 1
        m = re.search(r"押([一二两三四五])", pay_mode)
        if m:
            dep_months = CN_NUM.get(m.group(1), 1)
        init_money = rent * dep_months
        rng = random.Random(f"lease-{lid}")
        blds = community_buildings.get(c["id"], [])
        b = blds[rng.randrange(len(blds))] if blds else None
        if b:
            unit = 1 + rng.randrange(b["units"])
            floor = 1 + rng.randrange(b["floors"])
            address = f"{c['name']}{b['no']}{unit}单元{floor:02d}{unit:02d}"
        else:
            address = c["name"]
        owner = rng.choice(SURNAMES) + ("先生" if lid % 2 == 0 else "女士")
        seller = ["@agent1", "@agent2", "@owner1"][lid % 3]
        mobile = f"138{4100000 + lid}"
        img = card.get("image") or picsum(f"lease{lid}")
        status = 0 if lid % 7 == 0 else 1
        tags = "、".join(card.get("tags") or [])
        remark_parts = []
        if floor_level:
            remark_parts.append(f"{floor_level}（共{total_floor}层）" if total_floor else floor_level)
        if pay_mode:
            remark_parts.append(pay_mode)
        if lease_type:
            remark_parts.append(lease_type)
        if tags:
            remark_parts.append(tags)
        remark = f"房天下租盘（{CRAWL_DATE} 抓取）：" + "，".join(remark_parts)
        desc_parts = [p for p in [lease_type, layout, f"{size}㎡" if size else None,
                                  f"{decor}装修" if decor else None] if p]
        if orient:
            # 单字朝向加"朝"（朝南），复合朝向原样（南北）
            desc_parts.append(orient if orient in ("南北", "东西", "东南", "西南", "东北", "西北") else f"朝{orient}")
        description = "，".join(desc_parts)
        lease_rows.append(
            f"({lid}, {cid_num}, {esc(address)}, {rent:.2f}, {init_money:.2f}, {num(size)}, "
            f"{esc(c.get('house_type') or '住宅')}, {esc(layout)}, NULL, {qint(total_floor)}, "
            f"{esc(orient)}, {esc(decor)}, {esc(owner)}, {seller}, '{mobile}', "
            f"{esc(img)}, {esc(description)}, {esc(remark)}, {status}, 0, "
            f"'system', '{spread_time(lid)}', 'system', '{spread_time(lid)}', 0)")
        iid += 1
        img_rows.append(f"({iid}, {lid}, 'lease', {esc(img)}, 0, 'system', '{spread_time(lid)}', 'system', '{spread_time(lid)}', 0)")
    ap("INSERT INTO `house_lease` (`id`, `community_id`, `address`, `house_money`, `init_money`, "
       "`house_size`, `house_type`, `layout`, `floor`, `total_floor`, `orientation`, `decoration`, "
       "`house_owner`, `seller_id`, `mobile`, `image_url`, `description`, `remark`, `status`, `type`, "
       "`create_by`, `create_time`, `update_by`, `update_time`, `del_flag`) VALUES")
    ap(",\n".join(lease_rows) + ";")
    ap("")

    # ============ 图片 ============
    ap("-- ---------------- 房源图片（房天下 CDN 真实图外链；house_kind 关联 lease/sell） ----------------")
    ap("INSERT INTO `house_image` (`id`, `house_id`, `house_kind`, `url`, `sort`, "
       "`create_by`, `create_time`, `update_by`, `update_time`, `del_flag`) VALUES")
    ap(",\n".join(img_rows) + ";")
    ap("")
    ap(f"-- 真实数据导入完成：小区 {len(com_rows)} · 楼栋 {len(bld_rows)}（模拟） · "
       f"售房源 {sell_count} · 出租房源 {lease_count} · 图片 {len(img_rows)}")
    ap(f"-- 数据来源：房天下沈阳站（{CRAWL_DATE} 抓取）；模拟字段说明见文件头")

    out_path = os.path.abspath(OUT)
    with open(out_path, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(sql) + "\n")
    size_kb = os.path.getsize(out_path) / 1024
    print(f"生成 {out_path}")
    print(f"小区 {len(com_rows)} | 楼栋 {len(bld_rows)} | 售房源 {sell_count} | 租盘 {lease_count} | 图片 {len(img_rows)} | {size_kb:.0f} KB")


if __name__ == "__main__":
    main()
