# -*- coding: utf-8 -*-
"""
房天下（fang.com）沈阳站真实数据爬虫
====================================
数据源（均为公开页面，仅抓取展示级数据，控制频率）：
  1. 区县小区排行榜  m.fang.com/fangjia/sy_list_{did}/     → 小区ID/名称/区县
  2. 小区房价详情页  fangjia.fang.com/sy/process/{cid}.htm → 地址/均价/环比同比/物业/建筑类别 + 在售房源
  3. 租房列表页      zu.fang.com/sy/ 及 /sy/house/i3{N}/   → 租盘卡片（小区/户型/面积/朝向/租金）
  4. 租房详情页      zu.fang.com/sy/chuzu/3_{hid}_1.htm    → 楼层/装修/付款 + 小区信息（年代/楼栋/户数/物业费）

输出：crawl/raw/*.json（原始解析结果），由 build_sql.py 生成 sql/real-data.sql

用法：
  python scrape.py --test     # 小规模试抓（校验解析）
  python scrape.py            # 完整抓取
"""
import re, json, time, os, sys, random, threading, gzip, urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed

HERE = os.path.dirname(os.path.abspath(__file__))
RAW = os.path.join(HERE, "raw")
os.makedirs(RAW, exist_ok=True)

UA = ("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
      "(KHTML, like Gecko) Chrome/120.0 Safari/537.36")

_rate_lock = threading.Lock()
_last_req = [0.0]
MIN_INTERVAL = 0.35  # 全局最小请求间隔（秒），礼貌抓取

def fetch(url, retries=3, timeout=30):
    """抓取页面，自动处理 gzip 与 UTF-8/GBK 编码。失败返回 None。"""
    for attempt in range(retries):
        with _rate_lock:
            wait = MIN_INTERVAL - (time.time() - _last_req[0])
            if wait > 0:
                time.sleep(wait)
            _last_req[0] = time.time()
        try:
            req = urllib.request.Request(url, headers={
                "User-Agent": UA,
                "Accept": "gzip, deflate",
                "Accept-Language": "zh-CN,zh;q=0.9",
            })
            with urllib.request.urlopen(req, timeout=timeout) as resp:
                raw = resp.read()
                if resp.headers.get("Content-Encoding") == "gzip" or raw[:2] == b"\x1f\x8b":
                    raw = gzip.decompress(raw)
            try:
                return raw.decode("utf-8")
            except UnicodeDecodeError:
                return raw.decode("gbk", errors="replace")
        except Exception as e:
            if attempt == retries - 1:
                print(f"  [FAIL] {url} : {e}")
                return None
            time.sleep(1.2 * (attempt + 1) + random.random())
    return None

def save_json(name, data):
    path = os.path.join(RAW, name)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
    print(f"  [SAVE] {name}  ({len(data) if isinstance(data, list) else 'obj'})")

def strip_tags(html):
    t = re.sub(r"<script[\s\S]*?</script>", "", html)
    t = re.sub(r"<style[\s\S]*?</style>", "", t)
    t = re.sub(r"<[^>]+>", "\n", t)
    return t.replace("&nbsp;", " ")

def to_lines(html):
    return [l.strip() for l in strip_tags(html).split("\n") if l.strip()]

# =====================================================================
# Phase 1: 区县小区排行榜 → 小区候选（id, name, district）
# =====================================================================
DISTRICTS = [
    ("和平", 242), ("浑南", 14854), ("沈河", 243), ("皇姑", 244),
    ("铁西", 246), ("于洪", 250), ("大东", 245), ("沈北新区", 887),
    ("苏家屯", 247), ("沈北周边", 14816), ("新民", 10043), ("辽中", 10044),
    ("康平", 10045), ("法库", 10046),
]

