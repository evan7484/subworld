"use client";

import Link from "next/link";
import { useState } from "react";
import styled from "styled-components";
import { dropPercent, formatDate, formatMonth, formatPrice } from "@/lib/format";
import { TYPE_COLOR, type ProductItem } from "@/lib/types";

const Wrap = styled.div`
  display: grid;
  grid-template-columns: minmax(0, 320px) minmax(0, 1fr);
  gap: 32px;
  padding-top: 48px;

  @media (max-width: 720px) {
    grid-template-columns: minmax(0, 1fr);
    gap: 20px;
    padding-top: 24px;
  }
`;

const Photo = styled.div`
  display: grid;
  place-items: center;
  aspect-ratio: 1;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--shelf);
  color: var(--ink-soft);

  img {
    width: 100%;
    height: 100%;
    padding: 12px;
    object-fit: contain;
  }
`;

const Kind = styled.p<{ $color: string }>`
  color: ${(p) => p.$color};
  font-size: 0.875rem;
  font-weight: 700;
`;

const Title = styled.h1`
  margin-top: 4px;
  font-size: clamp(1.25rem, 3vw, 1.75rem);
  font-weight: 700;
  line-height: 1.35;
`;

export const PriceLine = styled.p`
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 4px 12px;
  margin-top: 16px;
  font-size: 1.75rem;
  font-weight: 700;
  font-variant-numeric: tabular-nums;

  s {
    color: var(--ink-soft);
    font-size: 1rem;
    font-weight: 400;
  }

  em {
    color: var(--sign);
    font-size: 1rem;
    font-style: normal;
  }
`;

const Facts = styled.p`
  margin-top: 8px;
  color: var(--ink-soft);
  font-size: 0.9375rem;

  a {
    color: var(--ink);
    text-decoration: underline;
    text-underline-offset: 3px;
  }
`;

/** 쇼핑몰로 나가는 버튼. */
export const BuyButton = styled.a`
  display: inline-block;
  margin-top: 20px;
  padding: 12px 20px;
  border-radius: 8px;
  background: var(--sign);
  color: #fff;
  font-weight: 700;

  &:hover {
    filter: brightness(0.92);
  }
`;

export default function ProductSummary({ product, children }: { product: ProductItem; children?: React.ReactNode }) {
  const [failed, setFailed] = useState(false);
  const drop = dropPercent(product.price, product.previousPrice);
  const facts = [
    product.releaseMonth ? `${formatMonth(product.releaseMonth)} 발매 예정` : product.preorder ? "예약 상품" : null,
    `${formatDate(product.lastSeenAt)}에 확인한 가격`,
  ].filter(Boolean);

  return (
    <Wrap>
      <Photo>
        {product.imageUrl && !failed ? (
          <img src={product.imageUrl} alt="" referrerPolicy="no-referrer" onError={() => setFailed(true)} />
        ) : (
          "이미지 없음"
        )}
      </Photo>
      <div>
        <Kind $color={TYPE_COLOR[product.type]}>
          {product.subCategory ? `${product.typeLabel} ${product.subCategory}` : product.typeLabel}
        </Kind>
        <Title>{product.title}</Title>
        <PriceLine>
          {formatPrice(product.price)}
          {drop && product.previousPrice !== null && (
            <>
              <s>{formatPrice(product.previousPrice)}</s>
              <em>{drop}% 내림</em>
            </>
          )}
        </PriceLine>
        <Facts>
          {product.work && (
            <>
              <Link href={`/works/${product.work.id}`}>{product.work.title}</Link>
              {" · "}
            </>
          )}
          {facts.join(" · ")}
        </Facts>
        <BuyButton href={product.productUrl} target="_blank" rel="noopener noreferrer nofollow">
          {product.source.name}에서 보기 ↗
        </BuyButton>
        {children}
      </div>
    </Wrap>
  );
}
