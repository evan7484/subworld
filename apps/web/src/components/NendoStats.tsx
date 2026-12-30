"use client";

import { useEffect, useMemo, useState } from "react";
import styled from "styled-components";
import { lookupGenders } from "@/app/collection/actions";
import { formatCount, formatPrice } from "@/lib/format";
import type { LocalRecord } from "@/lib/records-store";
import { GENDER_LABEL, NENDOROID_GENDERS, type NendoroidGender } from "@/lib/types";

/** 색만으로 구분하지 않게 이름과 숫자를 늘 함께 적는다. 색각 이상에서도 갈리는지 확인한 조합이다. */
const GENDER_COLOR: Record<NendoroidGender, string> = { FEMALE: "#E4215F", MALE: "#2458E6", OTHER: "#B85F00" };
const GENDER_ORDER = [...NENDOROID_GENDERS].sort((a, b) => Number(b === "FEMALE") - Number(a === "FEMALE"));

const Box = styled.section`
  margin-top: 28px;

  h2 {
    font-size: 1.125rem;
    font-weight: 700;
  }

  small {
    margin-left: 12px;
    color: var(--ink-soft);
    font-size: 0.875rem;
    font-weight: 500;
  }
`;

const Cards = styled.div`
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr));
  align-items: start;
  gap: 12px;
  margin-top: 12px;
`;

const Card = styled.div`
  padding: 16px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--shelf);

  h3 {
    font-size: 0.9375rem;
    font-weight: 700;
  }

  > p {
    margin-top: 10px;
    color: var(--ink-soft);
    font-size: 0.8125rem;
  }
`;

const Share = styled.div`
  display: flex;
  gap: 2px;
  height: 14px;
  margin-top: 12px;
  overflow: hidden;
  border-radius: 4px;

  i {
    min-width: 3px;
  }
`;

const Rows = styled.ul`
  display: grid;
  gap: 10px;
  margin-top: 12px;
  font-size: 0.9375rem;

  li {
    display: grid;
    grid-template-columns: minmax(0, 1fr) max-content;
    align-items: baseline;
    gap: 4px 12px;
  }

  span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  span i {
    display: inline-block;
    width: 10px;
    height: 10px;
    margin-right: 8px;
    border-radius: 3px;
  }

  em {
    color: var(--ink-soft);
    font-size: 0.875rem;
    font-style: normal;
    font-variant-numeric: tabular-nums;
  }

  em strong {
    color: var(--ink);
  }

  b {
    grid-column: 1 / -1;
    height: 8px;
    min-width: 3px;
    border-radius: 0 4px 4px 0;
    background: #0b8a96;
  }
`;

const percent = (part: number, whole: number) => {
  const value = whole > 0 ? (part / whole) * 100 : 0;
  return `${value > 0 && value < 10 ? value.toFixed(1) : Math.round(value)}%`;
};

/** 여러 건을 이름별로 묶어 종 수와 쓴 돈을 센다. */
function groupBy(records: LocalRecord[], nameOf: (r: LocalRecord) => string | null | undefined) {
  const groups = new Map<string, { kinds: number; spent: number }>();
  let missing = 0;
  for (const record of records) {
    const name = nameOf(record);
    if (!name) {
      missing++;
      continue;
    }
    const group = groups.get(name) ?? { kinds: 0, spent: 0 };
    groups.set(name, { kinds: group.kinds + 1, spent: group.spent + (record.pricePaid ?? 0) * record.quantity });
  }
  return { rows: [...groups].map(([name, value]) => ({ name, ...value })), missing };
}

function Bars({ rows }: { rows: { name: string; kinds: number; spent: number }[] }) {
  const max = Math.max(...rows.map((r) => r.kinds));
  return (
    <Rows>
      {rows.map((r) => (
        <li key={r.name}>
          <span>{r.name}</span>
          <em>
            <strong>{formatCount(r.kinds)}종</strong>
            {r.spent > 0 && ` · ${formatPrice(r.spent)}`}
          </em>
          <b style={{ width: `${(r.kinds / max) * 100}%` }} />
        </li>
      ))}
    </Rows>
  );
}