def scrape_districts():
    print("== Phase 1: 区县小区排行榜 ==")
    candidates = {}  # cid -> {id, name, district, rank_price}
    for district, did in DISTRICTS:
        url = f"https://m.fang.com/fangjia/sy_list_{did}/"
        html = fetch(url)
        if not html:
            print(f"  [SKIP] {district} {url}")
            continue
        # 排行榜条目: <a href="https://m.fang.com/fangjia/xiaoqu/sy/{cid}.html">...<h3 class="lp">名称</h3><span class="price"><i>价格</i>元/m²
        for m in re.finditer(
                r'fangjia/xiaoqu/sy/(\d+)\.html">[\s\S]{0,400}?class="lp">([^<]+)</h3>[\s\S]{0,200}?class="price"><i>([\d.]+)</i>',
                html):
            cid, name, price = m.group(1), m.group(2).strip(), m.group(3)
            if cid not in candidates:
                candidates[cid] = {"id": cid, "name": name, "district": district,
                                   "rank_price": float(price) if price else None}
        print(f"  [OK] {district}: 累计候选 {len(candidates)}")
        time.sleep(0.3)
    save_json("district-communities.json", list(candidates.values()))
    return candidates

# =====================================================================
# Phase 2: 租房列表页 → 租盘卡片
# =====================================================================
def parse_lease_cards(html):
    cards = []
    blocks = html.split('<dl class="list')[1:]
    for b in blocks:
        b = b[:4000]
        hid_m = re.search(r"chuzu/\d?_?(\d+)_\d+\.htm", b) or re.search(r'HouseId&quot;:&quot;(\d+)', b)
        if not hid_m:
            continue
        hid = hid_m.group(1)
        title_m = re.search(r'title="([^"]{4,120})"', b)
        info_m = re.search(r'<p class="font15 mt12 bold">([\s\S]{0,300}?)</p>', b)
        info = ""
        if info_m:
            info = re.sub(r"<[^>]+>", "|", info_m.group(1))
            info = re.sub(r"\|+", "|", info).strip("|")
        tags = re.findall(r'<span class="note[^"]*">([^<]+)</span>', b)
        dist_m = re.search(r'house-a(\d+)/"[^>]*><span>([^<]+)</span>', b)
        biz_m = re.search(r'house-a\d+-b(\d+)/"[^>]*><span>([^<]+)</span>', b)
        xq_m = re.search(r'house-xm(\d+)/"[^>]*><span>([^<]+)</span>', b)
        price_m = re.search(r'<span class="price">(\d+)</span>', b)
        img_m = re.search(r'data-original="([^"]+)"', b)
        cards.append({
            "house_id": hid,
            "title": title_m.group(1).strip() if title_m else "",
            "info": info,                       # 如: 整租|2室|95㎡|朝北
            "tags": tags,                        # 如: 南北通透
            "district": dist_m.group(2) if dist_m else "",
            "biz_circle": biz_m.group(2) if biz_m else "",
            "community_id": xq_m.group(1) if xq_m else "",
            "community_name": xq_m.group(2) if xq_m else "",
            "rent": int(price_m.group(1)) if price_m else None,
            "image": ("https:" + img_m.group(1)) if img_m and img_m.group(1).startswith("//") else (img_m.group(1) if img_m else ""),
            "url": f"https://zu.fang.com/sy/chuzu/3_{hid}_1.htm",
        })
    return cards

def scrape_lease_lists(pages=4):
    print(f"== Phase 2: 租房列表页（{pages} 页）==")
    all_cards, seen = [], set()
    for p in range(1, pages + 1):
        url = "https://zu.fang.com/sy/" if p == 1 else f"https://zu.fang.com/sy/house/i3{p}/"
        html = fetch(url)
        if not html:
            continue
        cards = parse_lease_cards(html)
        new = [c for c in cards if c["house_id"] not in seen]
        for c in new:
            seen.add(c["house_id"])
        all_cards.extend(new)
        print(f"  [OK] 第{p}页: +{len(new)} 张卡片（累计 {len(all_cards)}）")
    save_json("lease-cards.json", all_cards)
    return all_cards

