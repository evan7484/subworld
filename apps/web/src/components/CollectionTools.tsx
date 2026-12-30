"use client";

import Link from "next/link";
import { useState } from "react";
import styled from "styled-components";
import { lookupNendoroids, lookupOfficialLinks, matchTitles } from "@/app/collection/actions";
import { splitOfficialLinks, splitTitles } from "@/lib/official-link";
import type { RecordItem } from "@/lib/record-items";
import { detailsOf, getAllRecords, NO_DETAILS, saveLocalRecord, type LocalRecord } from "@/lib/records-store";
import { MAX_SHELF_ITEMS, MAX_SHELF_NAME, shelfHref } from "@/lib/shelf";
import { RECORD_LABEL, RECORD_STATUSES, type RecordStatus } from "@/lib/types";
import { ExportRecords, ImportRecords } from "./MoveRecords";
import { Spinner } from "./ui";

const Tools = styled.div`
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 320px), 1fr));
  align-items: start;
  gap: 12px;
  margin-top: 24px;

  details {
    border: 1px solid var(--line);
    border-radius: 12px;
    background: var(--shelf);
  }

  summary {
    padding: 12px 16px;
    font-weight: 700;
    cursor: pointer;
  }

  form {
    display: grid;
    gap: 12px;
    padding: 4px 16px 16px;
  }

  label {
    display: grid;
    gap: 4px;
    color: var(--ink-soft);
    font-size: 0.8125rem;
  }

  textarea,
  input[type="text"] {
    width: 100%;
    padding: 9px 12px;
    border: 2px solid var(--line);
    border-radius: 8px;
    background: #fff;
    color: var(--ink);
    font: inherit;
    font-size: 1rem;
  }

  textarea {
    min-height: 84px;
    resize: vertical;
  }

  fieldset {
    display: flex;
    flex-wrap: wrap;
    gap: 4px 20px;
    margin: 0;
    padding: 0;
    border: 0;
  }

  fieldset label {
    display: flex;
    align-items: center;
    gap: 8px;
    min-height: 40px;
    color: var(--ink);
    font-size: 0.9375rem;
  }

  input[type="radio"] {
    width: 18px;
    height: 18px;
    accent-color: var(--ink);
  }

  form button {
    height: 44px;
    border: 0;
    border-radius: 8px;
    background: var(--ink);
    color: #fff;
    font-weight: 700;
    cursor: pointer;
  }

  form button:disabled {
    opacity: 0.6;
    cursor: default;
  }

  form p,
  form ol {
    font-size: 0.875rem;
  }

  form ol {
    padding-left: 1.4em;
    list-style: decimal;
  }

  form button[data-plain] {
    border: 2px solid var(--ink);
    background: none;
    color: var(--ink);
  }

  input[type="file"] {
    max-width: 100%;
    font: inherit;
    font-size: 0.875rem;
  }

  form p:empty {
    display: none;
  }

  p a {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
`;

const Guess = styled.div`
  display: grid;
  gap: 6px;

  > small {
    overflow: hidden;
    color: var(--ink-soft);
    font-size: 0.8125rem;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  && button {
    display: grid;
    grid-template-columns: 52px minmax(0, 1fr);
    align-items: center;
    gap: 0 12px;
    height: auto;
    min-height: 64px;
    padding: 5px 12px 5px 5px;
    border: 2px solid var(--line);
    background: none;
    color: var(--ink);
    font-weight: 500;
    text-align: left;
  }

  && button:hover {
    border-color: var(--ink);
  }

  img {
    grid-row: span 2;
    width: 52px;
    height: 52px;
    border-radius: 6px;
    object-fit: cover;
  }

  button > * {
    grid-column: 2;
  }

  button > img {
    grid-column: 1;
  }

  button small {
    color: var(--ink-soft);
    font-size: 0.8125rem;
    font-weight: 400;
  }
`;

const Added = styled.ul`
  display: grid;
  gap: 8px;

  a {
    display: grid;
    grid-template-columns: 52px minmax(0, 1fr);
    align-items: center;
    gap: 12px;
  }

  img {
    width: 52px;
    height: 52px;
    border-radius: 8px;
    object-fit: cover;
  }

  span {
    grid-column: 2;
    color: var(--ink-soft);
    font-size: 0.8125rem;
    text-decoration: underline;
    text-underline-offset: 3px;
  }

  strong {
    display: block;
    color: var(--ink);
    font-size: 0.9375rem;
    font-weight: 500;
  }
`;

