"use client";

import Link from "next/link";
import styled from "styled-components";
import { FEEDBACK_LABEL, REASON_LABEL, type FeedbackItem } from "@/lib/feedback";

const List = styled.ul`
  display: grid;
  gap: 12px;
  max-width: 760px;

  li {
    padding: 16px;
    border: 1px solid var(--line);
    border-radius: 12px;
    background: var(--shelf);
  }

  header {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 4px 10px;
    font-size: 0.875rem;
  }

  time {
    margin-left: auto;
    color: var(--ink-soft);
  }

  p {
    margin-top: 8px;
    white-space: pre-wrap;
  }

  small {
    display: block;
    margin-top: 8px;
    color: var(--ink-soft);
    font-size: 0.8125rem;
  }

  a {
    text-decoration: underline;
    text-underline-offset: 3px;
  }

  form {
    display: flex;
    gap: 8px;
    margin-top: 12px;
  }

  button {
    height: 40px;
    padding: 0 16px;
    border: 2px solid var(--ink);
    border-radius: 8px;
    background: none;
    font-size: 0.875rem;
    font-weight: 700;
    cursor: pointer;
  }

  button[value="delete"] {
    margin-left: auto;
    border-color: var(--line);
    color: var(--sign);
  }
`;

const COLOR = { BUG: "var(--sign)", SUGGESTION: "#0B8A96", PRODUCT: "#6B3FE8" } as const;

const Kind = styled.span<{ $color: string }>`
  padding: 1px 8px;
  border-radius: 6px;
  background: ${(p) => p.$color};
  color: #fff;
  font-weight: 700;
`;

const time = new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", dateStyle: "medium", timeStyle: "short" });

/** 관리자용 제보 목록. */
export default function FeedbackList({
  items,
  back,
  handle,
}: {
  items: FeedbackItem[];
  /** 처리한 뒤 돌아올 쿼리 */
  back: string;
  handle: (form: FormData) => Promise<void>;
}) {
  return (
    <List>
      {items.map((f) => (
        <li key={f.id}>
          <header>
            <Kind $color={COLOR[f.kind]}>{FEEDBACK_LABEL[f.kind]}</Kind>
            {f.reason && <strong>{REASON_LABEL[f.reason]}</strong>}
            <time dateTime={f.createdAt}>{time.format(new Date(f.createdAt))}</time>
          </header>
          {f.productId !== null && (
            <p>
              <Link href={`/products/${f.productId}`}>{f.productTitle}</Link>
            </p>
          )}
          {f.message && <p>{f.message}</p>}
          {(f.browser || (f.page && f.kind !== "PRODUCT")) && (
            <small>
              {f.page && f.kind !== "PRODUCT" && <Link href={f.page}>{f.page}</Link>}
              {f.page && f.browser && " · "}
              {f.browser}
            </small>
          )}
          <form action={handle}>
            <input type="hidden" name="id" value={f.id} />
            <input type="hidden" name="back" value={back} />
            <button type="submit" name="do" value={f.done ? "reopen" : "done"}>
              {f.done ? "다시 열기" : "처리함"}
            </button>
            {/* 지우기는 되돌릴 수 없으므로 처리한 것에만 둔다. */}
            {f.done && (
              <button type="submit" name="do" value="delete">
                삭제
              </button>
            )}
          </form>
        </li>
      ))}
    </List>
  );
}
