"use server";

import { fetchFigureBatch, fetchItemMonths, fetchNendoroidBatch, fetchNendoroidsByProduct, matchNendoroids } from "@/lib/api";
import { splitOfficialLinks } from "@/lib/official-link";
import { figureRecordItem, nendoroidRecordItem, parseRecordKey, type RecordItem } from "@/lib/record-items";
import type { NendoroidGender } from "@/lib/types";

export const lookupNendoroids = async (numbers: string[]): Promise<RecordItem[]> => {
  if (!Array.isArray(numbers)) return [];
  const valid = numbers.filter((n) => typeof n === "string" && parseRecordKey(`n:${n}`) !== null).slice(0, 300);
  return (await fetchNendoroidBatch(valid)).map(nendoroidRecordItem);
};

export const lookupFigures = async (ids: string[]): Promise<RecordItem[]> => {
  if (!Array.isArray(ids)) return [];
  const valid = ids.filter((id) => typeof id === "string" && parseRecordKey(`f:${id}`) !== null).slice(0, 300);
  return (await fetchFigureBatch(valid)).map((f) =>
    figureRecordItem({ id: f.id, name: f.name, imageUrl: f.imageUrl, series: f.work?.title ?? null }),
  );
};

/** 예약한 것들의 발매 예정 월. */
export const lookupReleaseMonths = async (keys: string[]): Promise<Record<string, string>> => {
  if (!Array.isArray(keys)) return {};
  return fetchItemMonths(keys.filter((key) => parseRecordKey(key) !== null).slice(0, 200));
};

const MAX_LINKS = 30;

/** 굿스마일 공식 링크가 든 글에서 넨도로이드를 찾는다. 도감에 없는 링크는 missing에 센다. */
export const lookupOfficialLinks = async (text: string): Promise<{ items: RecordItem[]; missing: number }> => {
  if (typeof text !== "string" || text.length > 20_000) return { items: [], missing: 0 };
  const links = splitOfficialLinks(text).links.slice(0, MAX_LINKS);
  const found = await Promise.all(links.map(fetchNendoroidsByProduct));
  return { items: found.flat().map(nendoroidRecordItem), missing: found.filter((f) => f.length === 0).length };
};

/** 번호 → 성별. 통계에 쓴다. */
export const lookupGenders = async (numbers: string[]): Promise<Record<string, NendoroidGender>> => {
  if (!Array.isArray(numbers)) return {};
  const valid = numbers.filter((n) => typeof n === "string" && parseRecordKey(`n:${n}`) !== null).slice(0, 5000);
  const pages: string[][] = [];
  for (let i = 0; i < valid.length; i += 300) pages.push(valid.slice(i, i + 300));
  const found = (await Promise.all(pages.map(fetchNendoroidBatch))).flat();
  return Object.fromEntries(found.flatMap((n) => (n.gender ? [[n.number, n.gender]] : [])));
};

/** 상품명마다 후보를 찾는다. 이름이 비슷한 것이 많아 고르는 것은 사람이 한다. */
export const matchTitles = async (titles: string[]): Promise<{ title: string; items: RecordItem[] }[]> => {
  if (!Array.isArray(titles)) return [];
  const valid = titles.filter((t) => typeof t === "string" && t.length > 0 && t.length <= 300).slice(0, 10);
  return Promise.all(valid.map(async (title) => ({ title, items: (await matchNendoroids(title)).map(nendoroidRecordItem) })));
};