# =====================================================================
# Phase 3: 小区房价详情页（PC）→ 小区字段 + 在售房源
# =====================================================================
def parse_community_page(html):
    """解析小区房价详情页。返回 None 表示该 ID 无二手房小区页（新盘重定向等）。"""
    # 页面类型校验：有效小区页标题形如 "XX房价走势_XX多少钱一平-房天下沈阳查房价网"
    tm = re.search(r"<title>([\s\S]*?)</title>", html)
    title = tm.group(1).strip() if tm else ""
    if "房价走势" not in title or "多少钱一平" not in title:
        return None  # 通用页/楼盘页重定向，非小区页

    lines = to_lines(html)
    c = {}
    # 面包屑: 沈阳房价 > 和平房价 > 中山广场房价 > XX房价
    KNOWN_D = {"和平", "沈河", "皇姑", "铁西", "大东", "于洪", "浑南", "沈北新区", "苏家屯"}
    for i, l in enumerate(lines[:400]):
        if l == "小区均价":
            # 标准布局：名称/类型/区/商圈/地址 依次在均价行前 5~1 行
            # 无资料页可能缺地址行（且面包屑残留混入）→ 字段整体前移一行，用 district 校验识别
            off = 5
            if i >= 3 and lines[i - 3] not in KNOWN_D and i >= 2 and lines[i - 2] in KNOWN_D:
                off = 4
            c["name"] = lines[i - off] if i >= off else None
            c["house_type"] = lines[i - off + 1] if i >= off - 1 else None
            c["district"] = lines[i - off + 2] if i >= off - 2 else None
            c["biz_circle"] = lines[i - off + 3] if i >= off - 3 else None
            c["address"] = lines[i - 1] if off == 5 and i >= 1 else None
            # 均价数值
            try:
                c["avg_price"] = float(lines[i + 1])
            except (IndexError, ValueError):
                c["avg_price"] = None
            # 环比/同比：按标签找值（标签行的下一行是数值；"暂无"视为无数据）
            for j in range(i + 1, min(i + 12, len(lines))):
                if lines[j] == "环比" and j + 1 < len(lines) and lines[j + 1] != "暂无":
                    c["mom"] = lines[j + 1]
                elif lines[j] == "同比" and j + 1 < len(lines) and lines[j + 1] != "暂无":
                    c["yoy"] = lines[j + 1]
            # 商圈均价 / 区县均价（"XX商圈" 行后跟 "N元/平"）
            for j in range(i + 6, min(i + 24, len(lines))):
                if lines[j].endswith("商圈") and j + 1 < len(lines):
                    pm = re.match(r"([\d.]+)元/平", lines[j + 1])
                    if pm:
                        c["biz_avg_price"] = float(pm.group(1))
                elif re.fullmatch(r"[\u4e00-\u9fa5]{2,}(区|县)", lines[j]) and j + 1 < len(lines):
                    pm = re.match(r"([\d.]+)元/平", lines[j + 1])
                    if pm:
                        c["district_avg_price"] = float(pm.group(1))
            break
    if not c.get("name"):
        return None
    # 开发公司/建筑类别/物业公司/产权结构（标签与值可能分行）
    text_full = "\n".join(lines)
    for key in ["开发公司", "建筑类别", "物业公司", "产权结构"]:
        m = re.search(re.escape(key) + r"：?\s*\n?([^\n]+)", text_full)
        if m:
            val = m.group(1).strip()
            c[key] = val if (val and val != "暂无资料") else None
    # 在售房源块：ul#pcxqfangjia_B06_02 内每个 li 一套 title/price/em
    sells = []
    um = re.search(r'<ul class="esf-sell clearfix" id="pcxqfangjia_B06_02">([\s\S]*?)</ul>', html)
    if um:
        for li in re.finditer(r"<li[\s\S]*?</li>", um.group(1)):
            block = li.group(0)
            t = re.search(r'title="([^"]{4,150})"', block)
            p = re.search(r'<span class="price">([\d.]+)\s*万', block)
            e = re.search(r"<em>([^<]+)</em>", block)
            img = re.search(r'<img src="([^"]+)"', block)
            url = re.search(r'href="(//sy\.esf\.fang\.com/chushou/[^"]+)"', block)
            layout = size = None
            if e:
                em = re.match(r"([\d室厅卫\-]+)\s*/\s*([\d.]+)\s*㎡", e.group(1).strip())
                if em:
                    layout, size = em.group(1), float(em.group(2))
            sells.append({
                "title": t.group(1).strip() if t else "",
                "price_wan": float(p.group(1)) if p else None,
                "layout": layout,
                "size": size,
                "image": ("https:" + img.group(1)) if img and img.group(1).startswith("//") else (img.group(1) if img else ""),
                "url": ("https:" + url.group(1)) if url and url.group(1).startswith("//") else (url.group(1) if url else ""),
            })
    c["sale_listings"] = sells
    return c

