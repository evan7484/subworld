import { cacheLife } from "next/cache";
import { unstable_rethrow } from "next/navigation";

/**
 * YES24 Open API (https://developers.yes24.com/docs).
 *
 * 약관상 응답을 모아 따로 DB를 만들면 안 되고 일시적 캐싱만 된다. 그래서 크롤러처럼 적재하지 않고
 * 화면을 그릴 때 조회해 메모리에 몇 시간만 둔다. 보여주는 화면에는 YES24 출처와 상품 상세 링크가 있어야 한다.
 */
const BASE_URL = "https://apis.yes24.com/v1";

export type Yes24Category = "BOOK" | "FOREIGN" | "MUSIC" | "DVD";

export interface Yes24Item {
  id: number;
  title: string;
  /** "만화", "CD", "LP" 같은 YES24의 상품 구분 */
  kind: string;
  /** "국내도서-만화/라이트노벨" 같은 분류 경로 */
  path: string;
  price: number | null;
  /** "20270630" → "2027-06-30". 없으면 null */
  date: string | null;
  /** "판매중", "예약판매", "품절" 등 */
  status: string;
  cover: string | null;
  link: string;
}

interface RawItem {
  itemId: number;
  title: string;
  goodsType: string | null;
  goodsSortNm: string | null;
  adultYn: string | null;
  salePrice: number | null;
  publishDate: string | null;
  itemStatus: string | null;
  cover: string | null;
  link: string;
  addOnLink: string | null;
}

interface Envelope {
  success: boolean;
  errorCode: string | null;
  message: string;
  data: { items?: RawItem[] } | null;
}

function toItem(raw: RawItem): Yes24Item {
  const d = raw.publishDate && /^\d{8}$/.test(raw.publishDate) ? raw.publishDate : null;
  return {
    id: raw.itemId,
    title: raw.title,
    kind: raw.goodsType ?? "",
    path: raw.goodsSortNm ?? "",
    price: raw.salePrice === null ? null : Math.round(raw.salePrice),
    date: d ? `${d.slice(0, 4)}-${d.slice(4, 6)}-${d.slice(6, 8)}` : null,
    status: raw.itemStatus ?? "",
    cover: raw.cover,
    // 애드온(제휴 링크)을 신청한 키라면 addOnLink가 채워져 온다.
    link: raw.addOnLink || raw.link,
  };
}

/** 실패는 던진다: 실패한 결과가 캐시에 남지 않게 하려는 것. */
async function request(path: string, params: Record<string, string | number>): Promise<Yes24Item[]> {
  "use cache";
  cacheLife("hours");

  const key = process.env.YES24_API_KEY;
  if (!key) throw new Error("YES24_API_KEY 없음");
  const url = new URL(BASE_URL + path);
  for (const [name, value] of Object.entries(params)) url.searchParams.set(name, String(value));
  const res = await fetch(url, { headers: { "X-Api-Key": key }, signal: AbortSignal.timeout(8000) });
  const body = (await res.json()) as Envelope;
  // SEARCH_001: 검색 결과 없음. 정상적인 빈 결과로 본다.
  if (body.errorCode === "SEARCH_001") return [];
  if (!res.ok || !body.success) throw new Error(`YES24 ${res.status} ${body.errorCode ?? ""}`);
  return (body.data?.items ?? []).filter((item) => item.adultYn !== "Y").map(toItem);
}

/** YES24가 꺼져 있거나 키가 없어도 화면은 떠야 하므로 실패는 빈 목록으로 바꾼다. */
async function safe(path: string, params: Record<string, string | number>): Promise<Yes24Item[]> {
  if (!process.env.YES24_API_KEY) return [];
  try {
    return await request(path, params);
  } catch (error) {
    // 미리 그리기가 중단될 때 Next.js가 던지는 내부 오류는 삼키면 안 된다.
    unstable_rethrow(error);
    console.warn(`[yes24] ${path}`, error);
    return [];
  }
}

export function isYes24Enabled(): boolean {
  return Boolean(process.env.YES24_API_KEY);
}

export function yes24SearchUrl(query: string): string {
  return `https://www.yes24.com/Product/Search?query=${encodeURIComponent(query)}`;
}

export function searchYes24(query: string, category: Yes24Category, sort: "DEFAULT" | "RECENT" = "DEFAULT", pageSize = 40) {
  return safe("/goods/itemList", { query, category, sort, pageSize });
}

/** 글자·숫자만 남긴 비교용 키. "봇치·더·록!"과 "봇치 더 록!"이 같아진다. */
function key(text: string): string {
  return text.toLowerCase().replace(/[^\p{L}\p{N}]/gu, "");
}

export interface Yes24WorkShelf {
  books: Yes24Item[];
  music: Yes24Item[];
  video: Yes24Item[];
}

/** 작품명으로 찾은 원작 도서·음반·영상. 검색어와 무관한 결과가 섞여서 제목에 작품명이 든 것만 남긴다. */
export async function fetchYes24ForWork(workTitle: string): Promise<Yes24WorkShelf> {
  const workKey = key(workTitle);
  if (workKey.length < 2) return { books: [], music: [], video: [] };
  const relevant = (items: Yes24Item[]) =>
    items.filter((item) => key(item.title).includes(workKey) && item.kind !== "중고" && item.status !== "절판");
  const [books, music, video] = await Promise.all([
    searchYes24(workTitle, "BOOK"),
    searchYes24(workTitle, "MUSIC"),
    searchYes24(workTitle, "DVD"),
  ]);
  return { books: relevant(books), music: relevant(music), video: relevant(video) };
}

const FIGURE_QUERIES = ["넨도로이드", "피규어", "팝업 퍼레이드"];

/** 만화/라이트노벨 */
const COMICS_CATEGORY_ID = "001001008";

export interface Yes24Releases {
  /** 예약 판매 중인 피규어. 발매일은 월말로 적혀 있어 월 단위로만 믿을 수 있다 */
  figures: Yes24Item[];
  /** 만화·라이트노벨 신간과 예약 도서 */
  books: Yes24Item[];
}

export async function fetchYes24Releases(): Promise<Yes24Releases> {
  const [figureLists, bookLists] = await Promise.all([
    Promise.all(FIGURE_QUERIES.map((q) => searchYes24(q, "FOREIGN", "RECENT", 100))),
    Promise.all([1, 2].map((page) => safe("/category/newproduct", { categoryId: COMICS_CATEGORY_ID, page, pageSize: 100 }))),
  ]);
  const unique = (items: Yes24Item[]) => [...new Map(items.map((item) => [item.id, item])).values()];
  const byDate = (a: Yes24Item, b: Yes24Item) => (a.date ?? "").localeCompare(b.date ?? "");
  return {
    figures: unique(figureLists.flat())
      .filter((item) => item.status === "예약판매" && item.date && item.path.includes("피규어"))
      .sort(byDate),
    books: unique(bookLists.flat())
      .filter((item) => item.date)
      .sort(byDate),
  };
}
