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

const URL_TEXT = /https?:\/\/\S+/gi;

/**
 * 링크를 뺀 글을 상품명과 번호로 가른다. 한글이나 가나가 두 글자 이상 있는 줄은 상품명이다 ("407번"은 번호).
 * 쇼핑 앱의 공유는 상품명과 링크를 함께 복사하므로 다른 쇼핑몰의 링크는 버리면 된다.
 */
export function splitTitles(text: string): { titles: string[]; numbers: string; otherLinks: number } {
  const titles: string[] = [];
  const numbers: string[] = [];
  const lines = text.replace(URL_TEXT, "\n").split(/\n+/);
  for (const line of lines.map((l) => l.trim()).filter(Boolean)) {
    if (/[가-힣ぁ-んァ-ヶ一-龠]{2}/.test(line)) titles.push(line.slice(0, 300));
    else numbers.push(line);
  }
  return { titles, numbers: numbers.join(" "), otherLinks: text.match(URL_TEXT)?.length ?? 0 };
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
