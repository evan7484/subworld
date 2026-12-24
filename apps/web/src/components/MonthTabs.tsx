"use client";

import Link from "next/link";
import styled from "styled-components";
import { formatCount, formatMonth } from "@/lib/format";

const List = styled.ul`
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
`;

const Tab = styled(Link)<{ $active: boolean }>`
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 8px 14px;
  border: 2px solid ${(p) => (p.$active ? "var(--ink)" : "var(--line)")};
  border-radius: 8px;
  background: ${(p) => (p.$active ? "var(--ink)" : "var(--shelf)")};
  color: ${(p) => (p.$active ? "#fff" : "var(--ink)")};
  font-weight: 700;

  span {
    font-size: 0.8125rem;
    font-weight: 400;
    font-variant-numeric: tabular-nums;
    opacity: ${(p) => (p.$active ? 0.85 : 0.6)};
  }

  &:hover {
    border-color: var(--ink);
  }
`;

export default function MonthTabs({
  months,
  active,
}: {
  months: { month: string; count: number }[];
  active: string;
}) {
  return (
    <nav aria-label="발매 월">
      <List>
        {months.map((m) => (
          <li key={m.month}>
            <Tab href={`/releases?month=${m.month}`} $active={m.month === active} aria-current={m.month === active ? "page" : undefined}>
              {formatMonth(m.month)} <span>{formatCount(m.count)}</span>
            </Tab>
          </li>
        ))}
      </List>
    </nav>
  );
}