def scrape_communities(cids, workers=4):
    print(f"== Phase 3: 小区详情页（{len(cids)} 个）==")
    results = {}
    def work(cid):
        html = fetch(f"https://fangjia.fang.com/sy/process/{cid}.htm")
        if not html:
            return cid, None
        return cid, parse_community_page(html)
    with ThreadPoolExecutor(max_workers=workers) as ex:
        futs = {ex.submit(work, cid): cid for cid in cids}
        done = 0
        for fu in as_completed(futs):
            cid, data = fu.result()
            done += 1
            if data and data.get("name"):
                data["id"] = cid
                results[cid] = data
            if done % 10 == 0:
                print(f"  进度 {done}/{len(cids)}")
    save_json("communities.json", list(results.values()))
    return results

# =====================================================================
# Phase 4: 租房详情页 → 完整租盘字段 + 小区信息
# =====================================================================
def parse_lease_detail(html):
    d = {}
    # 价格与付款: <i>3700</i>元/月 （押一付三）
    m = re.search(r"<i>(\d+)</i>\s*元/月\s*（([^）]+)）", html)
    if m:
        d["rent"] = int(m.group(1))
        d["pay_mode"] = m.group(2).strip()
    # 房源信息块: <div class="tt">值</div><div class="font14">标签</div>
    for m in re.finditer(r'<div class="tt">\s*([^<]*?)\s*</div><div class="font14">([^<]+)</div>', html):
        val, label = m.group(1).strip(), m.group(2).strip()
        if label in ("出租方式", "户型", "建筑面积", "朝向", "装修"):
            d[label] = val
        elif label.startswith("楼层"):
            fm = re.search(r"共(\d+)层", label)
            d["floor_level"] = val
            if fm:
                d["total_floor"] = int(fm.group(1))
    # 小区信息块: <span class="lab">键</span><span class="rcont">值</span>
    for m in re.finditer(r'<span class="lab">([^<]+)</span><span class="rcont">([^<]+)</span>', html):
        k, v = m.group(1).strip(), m.group(2).strip()
        if k in ("物业类型", "建筑类型", "绿化率", "容积率", "人车分流", "总楼栋数", "总户数"):
            d["community_" + k] = v
        elif k == "物业费用":
            d["community_物业费"] = v
        elif k == "建筑年代":
            ym = re.search(r"(\d{4})", v)
            d["community_建筑年代"] = int(ym.group(1)) if ym else v
    # 小区名与地址（右侧栏）
    xm = re.search(r'house-xm(\d+)/"[^>]*class="link-under">([^<]+)</a>', html)
    if xm:
        d["community_id"], d["community_name"] = xm.group(1), xm.group(2).strip()
    am = re.search(r'地&nbsp;{2,}址</div><div class="rcont"><a[^>]*>([^<]+)</a>', html)
    if not am:
        am = re.search(r'址</div><div class="rcont"><a[^>]*>([^<]+)</a>', html)
    if am:
        d["community_address"] = am.group(1).strip()
    # 设施列表
    facs = re.findall(r'<li[^>]*>([^<]{1,12})</li>', html)
    known_fac = {"床", "宽带", "暖气", "电视", "空调", "冰箱", "洗衣机", "热水器", "煤气",
                 "家具", "微波炉", "卫生间", "沙发", "衣柜", "阳台", "电梯", "抽油烟机",
                 "智能门锁", "橱柜", "燃气炉", "电磁炉", "餐桌", "电话", "厨具", "独立卫生间",
                 "独立阳台", "露台", "阁楼", "游泳池", "阳光房", "可做蒸"}
    d["facilities"] = [f.strip() for f in facs if f.strip() in known_fac][:20]
    # 房源描述（核心卖点区域文本）
    tm = re.search(r"<title>([\s\S]*?)</title>", html)
    d["title"] = tm.group(1).strip() if tm else ""
    return d

