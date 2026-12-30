"use client";

import Link from "next/link";
import styled from "styled-components";
import { formatCount, formatMonth, hrefWith } from "@/lib/format";

const Bar = styled.nav`
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
`;

const Current = styled.p`
  min-width: 10em;
  text-align: center;
  font-family: var(--font-display);
  font-size: 1.375rem;
  line-height: 1.2;

  span {
    display: block;
    color: var(--ink-soft);
    font-family: var(--font-body, inherit);
    font-size: 0.8125rem;
    font-variant-numeric: tabular-nums;
  }
`;

const Arrow = styled(Link)`
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border: 2px solid var(--line);
  border-radius: 999px;
  background: var(--shelf);
  color: var(--ink);

  &:hover {
    border-color: var(--ink);
  }

  &[aria-disabled="true"] {
    opacity: 0.35;
    pointer-events: none;
  }

  svg {
    width: 18px;
    height: 18px;
  }
`;

function Chevron({ back }: { back?: boolean }) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" aria-hidden>
      <path d={back ? "M15 5l-7 7 7 7" : "M9 5l7 7-7 7"} />
    </svg>
  );
}

/** 발매 월을 앞뒤 화살표로 넘긴다. 일정이 있는 달만 오간다. */
export default function MonthTabs({
  months,
  active,
  kind,
}: {
  /** shop: 쇼핑몰 예약 상품 수, yes24: YES24 예약·신간 수, nendoroid: 넨도로이드 종 수 */
  months: { month: string; shop: number; yes24: number; nendoroid?: number }[];
  active: string;
  /** 달을 넘겨도 유지할 종류 */
  kind?: string;
}) {
  const index = Math.max(
    0,
    months.findIndex((m) => m.month === active),
  );
  const { shop, yes24, nendoroid = 0 } = months[index];
  const prev = months[index - 1];
  const next = months[index + 1];
  const arrow = (target: { month: string } | undefined, back: boolean) => (
    <Arrow
      href={target ? hrefWith("/releases", { kind }, { month: target.month }) : "#"}
      aria-label={target ? `${formatMonth(target.month)}로` : back ? "이전 달 없음" : "다음 달 없음"}
      aria-disabled={target ? undefined : "true"}
      tabIndex={target ? undefined : -1}
    >
      <Chevron back={back} />
    </Arrow>
  );

  return (
    <Bar aria-label="발매 월">
      {arrow(prev, true)}
      <Current aria-live="polite">
        {formatMonth(months[index].month)}
        <span>
          {[shop > 0 && `쇼핑몰 ${formatCount(shop)}개`, yes24 > 0 && `YES24 ${formatCount(yes24)}개`, nendoroid > 0 && `${formatCount(nendoroid)}종`]
            .filter(Boolean)
            .join(" · ")}
        </span>
      </Current>
      {arrow(next, false)}
    </Bar>
  );
}
