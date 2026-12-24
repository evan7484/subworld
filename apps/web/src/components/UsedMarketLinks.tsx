"use client";

import styled from "styled-components";
import { USED_MARKETS } from "@/lib/used";

const Row = styled.div`
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 10px;
  font-size: 0.9375rem;

  span {
    color: var(--ink-soft);
  }

  a {
    padding: 6px 12px;
    border: 1px solid var(--line);
    border-radius: 999px;
    background: var(--shelf);
    font-weight: 500;
  }

  a:hover {
    border-color: var(--ink);
  }
`;

/** 번개장터·당근·중고나라의 검색 결과로 보내는 링크 묶음. */
export default function UsedMarketLinks({ query, label = "중고로 찾기" }: { query: string; label?: string }) {
  return (
    <Row>
      <span>{label}</span>
      {USED_MARKETS.map((market) => (
        <a
          key={market.id}
          href={market.href(query)}
          target="_blank"
          rel="noopener noreferrer nofollow"
          aria-label={`${market.name}에서 "${query}" 검색, 새 창`}
        >
          {market.name} ↗
        </a>
      ))}
    </Row>
  );
}
