import { parseRecordKey } from "./record-items";
import { hrefWith } from "./format";

/**
 * 공유하는 진열장 주소. 무엇을 가졌는지만 주소에 담고 서버에는 저장하지 않는다.
 * 가격·메모처럼 남에게 보일 필요가 없는 것은 넣지 않는다.
 */
export const MAX_SHELF_ITEMS = 300;
export const MAX_SHELF_NAME = 20;

export interface Shelf {
  name: string;
  wish: boolean;
  numbers: string[];
  figureIds: string[];
}

export function shelfHref(keys: string[], name: string, wish: boolean): string {
  const parsed = keys.slice(0, MAX_SHELF_ITEMS).flatMap((key) => parseRecordKey(key) ?? []);
  const ids = (kind: string) => parsed.filter((k) => k.kind === kind).map((k) => k.id).join(".") || undefined;
  return hrefWith("/shelf", {}, {
    by: name.trim().slice(0, MAX_SHELF_NAME) || undefined,
    wish: wish ? "1" : undefined,
    n: ids("nendoroid"),
    f: ids("figure"),
  });
}

export function parseShelf(query: Record<string, string | string[] | undefined>): Shelf {
  const one = (name: string) => (Array.isArray(query[name]) ? query[name][0] : query[name]) ?? "";
  const ids = (name: string, prefix: string) =>
    [...new Set(one(name).split("."))].filter((id) => parseRecordKey(prefix + id) !== null).slice(0, MAX_SHELF_ITEMS);
  return {
    name: one("by").trim().slice(0, MAX_SHELF_NAME),
    wish: one("wish") === "1",
    numbers: ids("n", "n:"),
    figureIds: ids("f", "f:"),
  };
}
