"use client";

import { useEffect, useState } from "react";
import styled from "styled-components";
import type { RecordItem } from "@/lib/record-items";
import { deleteLocalRecord, saveLocalRecord, useRecord, type LocalRecord } from "@/lib/records-store";
import { RECORD_COLOR, type RecordStatus } from "@/lib/types";

/** 사진과 같은 크기로 카드 위에 덮는다. 버튼이 아닌 곳을 누르면 아래 링크로 간다. */
const Layer = styled.div`
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  aspect-ratio: 1;
  pointer-events: none;

  button {
    position: absolute;
    display: grid;
    place-items: center;
    padding: 0;
    border: 0;
    cursor: pointer;
    pointer-events: auto;
  }
`;

const Bookmark = styled.button`
  top: 0;
  right: 2px;
  width: 44px;
  height: 48px;
  background: none;

  path {
    fill: rgba(23, 26, 58, 0.28);
    stroke: #fff;
    transition: fill 0.12s;
  }

  svg {
    /* 밝은 사진 위에서도 흰 테두리가 보이게 한다 */
    filter: drop-shadow(0 0 2px rgba(23, 26, 58, 0.75));
  }

  &:hover path {
    fill: rgba(255, 221, 60, 0.55);
  }

  &[aria-pressed="true"] path {
    fill: var(--tag);
    stroke: var(--ink);
  }
`;

const Owned = styled.button`
  right: 8px;
  bottom: 8px;
  min-width: 36px;
  height: 36px;
  border-radius: 18px;
  background: var(--shelf);
  box-shadow: 0 1px 6px rgba(23, 26, 58, 0.35);
  color: var(--ink);

  /* 손가락으로 누르기 쉽게 보이는 것보다 넓게 받는다 */
  &::after {
    content: "";
    position: absolute;
    inset: -6px;
  }

  &:hover {
    background: var(--ink);
    color: #fff;
  }

  &[aria-pressed="true"] {
    grid-auto-flow: column;
    gap: 4px;
    padding: 0 12px 0 9px;
    background: ${RECORD_COLOR.OWNED};
    color: #fff;
    font-size: 0.875rem;
    font-weight: 700;
  }
`;

const Undo = styled.button`
  top: 50%;
  left: 50%;
  height: 40px;
  padding: 0 16px !important;
  border-radius: 20px;
  background: var(--ink);
  color: #fff;
  font-size: 0.875rem;
  font-weight: 700;
  white-space: nowrap;
  transform: translate(-50%, -50%);
`;

const UNDO_MS = 6000;

function hasDetails(record: LocalRecord): boolean {
  return record.quantity > 1 || record.pricePaid !== null || record.purchasedOn !== null || record.memo !== null;
}

/** 도감 사진 위에서 바로 적는다: 북마크는 찜, +는 보유. 켜진 것을 다시 누르면 지운다. */
export default function QuickRecord({ item }: { item: RecordItem }) {
  const record = useRecord(item.key);
  // 구매가나 메모까지 적어 둔 기록을 지웠을 때만 잠시 되돌릴 수 있게 둔다. 나머지는 다시 누르면 그만이다.
  const [removed, setRemoved] = useState<LocalRecord | null>(null);

  useEffect(() => {
    if (!removed) return;
    const timer = window.setTimeout(() => setRemoved(null), UNDO_MS);
    return () => window.clearTimeout(timer);
  }, [removed]);

  function save(status: RecordStatus, from: LocalRecord | null) {
    saveLocalRecord(item, {
      status,
      quantity: from?.quantity ?? 1,
      pricePaid: from?.pricePaid ?? null,
      purchasedOn: from?.purchasedOn ?? null,
      memo: from?.memo ?? null,
    });
    setRemoved(null);
  }

  function toggle(status: RecordStatus) {
    if (record?.status !== status) return save(status, record);
    deleteLocalRecord(item.key);
    if (hasDetails(record)) setRemoved(record);
  }

  const wish = record?.status === "WISH";
  const owned = record?.status === "OWNED";
  return (
    <Layer>
      <Bookmark
        type="button"
        aria-pressed={wish}
        aria-label={`${item.name} 찜`}
        title={wish ? "찜 해제" : "찜"}
        onClick={() => toggle("WISH")}
      >
        <svg width="24" height="28" viewBox="0 0 24 28" strokeWidth="2" strokeLinejoin="round" aria-hidden>
          <path d="M4 3h16v21l-8-6-8 6z" />
        </svg>
      </Bookmark>
      {removed && !record && (
        <Undo type="button" onClick={() => save(removed.status, removed)}>
          지움 · 되돌리기
        </Undo>
      )}
      <Owned
        type="button"
        aria-pressed={owned}
        aria-label={`${item.name} 보유`}
        title={owned ? "보유 해제" : "보유"}
        onClick={() => toggle("OWNED")}
      >
        <svg width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" aria-hidden>
          <path d={owned ? "M3 8.5l3.5 3.5L13 4.5" : "M8 2.5v11M2.5 8h11"} />
        </svg>
        {owned && "보유"}
      </Owned>
    </Layer>
  );
}
