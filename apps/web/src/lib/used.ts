/** 중고 장터 검색 링크. 상품을 수집하지 않고 각 장터의 검색 결과로 보낸다. */
export const USED_MARKETS = [
  { id: "bunjang", name: "번개장터", href: (q: string) => `https://m.bunjang.co.kr/search/products?q=${encodeURIComponent(q)}` },
  { id: "daangn", name: "당근", href: (q: string) => `https://www.daangn.com/kr/search/buy-sell/?q=${encodeURIComponent(q)}` },
  { id: "joongna", name: "중고나라", href: (q: string) => `https://web.joongna.com/search/${encodeURIComponent(q)}` },
] as const;

/**
 * 상품명을 장터 검색어로 줄인다. 쇼핑몰이 붙인 "[예약][제조사]" 같은 꼬리표와 괄호 안 부연을 떼고
 * 앞쪽 몇 낱말만 남긴다: 장터 글 제목은 짧아서 긴 검색어는 결과가 없다.
 */
export function usedQuery(title: string): string {
  const cleaned = title
    .replace(/\[[^\]]*\]/g, " ")
    .replace(/\([^)]*\)/g, " ")
    .replace(/\s+/g, " ")
    .trim();
  const words = (cleaned || title).split(" ");
  let query = "";
  for (const word of words) {
    if (query && (query + " " + word).length > 24) break;
    query = query ? `${query} ${word}` : word;
  }
  return query;
}
