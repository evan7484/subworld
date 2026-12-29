/**
 * 검색창 자동완성. 이름 목록을 한 번 받아 브라우저에서 찾는다.
 * 한글을 자모로 풀어 견주므로 치는 도중("블ㅇ")에도 맞고, 자음만 치면 초성으로 찾는다.
 */

/**
 * 서버가 주는 한 줄: [이름, 작품 ID, 캐릭터가 나온 작품명 또는 0, 작품의 상품 수, 줄임말...].
 * 작품 뒤에 그 작품의 캐릭터가 많이 나온 순으로 이어진다.
 */
export type NameRow = [string, number, string | 0, number, ...string[]];

export interface Suggestion {
  label: string;
  /** 캐릭터면 나온 작품명. 작품이면 null */
  work: string | null;
  href: string;
}

interface Entry extends Suggestion {
  /** 클수록 먼저 추천한다 */
  weight: number;
  /** 자모로 푼 이름 */
  key: string;
  /** 이름의 둘째 낱말부터, 셋째 낱말부터... ("하츠네 미쿠"의 "미쿠") */
  tails: string[];
  nicknames: string[];
  initials: string;
}

const CHO = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";
const JUNG = ["ㅏ", "ㅐ", "ㅑ", "ㅒ", "ㅓ", "ㅔ", "ㅕ", "ㅖ", "ㅗ", "ㅗㅏ", "ㅗㅐ", "ㅗㅣ", "ㅛ", "ㅜ", "ㅜㅓ", "ㅜㅔ", "ㅜㅣ", "ㅠ", "ㅡ", "ㅡㅣ", "ㅣ"];
const JONG = ["", "ㄱ", "ㄲ", "ㄱㅅ", "ㄴ", "ㄴㅈ", "ㄴㅎ", "ㄷ", "ㄹ", "ㄹㄱ", "ㄹㅁ", "ㄹㅂ", "ㄹㅅ", "ㄹㅌ", "ㄹㅍ", "ㄹㅎ", "ㅁ", "ㅂ", "ㅂㅅ", "ㅅ", "ㅆ", "ㅇ", "ㅈ", "ㅊ", "ㅋ", "ㅌ", "ㅍ", "ㅎ"];
/** 홀로 친 겹받침과 겹모음. */
const LONE: Record<string, string> = {
  ㄳ: "ㄱㅅ", ㄵ: "ㄴㅈ", ㄶ: "ㄴㅎ", ㄺ: "ㄹㄱ", ㄻ: "ㄹㅁ", ㄼ: "ㄹㅂ", ㄽ: "ㄹㅅ", ㄾ: "ㄹㅌ", ㄿ: "ㄹㅍ", ㅀ: "ㄹㅎ", ㅄ: "ㅂㅅ",
  ㅘ: "ㅗㅏ", ㅙ: "ㅗㅐ", ㅚ: "ㅗㅣ", ㅝ: "ㅜㅓ", ㅞ: "ㅜㅔ", ㅟ: "ㅜㅣ", ㅢ: "ㅡㅣ",
};

/** 글자와 숫자만 소문자로. 홀로 친 자모는 NFKC가 다른 글자로 바꾸므로 그대로 둔다. */
function letters(text: string): string {
  return text
    .normalize("NFC")
    .replace(/[^ㄱ-ㅣ]+/g, (part) => part.normalize("NFKC"))
    .toLowerCase()
    .replace(/[^\p{L}\p{N}]/gu, "");
}

/** "블아" → "ㅂㅡㄹㅇㅏ" */
export function jamo(text: string): string {
  let out = "";
  for (const ch of letters(text)) {
    const code = ch.charCodeAt(0) - 0xac00;
    if (code >= 0 && code < 11172) {
      out += CHO[Math.floor(code / 588)] + JUNG[Math.floor((code % 588) / 28)] + JONG[code % 28];
    } else {
      out += LONE[ch] ?? ch;
    }
  }
  return out;
}

function initials(text: string): string {
  let out = "";
  for (const ch of letters(text)) {
    const code = ch.charCodeAt(0) - 0xac00;
    out += code >= 0 && code < 11172 ? CHO[Math.floor(code / 588)] : ch;
  }
  return out;
}

export function buildIndex(rows: NameRow[]): Entry[] {
  let nth = 0;
  return rows.map(([label, workId, work, products, ...nicknames]) => {
    nth = work ? nth + 1 : 0;
    const words = label.split(/\s+/);
    return {
      label,
      work: work || null,
      href: work ? `/search?q=${encodeURIComponent(label)}` : `/works/${workId}`,
      // 인기 작품의 주인공은 작은 작품보다 앞에, 단역은 뒤에 온다.
      weight: products / (nth + 1),
      key: jamo(label),
      tails: words.slice(1).map((_, i) => jamo(words.slice(i + 1).join(""))),
      nicknames: nicknames.map(jamo),
      initials: initials(label),
    };
  });
}

/** 얼마나 가까운지. 작을수록 가깝고, 맞지 않으면 -1. */
function score(entry: Entry, key: string, typed: string, onlyInitials: boolean): number {
  if (onlyInitials) {
    const at = entry.initials.indexOf(typed);
    return at === 0 ? 1 : at > 0 ? 3 : -1;
  }
  if (entry.key === key) return 0;
  if ([entry.key, ...entry.tails, ...entry.nicknames].some((k) => k.startsWith(key))) return 1;
  return key.length >= 4 && entry.key.includes(key) ? 3 : -1;
}

export function suggest(index: Entry[], query: string, max = 8): Suggestion[] {
  const typed = letters(query);
  if (!typed) return [];
  const onlyInitials = /^[ㄱ-ㅎ]+$/.test(typed);
  // 자음 하나로는 거의 모든 이름이 걸린다.
  if (onlyInitials && typed.length < 2) return [];
  const key = jamo(typed);
  const seen = new Set<string>();
  return index
    .map((entry) => ({ entry, score: score(entry, key, typed, onlyInitials) }))
    .filter((found) => found.score >= 0)
    .sort((a, b) => a.score - b.score || b.entry.weight - a.entry.weight)
    // 여러 작품에 나오는 같은 캐릭터는 한 번만.
    .filter(({ entry }) => !seen.has(entry.href) && seen.add(entry.href))
    .slice(0, max)
    .map(({ entry: { label, work, href } }) => ({ label, work, href }));
}
