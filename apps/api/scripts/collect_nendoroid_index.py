#!/usr/bin/env python3
"""굿스마일컴퍼니 공식 사이트의 목록에서 넨도로이드 번호와 상품 ID를 모아 nendoroid-index.csv를 만든다.

- 구 사이트(goodsmile.info): 번호대별 목록(/ja/nendoroid000-100 …)과 넨도로이드 분류 목록.
- 새 사이트(goodsmile.com): 전체 상품 목록에서 넨도로이드만 고른다. 구 사이트에 없는 번호만 쓴다.

요청 간격(사이트마다 1.5초) 때문에 15분쯤 걸린다.

사용법: python3 apps/api/scripts/collect_nendoroid_index.py [출력 파일]
"""
import csv
import html
import json
import os
import re
import sys
import time
import unicodedata
import urllib.error
import urllib.parse
import urllib.request
import urllib.robotparser
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

UA = "SubworldBot/0.1"
DELAY = 1.5
INFO = "https://www.goodsmile.info"
COM = "https://www.goodsmile.com"
INFO_CATEGORY = "/ja/products/category/nendoroid_series"
PAGE_SIZE = 60
DEFAULT_OUT = Path(__file__).resolve().parent.parent / "src/main/resources/nendoroid-index.csv"
NUMBER = re.compile(r"\d{1,4}[a-z]?(?:-[a-z0-9]+)*")

VARIANT = re.compile("べーしっく|スポンサー特典|海外版|Special Box|セット$|セット ￥")
# 구 사이트 목록에는 있지만 상품 페이지가 사라진 것. 새 사이트에 같은 번호가 있으면 그쪽을 쓴다.
GONE = {2540, 5524, 5905, 10561, 10739, 14352, 15254}

last_request = {}
robots = {}


def request(url):
    host = urllib.parse.urlsplit(url).netloc
    time.sleep(max(0, last_request.get(host, 0) + DELAY - time.monotonic()))
    try:
        req = urllib.request.Request(url, headers={"User-Agent": UA})
        with urllib.request.urlopen(req, timeout=40) as res:
            return res.read().decode("utf-8", "replace")
    finally:
        last_request[host] = time.monotonic()


def get(url):
    parts = urllib.parse.urlsplit(url)
    if parts.netloc not in robots:
        rules = urllib.robotparser.RobotFileParser()
        try:
            rules.parse(request(f"{parts.scheme}://{parts.netloc}/robots.txt").splitlines())
        except urllib.error.HTTPError as e:
            if e.code not in (404, 410):
                raise
            rules.allow_all = True
        rules.modified()
        robots[parts.netloc] = rules
    if not robots[parts.netloc].can_fetch(UA, url):
        raise RuntimeError(f"robots.txt가 막은 주소: {url}")
    return request(url)


def text_of(fragment):
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", fragment))).strip()


def numbers_of(label, site):
    """목록에 적힌 번호를 우리 표기로 맞춘다: "３０４ｂ" → "304b", "1282‐DX" → "1282-dx", "2587・2586" → 둘 다."""
    text = re.sub(r"[‐‑–−]", "-", unicodedata.normalize("NFKC", label)).strip().lower()
    numbers = [part.strip() for part in text.split("・")]
    if site == "INFO":  # 구 사이트의 "096-a"는 "096a"로 쓴다.
        numbers = [re.sub(r"^(\d+)-([a-z])$", r"\1\2", n) for n in numbers]
    return numbers if all(NUMBER.fullmatch(n) for n in numbers) else []


def info_items(page):
    # 상품 링크마다 다음 링크 앞까지를 한 칸으로 보고 그 안의 번호를 읽는다.
    for block in re.split(r'(?=<a href="[^"]*/ja/product/\d+)', page)[1:]:
        label = re.search(r'<span class="hitNum[^"]*">(.*?)</span>', block, re.S)
        if label:
            title = re.search(r'<span class="hitTtl">(.*?)<span class="hitNum', block, re.S)
            yield (int(re.search(r"/ja/product/(\d+)", block).group(1)), text_of(label.group(1)),
                   text_of(title.group(1)) if title else "")


def collect_info():
    first = get(f"{INFO}/ja/nendoroid000-100")
    ranges = list(dict.fromkeys(re.findall(r'<option value="(/ja/nendoroid\d+-\d+)"', first)))
    category = get(INFO + INFO_CATEGORY)
    last = max((int(n) for n in re.findall(re.escape(INFO_CATEGORY) + r"/page/(\d+)", category)), default=0)
    if not ranges or not last:
        raise RuntimeError("구 사이트의 목록 주소를 못 읽었다. 페이지 구조가 바뀌었는지 확인할 것.")
    rows = [(*item, "INFO") for page in (first, category) for item in info_items(page)]
    paths = ranges[1:] + [f"{INFO_CATEGORY}/page/{n}" for n in range(2, last + 1)]
    for i, path in enumerate(paths, 1):
        rows += [(*item, "INFO") for item in info_items(get(INFO + path))]
        if i % 20 == 0 or i == len(paths):
            print(f"구 사이트 {i}/{len(paths)}쪽", file=sys.stderr)
    return rows


