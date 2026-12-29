"use client";

import { useEffect, useState } from "react";
import styled from "styled-components";
import type { RecordItem } from "@/lib/record-items";
import { deleteLocalRecord, saveLocalRecord, useRecord, type LocalRecord } from "@/lib/records-store";
import { RECORD_COLOR, RECORD_LABEL, type RecordStatus } from "@/lib/types";

const Row = styled.div`
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
  margin-top: 8px;

  button {
    height: 40px;
    padding: 0;
    border: 1px solid var(--line);
    border-radius: 8px;
    background: var(--shelf);
    color: var(--ink-soft);
    font-size: 0.875rem;
    cursor: pointer;
  }

  button:hover {
    border-color: var(--ink);
    color: var(--ink);
  }

  button[aria-pressed="true"] {
    border-color: var(--on);
    background: var(--on);
    color: #fff;
    font-weight: 700;
  }

  button[data-undo] {
    grid-column: 1 / -1;
    border-color: var(--ink);
    color: var(--ink);
  }
`;

const QUICK: RecordStatus[] = ["OWNED", "WISH"];
const UNDO_MS = 6000;

/** 도감 카드에서 바로 보유·찜을 적는다. 켜진 것을 다시 누르면 지우고, 잠시 되돌릴 수 있게 둔다. */
export default function QuickRecord({ item }: { item: RecordItem }) {
  const record = useRecord(item.key);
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

  if (removed && !record) {
    return (
      <Row>
        <button type="button" data-undo autoFocus onClick={() => save(removed.status, removed)}>
          지웠습니다 · 되돌리기
        </button>
      </Row>
    );
  }
  return (
    <Row role="group" aria-label={`${item.name} 기록`}>
      {QUICK.map((status) => {
        const on = record?.status === status;
        return (
          <button
            key={status}
            type="button"
            aria-pressed={on}
            style={{ "--on": RECORD_COLOR[status] } as React.CSSProperties}
            onClick={() => {
              if (!on) return save(status, record);
              deleteLocalRecord(item.key);
              setRemoved(record);
            }}
          >
            {RECORD_LABEL[status]}
          </button>
        );
      })}
    </Row>
  );
}
