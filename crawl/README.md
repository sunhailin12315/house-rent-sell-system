# crawl/ — 房天下真实数据爬虫

从 **房天下（fang.com）沈阳站** 公开页面抓取二手房租售真实数据，转换为可导入的 SQL 种子数据。

## 文件

| 文件 | 说明 |
| --- | --- |
| `scrape.py` | 主爬虫：区县小区排行榜 → 小区详情页 → 租房列表/详情页，解析后存 `raw/*.json` |
| `supplement.py` | 增量补充：按租盘热度补抓小区，提高租盘保留量（不重抓已有数据） |
| `build_sql.py` | 将 `raw/*.json` 转换为 `../sql/real-data.sql`（确定性输出，可重复运行） |
| `validate_sql.py` | `real-data.sql` 静态校验：列名对照 schema、值个数、id 唯一、外键引用 |
| `raw/` | 抓取原始数据（JSON），含数据质量报告 `_quality-report.json` |

## 数据源与字段

| 数据 | 来源页面 | 抓取字段 |
| --- | --- | --- |
| 小区 | `fangjia.fang.com/sy/process/{id}.htm` | 名称/行政区/商圈/地址/挂牌均价/环比同比/建筑类别/物业公司/开发商/产权 |
| 售房源 | 小区页「在售房源」板块 | 真实挂牌标题/总价/户型/面积/图片（朝向、装修从标题解析） |
| 租盘 | `zu.fang.com/sy/` 列表 + `/sy/chuzu/` 详情 | 租金/押付方式/户型/面积/朝向/楼层/装修/设施/图片 + 小区建筑年代/总楼栋/总户数/物业费/绿化率/容积率 |
| 小区候选 | `m.fang.com/fangjia/sy_list_{区县id}/` | 小区排行榜（id/名称/区县） |

## 用法

```bash
python crawl/scrape.py          # 完整抓取（约 240 个请求，3~5 分钟）
python crawl/supplement.py      # 可选：增量补充租盘覆盖
python crawl/build_sql.py       # 生成 sql/real-data.sql
python crawl/validate_sql.py    # 校验生成的 SQL
```

导入数据库（在 `schema.sql`、`data.sql` 之后执行）：

```bash
mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/real-data.sql"
```

## 说明

- **礼貌抓取**：全局请求间隔 ≥0.35s、4 并发、自动重试；仅抓取公开展示页，不含任何用户隐私数据。
- **编码**：房天下页面 UTF-8/GBK 混用，爬虫自动检测。
- **图片**：房源图片为房天下 CDN 外链（soufunimg.com，实测无防盗链），长期可能失效；失效时可把 `image_url` 换为 picsum 占位。
- **模拟字段**（SQL 内均有注释）：楼栋行、门牌号、房东姓名、联系电话（1384 段虚拟号）、发布时间、审核状态分布。其余均为真实抓取数据。
- **确定性**：伪随机以实体 ID 为种子，重复运行 `build_sql.py` 生成完全相同的 SQL。
