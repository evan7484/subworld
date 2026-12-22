/** 현재 쪽 앞뒤 2쪽과 처음·끝 쪽 번호. */
export function pageWindow(page: number, totalPages: number): number[] {
  const pages = new Set<number>([1, totalPages]);
  for (let p = page - 2; p <= page + 2; p++) {
    if (p >= 1 && p <= totalPages) pages.add(p);
  }
  return [...pages].sort((a, b) => a - b);
}

/** Pagination에 넘길 "쪽 번호 → 주소" 표. 서버에서 만들어 넘긴다 (함수는 클라이언트 컴포넌트로 못 넘긴다). */
export function pageHrefs(page: number, totalPages: number, hrefFor: (page: number) => string): Record<number, string> {
  const hrefs: Record<number, string> = {};
  for (const p of [...pageWindow(page, totalPages), page - 1, page + 1]) {
    if (p >= 1 && p <= totalPages) hrefs[p] = hrefFor(p);
  }
  return hrefs;
}
