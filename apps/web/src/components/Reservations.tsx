"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import styled from "styled-components";
import { lookupReleaseMonths } from "@/app/collection/actions";
import { formatCount, formatMonth, formatPrice, seoulMonth } from "@/lib/format";
import { detailsOf, saveLocalRecord, type LocalRecord } from "@/lib/records-store";
import { NO_RESERVATION, remainingOf } from "@/lib/reservation";

const Bar = styled.div`
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px 24px;

  &[hidden] {
    display: none;
  }

  p {
    font-size: 1.0625rem;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
  }

  small {
    display: block;
    color: var(--ink-soft);
    font-size: 0.8125rem;
    font-weight: 400;
  }

  label {
    display: flex;
    align-items: center;
    gap: 8px;
    color: var(--ink-soft);
    font-size: 0.875rem;
  }

  select {
    height: 40px;
    max-width: 200px;
    padding: 0 10px;
    border: 2px solid var(--line);
    border-radius: 8px;
    background: var(--shelf);
    color: var(--ink);
    font: inherit;
    font-size: 1rem;
  }
`;

const Empty = styled.p`
  margin-top: 16px;
  color: var(--ink-soft);
`;

const Done = styled.p`
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
  padding: 10px 14px;
  border-radius: 8px;
  background: var(--ink);
  color: #fff;

  button {
    margin-left: auto;
    padding: 6px 4px;
    border: 0;
    background: none;
    color: inherit;
    font: inherit;
    font-weight: 700;
    text-decoration: underline;
    text-underline-offset: 3px;
    white-space: nowrap;
    cursor: pointer;
  }
`;

const Month = styled.section<{ $late: boolean }>`
  margin-top: 28px;

  h3 {
    display: flex;
    flex-wrap: wrap;
    align-items: baseline;
    justify-content: space-between;
    gap: 2px 12px;
    padding-bottom: 8px;
    border-bottom: 2px solid ${(p) => (p.$late ? "var(--sign)" : "var(--ink)")};
    color: ${(p) => (p.$late ? "var(--sign)" : "var(--ink)")};
    font-size: 1.125rem;
    font-weight: 700;
  }

  h3 span {
    color: var(--ink-soft);
    font-size: 0.875rem;
    font-weight: 500;
    font-variant-numeric: tabular-nums;
  }
`;

const Row = styled.li`
  display: grid;
  grid-template-columns: 64px minmax(0, 1fr) auto;
  align-items: center;
  gap: 4px 14px;
  padding: 12px 0;
  border-bottom: 1px solid var(--line);

  > a:first-child {
    display: block;
    width: 64px;
    height: 64px;
    overflow: hidden;
    border: 1px solid var(--line);
    border-radius: 8px;
    background: var(--shelf);
  }

  img {
    display: block;
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  strong {
    display: -webkit-box;
    overflow: hidden;
    font-weight: 500;
    line-height: 1.4;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  small {
    display: block;
    margin-top: 2px;
    color: var(--ink-soft);
    font-size: 0.8125rem;
    font-variant-numeric: tabular-nums;
  }

  > button {
    min-height: 44px;
    padding: 0 14px;
    border: 2px solid var(--ink);
    border-radius: 8px;
    background: none;
    color: var(--ink);
    font: inherit;
    font-size: 0.9375rem;
    font-weight: 700;
    white-space: nowrap;
    cursor: pointer;
  }

  > button:hover {
    background: var(--ink);
    color: #fff;
  }
`;

