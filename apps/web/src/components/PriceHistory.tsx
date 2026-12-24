"use client";

import styled from "styled-components";
import { formatDate, formatPrice } from "@/lib/format";

const Chart = styled.svg`
  display: block;
  width: 100%;
  height: 120px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--shelf);
`;

const Table = styled.table`
  width: 100%;
  margin-top: 16px;
  border-collapse: collapse;
  font-variant-numeric: tabular-nums;

  th,
  td {
    padding: 8px 4px;
    border-bottom: 1px solid var(--line);
    text-align: left;
  }

  th {
    color: var(--ink-soft);
    font-size: 0.8125rem;
    font-weight: 500;
  }

  td:last-child,
  th:last-child {
    text-align: right;
  }
`;

const Change = styled.span<{ $down: boolean }>`
  color: ${(p) => (p.$down ? "var(--sign)" : "var(--ink-soft)")};
  font-weight: 700;
`;

const Empty = styled.p`
  color: var(--ink-soft);
`;

const W = 600;
const H = 120;
const PAD = 16;

/** 가격이 바뀐 시점들을 계단 모양 선으로 그린다. 시간 축은 기록 순서 간격이 아니라 실제 시각이다. */
function stepPath(prices: { price: number; at: string }[], until: number): string {
  const times = prices.map((p) => new Date(p.at).getTime());
  const start = times[0];
  const span = Math.max(until - start, 1);
  const values = prices.map((p) => p.price);
  const min = Math.min(...values);
  const range = Math.max(Math.max(...values) - min, 1);
  const x = (t: number) => PAD + ((t - start) / span) * (W - PAD * 2);
  const y = (v: number) => H - PAD - ((v - min) / range) * (H - PAD * 2);
  let d = `M ${x(times[0])} ${y(values[0])}`;
  for (let i = 1; i < prices.length; i++) d += ` H ${x(times[i])} V ${y(values[i])}`;
  return `${d} H ${x(until)}`;
}

export default function PriceHistory({
  prices,
  lastSeenAt,
}: {
  prices: { price: number; at: string }[];
  /** 마지막으로 쇼핑몰에서 확인한 시각. 그래프의 오른쪽 끝이다 */
  lastSeenAt: string;
}) {
  if (prices.length === 0) return <Empty>아직 가격 기록이 없습니다. 다음 수집부터 쌓입니다.</Empty>;

  const rows = prices.map((p, i) => ({ ...p, diff: i === 0 ? null : p.price - prices[i - 1].price })).reverse();
  const lowest = Math.min(...prices.map((p) => p.price));
  const highest = Math.max(...prices.map((p) => p.price));

  return (
    <>
      {prices.length > 1 ? (
        <Chart viewBox={`0 0 ${W} ${H}`} preserveAspectRatio="none" role="img" aria-label={`가격 변동 그래프. 최저 ${formatPrice(lowest)}, 최고 ${formatPrice(highest)}`}>
          <path
            d={stepPath(prices, Math.max(new Date(lastSeenAt).getTime(), new Date(prices[prices.length - 1].at).getTime()))}
            fill="none"
            stroke="var(--sign)"
            strokeWidth="2"
            vectorEffect="non-scaling-stroke"
          />
        </Chart>
      ) : (
        <Empty>{formatDate(prices[0].at)}부터 지켜본 뒤로 가격이 바뀐 적이 없습니다.</Empty>
      )}
      <Table>
        <thead>
          <tr>
            <th scope="col">확인한 날</th>
            <th scope="col">변동</th>
            <th scope="col">가격</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.at}>
              <td>{formatDate(row.at)}</td>
              <td>
                {row.diff === null ? (
                  "처음 확인"
                ) : (
                  <Change $down={row.diff < 0}>
                    {row.diff < 0 ? "▼" : "▲"} {formatPrice(Math.abs(row.diff))}
                  </Change>
                )}
              </td>
              <td>{formatPrice(row.price)}</td>
            </tr>
          ))}
        </tbody>
      </Table>
    </>
  );
}