def scrape_lease_details(urls, workers=4):
    print(f"== Phase 4: 租房详情页（{len(urls)} 个）==")
    results = {}
    def work(item):
        hid, url = item
        html = fetch(url)
        if not html:
            return hid, None
        return hid, parse_lease_detail(html)
    with ThreadPoolExecutor(max_workers=workers) as ex:
        futs = {ex.submit(work, it): it for it in urls}
        done = 0
        for fu in as_completed(futs):
            hid, data = fu.result()
            done += 1
            if data:
                data["house_id"] = hid
                results[hid] = data
            if done % 20 == 0:
                print(f"  进度 {done}/{len(urls)}")
    save_json("lease-details.json", list(results.values()))
    return results

# =====================================================================
# 主流程
# =====================================================================
def main(test=False):
    random.seed(42)
    if test:
        print("### TEST 模式 ###")
        cands = scrape_districts()
        # 试抓：每区第1个候选，最多6个
        by_dist = {}
        for c in cands.values():
            by_dist.setdefault(c["district"], []).append(c)
        test_cids = []
        for d, lst in by_dist.items():
            test_cids.extend([c["id"] for c in lst[:1]])
            if len(test_cids) >= 6:
                break
        coms = scrape_communities(test_cids[:6])
        cards = scrape_lease_lists(pages=1)
        keep = [c for c in cards if c["community_id"]][:5]
        details = scrape_lease_details([(c["house_id"], c["url"]) for c in keep])
        print("TEST 完成。检查 raw/ 下的 JSON。")
        return

    # ---- 完整抓取 ----
    cands = scrape_districts()

    # 候选选择：主城区/近郊 9 区轮流取（每区多备候选，部分会因"新盘无小区页"失效）
    URBAN = {"和平", "浑南", "沈河", "皇姑", "铁西", "于洪", "大东", "沈北新区", "苏家屯"}
    by_dist = {}
    for c in cands.values():
        if c["district"] in URBAN:
            by_dist.setdefault(c["district"], []).append(c)
    fetch_list, di = [], 0
    while di < 7:  # 每区最多取 7 个候选
        for d in sorted(by_dist):
            lst = by_dist[d]
            if di < len(lst):
                fetch_list.append(lst[di])
        di += 1
    print(f"抓取 {len(fetch_list)} 个候选小区页（9 区轮流，失效自动淘汰）")

    coms_all = scrape_communities([c["id"] for c in fetch_list])

    # 每区保留最多 5 个有效小区（合计约 40~45）
    per_dist, sel_ids = {}, []
    for c in fetch_list:
        data = coms_all.get(c["id"])
        if not data:
            continue
        d = data.get("district") or c["district"]
        if per_dist.get(d, 0) >= 5:
            continue
        per_dist[d] = per_dist.get(d, 0) + 1
        sel_ids.append(c["id"])
    print(f"有效小区 {len(sel_ids)} 个：{per_dist}")

    cards = scrape_lease_lists(pages=4)

    # 租盘引用但未选中的小区 → 补充（上限 12 个）
    sel_set = set(sel_ids)
    extra, extra_ids = {}, []
    for c in cards:
        cid = c["community_id"]
        if cid and cid not in sel_set and cid not in extra and len(extra_ids) < 12:
            extra[cid] = True
            extra_ids.append(cid)
    print(f"租盘补充小区 {len(extra_ids)} 个")

    all_cids = sel_ids + extra_ids
    coms = scrape_communities(all_cids)

    # 保留的租盘：小区在最终集合内，上限 120
    final_cids = set(coms.keys())
    kept = [c for c in cards if c["community_id"] in final_cids][:120]
    print(f"保留租盘 {len(kept)} 条")
    details = scrape_lease_details([(c["house_id"], c["url"]) for c in kept])

    save_json("selected-communities.json", [coms[cid] for cid in all_cids if cid in coms])
    save_json("kept-lease-cards.json", kept)
    print("== 抓取完成 ==")

if __name__ == "__main__":
    main(test="--test" in sys.argv)