/** 쇼핑몰이 적은 발매월을 기록에 채운다. 직접 적은 것은 건드리지 않는다. */
export function useCatalogMonths(records: LocalRecord[]) {
  const keys = records
    .filter((r) => r.status === "PREORDER" && !r.reservation?.releaseByHand)
    .map((r) => r.item.key)
    .sort()
    .slice(0, 200)
    .join(",");
  useEffect(() => {
    if (!keys) return;
    let stale = false;
    lookupReleaseMonths(keys.split(",")).then(
      (months) => {
        if (stale) return;
        for (const record of records) {
          const releaseMonth = months[record.item.key];
          if (!releaseMonth || record.reservation?.releaseByHand || record.reservation?.releaseMonth === releaseMonth) continue;
          saveLocalRecord(record.item, {
            ...detailsOf(record),
            status: record.status,
            reservation: { ...(record.reservation ?? NO_RESERVATION), releaseMonth },
          });
        }
      },
      (error) => console.error("발매월 조회 실패", error),
    );
    return () => {
      stale = true;
    };
    // 예약 목록이 달라졌을 때만 다시 묻는다. 채운 뒤에 또 묻지 않게 records는 뺀다.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [keys]);
}

/** 여러 건의 낼 돈을 더한다. 가격을 안 적은 것은 세어만 둔다. */
function due(records: LocalRecord[]) {
  let total = 0;
  let unknown = 0;
  for (const record of records) {
    const remaining = remainingOf(record);
    if (remaining === null) unknown++;
    else total += remaining;
  }
  return { total, unknown };
}

function detail(record: LocalRecord): string {
  const remaining = remainingOf(record);
  const paid = record.reservation?.deposit ?? 0;
  return [
    record.reservation?.shop,
    record.quantity > 1 ? `${record.quantity}개` : null,
    remaining === null ? "가격 안 적음" : remaining === 0 ? "다 냄" : paid > 0 ? `남은 돈 ${formatPrice(remaining)}` : formatPrice(remaining),
  ]
    .filter(Boolean)
    .join(" · ");
}

/** "내 컬렉션"의 예약: 발매월마다 묶고, 받으면 바로 보유로 바꾼다. */
export default function Reservations({ records }: { records: LocalRecord[] }) {
  const [shop, setShop] = useState("");
  const [received, setReceived] = useState<LocalRecord | null>(null);

  const shops = useMemo(
    () => [...new Set(records.map((r) => r.reservation?.shop).filter((s): s is string => Boolean(s)))].sort((a, b) => a.localeCompare(b)),
    [records],
  );
  // 고른 구매처의 예약을 모두 받으면 목록에서 사라지므로 전체로 돌아간다.
  const picked = shops.includes(shop) ? shop : "";
  const visible = picked ? records.filter((r) => r.reservation?.shop === picked) : records;

  const groups = useMemo(() => {
    const now = seoulMonth(new Date());
    const byMonth = new Map<string, LocalRecord[]>();
    for (const record of visible) {
      const month = record.reservation?.releaseMonth;
      const key = !month ? "unknown" : month < now ? "late" : month;
      byMonth.set(key, [...(byMonth.get(key) ?? []), record]);
    }
    const order = (key: string) => (key === "late" ? "0" : key === "unknown" ? "9" : key);
    return [...byMonth].sort(([a], [b]) => order(a).localeCompare(order(b)));
  }, [visible]);

  function receive(record: LocalRecord) {
    saveLocalRecord(record.item, { ...detailsOf(record), status: "OWNED" });
    setReceived(record);
  }

  const all = due(visible);
  return (
    <>
      <Bar hidden={visible.length === 0}>
        <p>
          앞으로 낼 돈 {formatPrice(all.total)}
          {all.unknown > 0 && <small>가격을 안 적은 {formatCount(all.unknown)}건은 빠졌습니다</small>}
        </p>
        {shops.length > 0 && (
          <label>
            구매처
            <select value={picked} onChange={(event) => setShop(event.target.value)}>
              <option value="">전체</option>
              {shops.map((name) => (
                <option key={name}>{name}</option>
              ))}
            </select>
          </label>
        )}
      </Bar>
      <div role="status">
        {received && (
          <Done>
            {received.item.name}: 보유로 옮겼습니다.
            <button
              type="button"
              onClick={() => {
                saveLocalRecord(received.item, { ...detailsOf(received), status: "PREORDER" });
                setReceived(null);
              }}
            >
              되돌리기
            </button>
          </Done>
        )}
      </div>
      {visible.length === 0 && <Empty>예약한 것이 없습니다.</Empty>}
      {groups.map(([key, items]) => {
        const { total } = due(items);
        return (
          <Month key={key} $late={key === "late"}>
            <h3>
              {key === "late" ? "발매월이 지남" : key === "unknown" ? "발매월 모름" : formatMonth(key)}
              <span>
                {formatCount(items.length)}건{total > 0 && ` · 낼 돈 ${formatPrice(total)}`}
              </span>
            </h3>
            <ul>
              {items.map((record) => (
                <Row key={record.item.key}>
                  <Link href={`${record.item.href}#record`} tabIndex={-1} aria-hidden>
                    {record.item.imageUrl && <img src={record.item.imageUrl} alt="" loading="lazy" />}
                  </Link>
                  <Link href={`${record.item.href}#record`}>
                    <strong lang={record.item.ja ? "ja" : undefined}>{record.item.name}</strong>
                    <small>
                      {key === "late" && `${formatMonth(record.reservation!.releaseMonth!)} · `}
                      {detail(record)}
                    </small>
                  </Link>
                  <button type="button" onClick={() => receive(record)} aria-label={`${record.item.name} 받았어요`}>
                    받았어요
                  </button>
                </Row>
              ))}
            </ul>
          </Month>
        );
      })}
    </>
  );
}
