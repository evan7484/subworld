"use client";

import Link from "next/link";
import { useEffect, useRef } from "react";
import styled from "styled-components";
import { formatCount } from "@/lib/format";
import { TYPE_COLOR, type ProductType, type TypeCount } from "@/lib/types";

const List = styled.ul`
  display: flex;
  flex-wrap: wrap;
  gap: 8px;

  /* 휴대폰에서는 한 줄로 두고 옆으로 민다 */
  @media (max-width: 640px) {
    flex-wrap: nowrap;
    margin: -4px calc(-1 * var(--gutter));
    padding: 4px var(--gutter);
    overflow-x: auto;
    scrollbar-width: none;

    li {
      flex: none;
    }
  }
`;

const Tab = styled(Link)<{ $color: string; $active: boolean }>`
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 8px 14px;
  border: 2px solid ${(p) => (p.$active ? p.$color : "var(--line)")};
  border-radius: 8px;
  background: ${(p) => (p.$active ? p.$color : "var(--shelf)")};
  color: ${(p) => (p.$active ? "#fff" : "var(--ink)")};
  font-weight: 700;

  span {
    font-size: 0.8125rem;
    font-weight: 400;
    font-variant-numeric: tabular-nums;
    opacity: ${(p) => (p.$active ? 0.85 : 0.6)};
  }

  &:hover {
    border-color: ${(p) => p.$color};
  }
`;

/** 종류 색인 탭. 상품이 없는 종류는 숨긴다. */
export default function TypeTabs({
  types,
  active,
  hrefs,
  allHref,
}: {
  types: TypeCount[];
  active?: ProductType;
  /** 종류별 이동 주소 */
  hrefs: Record<ProductType, string>;
  /** "전체" 탭 주소. 없으면 전체 탭을 그리지 않는다 */
  allHref?: string;
}) {
  const list = useRef<HTMLUListElement>(null);
  // 고른 종류가 화면 밖에 있으면 보이는 데까지 옆으로 민다.
  useEffect(() => {
    const el = list.current;
    const current = el?.querySelector<HTMLElement>("[aria-current]");
    if (!el || !current) return;
    const box = el.getBoundingClientRect();
    const tab = current.getBoundingClientRect();
    el.scrollLeft += tab.left - box.left - (box.width - tab.width) / 2;
  }, [active]);

  const visible = types.filter((t) => t.count > 0);
  const total = visible.reduce((sum, t) => sum + t.count, 0);

  return (
    <nav aria-label="상품 종류">
      <List ref={list}>
        {allHref && (
          <li>
            <Tab href={allHref} $color="#171A3A" $active={!active} aria-current={!active ? "page" : undefined}>
              전체 <span>{formatCount(total)}</span>
            </Tab>
          </li>
        )}
        {visible.map((t) => (
          <li key={t.type}>
            <Tab
              href={hrefs[t.type]}
              $color={TYPE_COLOR[t.type]}
              $active={active === t.type}
              aria-current={active === t.type ? "page" : undefined}
            >
              {t.label} <span>{formatCount(t.count)}</span>
            </Tab>
          </li>
        ))}
      </List>
    </nav>
  );
}