/** "407, 1560 / No.2069 1118-DX" → 번호 목록 */
function numbersIn(text: string): string[] {
  return [...new Set(text.toLowerCase().replace(/no\.?\s*/g, " ").match(/\d+[a-z]?(?:-[a-z0-9]+)*/g) ?? [])];
}

function BulkAdd() {
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState("");
  const [added, setAdded] = useState<RecordItem[]>([]);
  const [guesses, setGuesses] = useState<{ title: string; items: RecordItem[] }[]>([]);
  /** 직접 고르기 전에는 링크를 넣었을 때 예약, 아니면 보유로 본다. */
  const [picked, setPicked] = useState<RecordStatus | null>(null);
  const [hasLink, setHasLink] = useState(false);
  const chosen = picked ?? (hasLink ? "PREORDER" : "OWNED");

  async function add(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const element = event.currentTarget;
    const form = new FormData(element);
    const status = chosen;
    const text = String(form.get("numbers"));
    const { links, rest } = splitOfficialLinks(text);
    const { titles, numbers: numberText, otherLinks } = splitTitles(rest);
    const numbers = numbersIn(numberText).slice(0, 300);
    setAdded([]);
    setGuesses([]);
    if (numbers.length === 0 && links.length === 0 && titles.length === 0) {
      return setMessage(
        otherLinks > 0
          ? "이 링크만으로는 어떤 상품인지 알 수 없습니다. 상품명을 함께 붙여 넣어 주세요."
          : "번호, 상품명, 굿스마일 링크 중 하나를 적어 주세요.",
      );
    }
    setPending(true);
    setMessage("");
    try {
      const [byNumber, byLink, byTitle] = await Promise.all([
        numbers.length > 0 ? lookupNendoroids(numbers) : [],
        links.length > 0 ? lookupOfficialLinks(text) : { items: [], missing: 0 },
        titles.length > 0 ? matchTitles(titles) : [],
      ]);
      const items = [...new Map([...byNumber, ...byLink.items].map((item) => [item.key, item])).values()];
      const existing = getAllRecords();
      let already = 0;
      for (const item of items) {
        const before = existing[item.key];
        if (before && !before.deleted) {
          already++;
          // 적어 둔 구매가와 메모는 그대로 두고 상태만 바꾼다.
          if (before.status !== status) saveLocalRecord(item, { ...detailsOf(before), status });
          continue;
        }
        saveLocalRecord(item, { ...NO_DETAILS, status });
      }
      const found = new Set(byNumber.map((item) => item.key.slice(2)));
      const missing = numbers.filter((n) => !found.has(n));
      setMessage(
        [
          items.length > 0 && `${items.length}종을 ${RECORD_LABEL[status]}${status === "OWNED" ? "로" : "으로"} 저장했습니다.`,
          already > 0 && `이미 있던 기록 ${already}종 포함.`,
          missing.length > 0 && `못 찾은 번호: ${missing.join(", ")}`,
          byLink.missing > 0 && `도감에 없는 링크 ${byLink.missing}개 (넨도로이드만 됩니다).`,
        ]
          .filter(Boolean)
          .join(" "),
      );
      setAdded(items.slice(0, 12));
      setGuesses(byTitle);
      if (missing.length === 0 && byLink.missing === 0 && titles.length === 0) {
        element.reset();
        setPicked(null);
        setHasLink(false);
      }
    } catch (error) {
      console.error("번호 조회 실패", error);
      setMessage("불러오지 못했습니다. 잠시 뒤 다시 시도해 주세요.");
    } finally {
      setPending(false);
    }
  }

  function pick(title: string, item: RecordItem) {
    const before = getAllRecords()[item.key];
    saveLocalRecord(item, { ...(before && !before.deleted ? detailsOf(before) : NO_DETAILS), status: chosen });
    setGuesses((all) => all.filter((g) => g.title !== title));
    setAdded((all) => [item, ...all.filter((a) => a.key !== item.key)]);
    setMessage(`${item.name}: ${RECORD_LABEL[chosen]}${chosen === "OWNED" ? "로" : "으로"} 저장했습니다.`);
  }

  return (
    <details>
      <summary>링크·상품명·번호로 등록</summary>
      <form onSubmit={add}>
        <label>
          굿스마일 상품 링크, 쇼핑몰의 상품명, 상자에 적힌 번호
          <textarea
            name="numbers"
            placeholder={"https://www.goodsmile.com/ja/product/…\n넨도로이드 고토 히토리\n407, 1560, 2069"}
            inputMode="text"
            onChange={(event) => setHasLink(/https?:\/\//.test(event.target.value))}
          />
        </label>
        <fieldset aria-label="상태">
          {RECORD_STATUSES.map((s) => (
            <label key={s}>
              <input type="radio" name="status" value={s} checked={chosen === s} onChange={() => setPicked(s)} />
              {RECORD_LABEL[s]}
            </label>
          ))}
        </fieldset>
        <button type="submit" disabled={pending}>
          {pending ? (
            <>
              <Spinner aria-hidden /> 찾는 중
            </>
          ) : (
            "등록"
          )}
        </button>
        <p role="status">{message}</p>
        {guesses.map(({ title, items }) => (
          <Guess key={title} role="group" aria-label={title}>
            <strong>{items.length > 0 ? "어느 것인가요?" : "비슷한 넨도로이드를 못 찾았습니다"}</strong>
            <small>{title}</small>
            {items.map((item) => (
              <button key={item.key} type="button" onClick={() => pick(title, item)}>
                {item.imageUrl && <img src={item.imageUrl} alt="" />}
                <span lang={item.ja ? "ja" : undefined}>{item.name}</span>
                <small>{[item.tag, item.series].filter(Boolean).join(" · ")}</small>
              </button>
            ))}
          </Guess>
        ))}
        {added.length > 0 && (
          <Added>
            {added.map((item) => (
              <li key={item.key}>
                <Link href={`${item.href}#record`}>
                  {item.imageUrl && <img src={item.imageUrl} alt="" />}
                  <span>
                    <strong lang={item.ja ? "ja" : undefined}>{item.name}</strong>
                    가격·구매처 적기
                  </span>
                </Link>
              </li>
            ))}
          </Added>
        )}
      </form>
    </details>
  );
}

function Share({ records }: { records: LocalRecord[] }) {
  const [message, setMessage] = useState<React.ReactNode>("");

  async function share(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const wish = form.get("what") === "WISH";
    const chosen = records.filter((r) => r.status === (wish ? "WISH" : "OWNED"));
    if (chosen.length === 0) return setMessage(`${wish ? "찜한" : "보유한"} 것이 없습니다.`);
    const href = shelfHref(chosen.map((r) => r.item.key), String(form.get("name")), wish);
    const url = window.location.origin + href;
    const open = (
      <a href={href} target="_blank" rel="noreferrer">
        열어 보기
      </a>
    );
    const cut = chosen.length > MAX_SHELF_ITEMS && ` 최근에 고친 ${MAX_SHELF_ITEMS}종만 담았습니다.`;
    // 휴대폰은 공유 창을, 나머지는 복사를 쓴다.
    if (window.matchMedia("(pointer: coarse)").matches && navigator.share) {
      try {
        await navigator.share({ url });
        return setMessage(<>{cut} {open}</>);
      } catch (error) {
        if ((error as Error).name === "AbortError") return;
      }
    }
    try {
      await navigator.clipboard.writeText(url);
      setMessage(<>링크를 복사했습니다.{cut} {open}</>);
    } catch {
      setMessage(<>복사하지 못했습니다. {open}</>);
    }
  }

  return (
    <details>
      <summary>진열장 공유</summary>
      <form onSubmit={share}>
        <fieldset aria-label="공유할 것">
          <label>
            <input type="radio" name="what" value="OWNED" defaultChecked /> 보유
          </label>
          <label>
            <input type="radio" name="what" value="WISH" /> 찜 목록
          </label>
        </fieldset>
        <label>
          이름 (안 적어도 됩니다)
          <input type="text" name="name" maxLength={MAX_SHELF_NAME} autoComplete="off" />
        </label>
        <button type="submit">링크 만들기</button>
        <p>구매가와 메모는 보이지 않습니다. 나중에 바뀐 기록은 새 링크로 공유하세요.</p>
        <p role="status">{message}</p>
      </form>
    </details>
  );
}

/** "내 컬렉션"의 도구: 번호로 한꺼번에 등록, 다른 곳에서 옮겨 오기, 진열장 공유, 내려받기. */
export default function CollectionTools({ records }: { records: LocalRecord[] }) {
  return (
    <Tools>
      <BulkAdd />
      <ImportRecords />
      <Share records={records} />
      <ExportRecords records={records} />
    </Tools>
  );
}