def collect_com(orders=(1, 2)):
    """응답마다 전체 건수가 조금씩 달라 한 번에 1%쯤 빠지므로, 다 못 채웠으면 정렬을 바꿔 한 번 더 읽는다."""
    rows, seen, total = [], set(), 0
    for order in orders:
        total = max(total, read_com(order, rows, seen))
        print(f"새 사이트 상품 {len(seen)}/{total}개 확인 (정렬 {order})", file=sys.stderr)
        if len(seen) >= total:
            break
    if len(seen) < total * 0.995:
        print("주의: 새 사이트 목록에서 빠진 상품이 있다. 다시 실행해 볼 것.", file=sys.stderr)
    return rows


def read_com(order, rows, seen):
    # 분류(ねんどろいどシリーズ)로 찾으면 판매가 끝난 상품이 대부분 빠지고, 검색어를 넣으면 쪽마다 순서가 흔들려
    # 상품이 빠진다. 그래서 조건 없이 등록일순으로 전부 읽는다.
    conditions = json.dumps({
        "search_keyword": "", "search_over18": False, "search_category": [], "search_maker": [],
        "search_title": [], "search_status": "", "release_date_from": "", "release_date_to": "", "search_bonus": False,
        "search_exclusive": False, "search_sale": False, "search_sales_origin": False, "tag": [],
    }, ensure_ascii=False, separators=(",", ":"))
    offset, total = 0, 1
    while offset < total:
        query = urllib.parse.urlencode({"filter": conditions, "orderBy": order, "limit": PAGE_SIZE, "offset": offset,
                                        "couponId": "null", "searchIndex": -1})
        page = get(f"{COM}/ja/search/list?{query}")
        count = re.search(r'id="search_result_total_count"[^>]*>\s*(\d+)', page)
        if not count:
            raise RuntimeError("새 사이트 목록의 전체 건수를 못 읽었다.")
        total = max(total, int(count.group(1)))
        for block in re.split(r"(?=<a\b[^>]*p-product-list__link)", page)[1:]:
            product = int(re.search(r"/product/(\d+)", block).group(1))
            seen.add(product)
            label = re.search(r"<figcaption[^>]*b-product-item__image__caption[^>]*>(.*?)</figcaption>", block, re.S)
            title = text_of(block.split("</figcaption>", 1)[1]) if label else ""
            # figma에도 번호가 있어서 이름으로 가린다.
            if label and text_of(label.group(1)) and "ねんどろいど" in title:
                rows.append((product, text_of(label.group(1)), title, "COM"))
        offset += PAGE_SIZE
        if offset % 1200 == 0 or offset >= total:
            print(f"새 사이트 {min(offset, total)}/{total}", file=sys.stderr)
    return total


def build_index(rows):
    """같은 번호가 여러 번 나오면 구 사이트(발매 월이 있다), 단독 상품, 일반판, 먼저 등록된 상품 순으로 고른다."""
    def rank(row):
        product, label, title, site = row
        return site != "INFO", "・" in label, bool(VARIANT.search(title)), product

    index, unreadable, known = {}, [], set()
    for product, label, title, site in sorted(rows, key=rank):
        if site == "INFO" and product in GONE:
            continue
        numbers = numbers_of(label, site)
        if not numbers:
            unreadable.append((site, product, label, title))
        for number in numbers:
            # 두 사이트가 같은 번호를 "096a"와 "096-a"로 다르게 적는다.
            key = re.sub(r"-([a-z])$", r"\1", number)
            if key not in known:
                known.add(key)
                index[number] = (product, site)
    return index, unreadable


def write_index(index, out):
    order = sorted(index, key=lambda n: (int(re.match(r"\d+", n).group()), n))
    with out.open("w", encoding="utf-8", newline="") as f:
        writer = csv.writer(f, lineterminator="\n")
        writer.writerow(["number", "productId", "site"])
        writer.writerows((n, *index[n]) for n in order)


def main():
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_OUT
    with ThreadPoolExecutor(2) as pool:  # 사이트마다 하나씩. 한 사이트 안에서는 1.5초 간격을 지킨다.
        jobs = [pool.submit(collect_info), pool.submit(collect_com)]
        rows = [row for job in jobs for row in job.result()]
    if os.environ.get("ROWS"):
        Path(os.environ["ROWS"]).write_text(json.dumps(rows, ensure_ascii=False), encoding="utf-8")
    index, unreadable = build_index(rows)
    write_index(index, out)
    print(f"{len(index)}개 저장: {out}", file=sys.stderr)
    for item in unreadable:
        print("번호로 못 읽음:", *item, file=sys.stderr)


if __name__ == "__main__":
    main()
