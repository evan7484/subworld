/**
 * 통계나 오류 기록으로 보낼 주소. 검색어와 진열장 이름처럼 사람이 적은 값이 ? 뒤에 있으므로 떼어낸다.
 * 어느 광고나 링크로 왔는지 아는 utm_* 만 남긴다.
 */
export function cleanUrl(url: string): string {
  const at = url.search(/[?#]/);
  if (at < 0) return url;
  const query = url.slice(at).split("#")[0];
  const kept = new URLSearchParams([...new URLSearchParams(query)].filter(([name]) => /^utm_[a-z]+$/.test(name)));
  return url.slice(0, at) + (kept.size > 0 ? `?${kept}` : "");
}
