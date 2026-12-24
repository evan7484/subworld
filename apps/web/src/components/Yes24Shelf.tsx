"use client";

import { useState } from "react";
import styled from "styled-components";
import { formatPrice } from "@/lib/format";
import type { Yes24Item } from "@/lib/yes24";

const Grid = styled.ul`
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 28px 16px;

  @media (max-width: 480px) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 24px 12px;
  }
`;

const Item = styled.a`
  display: block;

  &:hover h3 {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
`;

const Cover = styled.div`
  position: relative;
  display: grid;
  place-items: center;
  aspect-ratio: 3 / 4;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--shelf);
  color: var(--ink-soft);
  font-size: 0.875rem;

  /* 표지 비율이 제각각이라 칸 크기는 고정하고 그림을 그 안에 맞춘다. */
  img {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    padding: 8px;
    object-fit: contain;
  }
`;

const Kind = styled.p`
  margin-top: 10px;
  color: var(--ink-soft);
  font-size: 0.8125rem;
  font-weight: 700;
`;

const Title = styled.h3`
  display: -webkit-box;
  margin-top: 2px;
  overflow: hidden;
  font-size: 0.9375rem;
  font-weight: 500;
  line-height: 1.45;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
`;

const Price = styled.p`
  margin-top: 4px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;

  span {
    margin-left: 6px;
    color: var(--ink-soft);
    font-size: 0.8125rem;
    font-weight: 400;
  }
`;

export const Yes24Credit = styled.p`
  margin-top: 16px;
  color: var(--ink-soft);
  font-size: 0.8125rem;

  a {
    color: var(--ink);
    text-decoration: underline;
    text-underline-offset: 3px;
  }
`;

function Card({ item, note }: { item: Yes24Item; note?: string }) {
  const [failed, setFailed] = useState(false);
  const status = item.status && item.status !== "판매중" ? item.status : null;
  return (
    <li>
      <Item
        href={item.link}
        target="_blank"
        rel="noopener noreferrer nofollow"
        aria-label={`${item.title}, ${formatPrice(item.price)}, YES24에서 새 창으로 열기`}
      >
        <Cover>
          {item.cover && !failed ? (
            <img src={item.cover} alt="" loading="lazy" referrerPolicy="no-referrer" onError={() => setFailed(true)} />
          ) : (
            "이미지 없음"
          )}
        </Cover>
        <Kind>{[item.kind, note].filter(Boolean).join(" · ")}</Kind>
        <Title>{item.title}</Title>
        <Price>
          {formatPrice(item.price)}
          {status && <span>{status}</span>}
        </Price>
      </Item>
    </li>
  );
}

/**
 * YES24 Open API로 찾은 상품 진열. 약관에 따라 출처를 적고 각 상품을 YES24 상세로 연결한다.
 *
 * @param notes 상품 id별로 종류 옆에 덧붙일 말 (발매일 등)
 */
export default function Yes24Shelf({
  items,
  notes,
  moreHref,
}: {
  items: Yes24Item[];
  notes?: Record<number, string>;
  moreHref?: string;
}) {
  return (
    <>
      <Grid>
        {items.map((item) => (
          <Card key={item.id} item={item} note={notes?.[item.id]} />
        ))}
      </Grid>
      <Yes24Credit>
        자료 출처: YES24. 가격과 판매 상태는 조회한 시점 기준입니다.
        {moreHref && (
          <>
            {" "}
            <a href={moreHref} target="_blank" rel="noopener noreferrer nofollow">
              YES24에서 더 보기 ↗
            </a>
          </>
        )}
      </Yes24Credit>
    </>
  );
}
