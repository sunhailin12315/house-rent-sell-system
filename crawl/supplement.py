# -*- coding: utf-8 -*-
"""
增量补充：按租盘卡片数挑热门小区补抓，提高租盘保留量
- 不重抓已有数据（小区页/租盘详情按 id 跳过）
- 更新 raw/selected-communities.json / kept-lease-cards.json / lease-details.json
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from scrape import fetch, parse_community_page, parse_lease_detail, save_json, ThreadPoolExecutor, as_completed

RAW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "raw")

def load(name, default=None):
    p = os.path.join(RAW, name)
    if not os.path.exists(p):
        return default
    with open(p, encoding="utf-8") as f:
        return json.load(f)

def main():
    all_cards = load("lease-cards.json", [])
    coms = {c["id"]: c for c in load("selected-communities.json", [])}
    details = {d["house_id"]: d for d in load("lease-details.json", [])}
    print(f"现状：小区 {len(coms)}，租盘卡片 {len(all_cards)}，租盘详情 {len(details)}")

    # 按卡片数统计每个小区的热度
    heat = {}
    for c in all_cards:
        cid = c["community_id"]
        if cid:
            heat[cid] = heat.get(cid, 0) + 1
    missing = sorted([(n, cid) for cid, n in heat.items() if cid not in coms],
                     key=lambda x: -x[0])
    print(f"卡片涉及小区 {len(heat)} 个，未选中 {len(missing)} 个；补抓热度前 25")
    new_cids = [cid for _, cid in missing[:25]]

    # 抓新小区页
    def work(cid):
        html = fetch(f"https://fangjia.fang.com/sy/process/{cid}.htm")
        if not html:
            return cid, None
        data = parse_community_page(html)
        if data:
            data["id"] = cid
        return cid, data
    with ThreadPoolExecutor(max_workers=4) as ex:
        futs = [ex.submit(work, cid) for cid in new_cids]
        for fu in as_completed(futs):
            cid, data = fu.result()
            if data and data.get("name"):
                coms[cid] = data
    print(f"补抓后小区总数：{len(coms)}")

    # 重新保留租盘：小区在集合内，按卡片顺序取前 120
    kept = [c for c in all_cards if c["community_id"] in coms][:120]
    print(f"保留租盘：{len(kept)} 条")

    # 抓缺失的租盘详情
    todo = [(c["house_id"], c["url"]) for c in kept if c["house_id"] not in details]
    print(f"待抓详情：{len(todo)} 条")
    def work2(item):
        hid, url = item
        html = fetch(url)
        return hid, (parse_lease_detail(html) if html else None)
    with ThreadPoolExecutor(max_workers=4) as ex:
        futs = [ex.submit(work2, it) for it in todo]
        done = 0
        for fu in as_completed(futs):
            hid, data = fu.result()
            done += 1
            if data:
                data["house_id"] = hid
                details[hid] = data
            if done % 20 == 0:
                print(f"  详情进度 {done}/{len(todo)}")
    print(f"租盘详情总数：{len(details)}")

    save_json("selected-communities.json", list(coms.values()))
    save_json("kept-lease-cards.json", kept)
    save_json("lease-details.json", list(details.values()))
    print("== 补充完成 ==")

if __name__ == "__main__":
    main()