function useGenders(numbers: string[]): Record<string, NendoroidGender> | null {
  const [genders, setGenders] = useState<Record<string, NendoroidGender> | null>(null);
  const key = numbers.join(",");
  useEffect(() => {
    if (!key) return;
    let stale = false;
    lookupGenders(key.split(",")).then(
      (found) => !stale && setGenders(found),
      (error) => console.error("성별 조회 실패", error),
    );
    return () => {
      stale = true;
    };
  }, [key]);
  return genders;
}

const TOP_SHOPS = 5;

/** 보유한 넨도로이드의 성별·구매처·연도별 통계. */
export default function NendoStats({
  owned,
  genderTotals,
}: {
  /** 보유한 넨도로이드 기록 */
  owned: LocalRecord[];
  /** 도감 전체의 성별 종 수. 수집률의 분모다 */
  genderTotals: Record<NendoroidGender, number>;
}) {
  const numbers = useMemo(() => owned.map((r) => r.item.key.slice(2)).sort(), [owned]);
  const genders = useGenders(numbers);
  const counts = useMemo(() => {
    const counts = { MALE: 0, FEMALE: 0, OTHER: 0 };
    for (const number of numbers) {
      const gender = genders?.[number];
      if (gender) counts[gender]++;
    }
    return counts;
  }, [genders, numbers]);
  const known = counts.MALE + counts.FEMALE + counts.OTHER;

  const years = groupBy(owned, (r) => r.purchasedOn && `${r.purchasedOn.slice(0, 4)}년`);
  const shops = groupBy(owned, (r) => r.reservation?.shop);
  years.rows.sort((a, b) => b.name.localeCompare(a.name));
  shops.rows.sort((a, b) => b.kinds - a.kinds || a.name.localeCompare(b.name));
  const otherShops = shops.rows.slice(TOP_SHOPS);
  const priced = owned.filter((r) => r.pricePaid !== null);
  const pieces = priced.reduce((sum, r) => sum + r.quantity, 0);
  const spent = priced.reduce((sum, r) => sum + r.pricePaid! * r.quantity, 0);

  if (owned.length === 0) return null;
  return (
    <Box>
      <h2>
        넨도로이드 통계
        {pieces > 0 && <small>한 개 평균 {formatPrice(Math.round(spent / pieces))}</small>}
      </h2>
      <Cards>
        <Card>
          <h3>성별</h3>
          {known > 0 && (
            <>
              <Share aria-hidden>
                {GENDER_ORDER.filter((g) => counts[g] > 0).map((g) => (
                  <i key={g} style={{ flex: counts[g], background: GENDER_COLOR[g] }} />
                ))}
              </Share>
              <Rows>
                {GENDER_ORDER.map((g) => (
                  <li key={g}>
                    <span>
                      <i style={{ background: GENDER_COLOR[g] }} />
                      {GENDER_LABEL[g]} {percent(counts[g], known)}
                    </span>
                    <em>
                      <strong>{formatCount(counts[g])}종</strong> · 수집률 {percent(counts[g], genderTotals[g])}
                    </em>
                  </li>
                ))}
              </Rows>
            </>
          )}
        </Card>
        {years.rows.length > 0 && (
          <Card>
            <h3>산 해</h3>
            <Bars rows={years.rows} />
            {years.missing > 0 && <p>구매일을 안 적은 {formatCount(years.missing)}종은 빠졌습니다</p>}
          </Card>
        )}
        {shops.rows.length > 0 && (
          <Card>
            <h3>구매처</h3>
            <Bars rows={shops.rows.slice(0, TOP_SHOPS)} />
            {otherShops.length > 0 && (
              <p>
                그 밖의 {formatCount(otherShops.length)}곳 {formatCount(otherShops.reduce((sum, r) => sum + r.kinds, 0))}종
              </p>
            )}
            {shops.missing > 0 && <p>구매처를 안 적은 {formatCount(shops.missing)}종은 빠졌습니다</p>}
          </Card>
        )}
      </Cards>
    </Box>
  );
}
