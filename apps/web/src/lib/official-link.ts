/** 굿스마일 공식 상품 링크 하나. */
export interface OfficialLink {
  site: "COM" | "INFO";
  productId: string;
  /** 링크 끝에 붙은 일본어 상품명 */
  name: string | null;
}

const LINK = /(?:https?:\/\/)?(?:www\.)?goodsmile\.(com|info)\/[^\s?#]*?product\/(\d{1,12})(?:\/([^\s?#]*))?[^\s]*/gi;

function decode(text: string): string | null {
  try {
    return decodeURIComponent(text.replace(/\+/g, " ")).replace(/\.html$/, "").trim() || null;
  } catch {
    return null;
  }
}

/** 글에서 굿스마일 상품 링크를 골라내고, 나머지 글을 함께 돌려준다. */
export function splitOfficialLinks(text: string): { links: OfficialLink[]; rest: string } {
  const links: OfficialLink[] = [];
  const rest = text.replace(LINK, (_, site: string, productId: string, name?: string) => {
    if (!links.some((l) => l.productId === productId)) {
      links.push({ site: site.toLowerCase() === "com" ? "COM" : "INFO", productId, name: name ? decode(name) : null });
    }
    return " ";
  });
  return { links, rest };
}
