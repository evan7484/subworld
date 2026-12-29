"use client";

import { useState } from "react";
import styled from "styled-components";
import { lookupNendoroids } from "@/app/collection/actions";
import { getAllRecords, saveLocalRecord, type LocalRecord } from "@/lib/records-store";
import { MAX_SHELF_ITEMS, MAX_SHELF_NAME, shelfHref } from "@/lib/shelf";
import { RECORD_LABEL, RECORD_STATUSES, type RecordStatus } from "@/lib/types";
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

  form p {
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

/** "407, 1560 / No.2069 1118-DX" → 번호 목록 */
function numbersIn(text: string): string[] {
  return [...new Set(text.toLowerCase().replace(/no\.?\s*/g, " ").match(/\d+[a-z]?(?:-[a-z0-9]+)*/g) ?? [])];
}

function BulkAdd() {
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState("");

  async function add(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const element = event.currentTarget;
    const form = new FormData(element);
    const status = form.get("status") as RecordStatus;
    const numbers = numbersIn(String(form.get("numbers"))).slice(0, 300);
    if (numbers.length === 0) return setMessage("번호를 적어 주세요.");
    setPending(true);
    setMessage("");
    try {
      const items = await lookupNendoroids(numbers);
      const existing = getAllRecords();
      let already = 0;
      for (const item of items) {
        const before = existing[item.key];
        if (before && !before.deleted) {
          already++;
          // 적어 둔 구매가와 메모는 그대로 두고 상태만 바꾼다.
          if (before.status !== status) saveLocalRecord(item, { ...fieldsOf(before), status });
          continue;
        }
        saveLocalRecord(item, { status, quantity: 1, pricePaid: null, purchasedOn: null, memo: null });
      }
      const found = new Set(items.map((item) => item.key.slice(2)));
      const missing = numbers.filter((n) => !found.has(n));
      setMessage(
        [
          `${items.length}종을 ${RECORD_LABEL[status]}로 저장했습니다.`,
          already > 0 && `이미 있던 기록 ${already}종 포함.`,
          missing.length > 0 && `못 찾은 번호: ${missing.join(", ")}`,
        ]
          .filter(Boolean)
          .join(" "),
      );
      if (missing.length === 0) element.reset();
    } catch (error) {
      console.error("번호 조회 실패", error);
      setMessage("불러오지 못했습니다. 잠시 뒤 다시 시도해 주세요.");
    } finally {
      setPending(false);
    }
  }

  return (
    <details>
      <summary>넨도로이드 번호로 한꺼번에 등록</summary>
      <form onSubmit={add}>
        <label>
          상자에 적힌 번호
          <textarea name="numbers" placeholder="407, 1560, 2069" inputMode="text" />
        </label>
        <fieldset aria-label="상태">
          {RECORD_STATUSES.map((s, i) => (
            <label key={s}>
              <input type="radio" name="status" value={s} defaultChecked={i === 0} />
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
      </form>
    </details>
  );
}

function fieldsOf({ quantity, pricePaid, purchasedOn, memo }: LocalRecord) {
  return { quantity, pricePaid, purchasedOn, memo };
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

/** "내 컬렉션"의 도구: 번호로 한꺼번에 등록, 진열장 공유. */
export default function CollectionTools({ records }: { records: LocalRecord[] }) {
  return (
    <Tools>
      <BulkAdd />
      <Share records={records} />
    </Tools>
  );
}
