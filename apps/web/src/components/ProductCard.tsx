"use client";

import Link from "next/link";
import { useState } from "react";
import styled from "styled-components";
import { dropPercent, formatMonth, formatPrice } from "@/lib/format";
import { TYPE_COLOR, type ProductItem } from "@/lib/types";

const Card = styled.li`
  display: flex;
  flex-direction: column;
  min-width: 0;
`;

const BuyLink = styled.a`
  display: block;

  &:hover h3 {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
`;

const Photo = styled.div`
  position: relative;
  aspect-ratio: 1;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--shelf);

  img {
    width: 100%;
    height: 100%;
    padding: 8px;
    object-fit: contain;
    border-radius: 10px;
  }
`;

const NoPhoto = styled.div`
  display: grid;
  place-items: center;
  height: 100%;
  color: var(--ink-soft);
  font-size: 0.875rem;
`;

/** 진열대 가격표: 이 화면에서 유일하게 기울어진 요소. */
const PriceTag = styled.span`
  position: absolute;
  right: -6px;
  bottom: -10px;
  padding: 3px 10px 3px 20px;
  background: var(--tag);
  color: var(--ink);
  font-weight: 700;
  font-size: 0.9375rem;
  line-height: 1.5;
  font-variant-numeric: tabular-nums;
  transform: rotate(-3deg);
  clip-path: polygon(12px 0, 100% 0, 100% 100%, 12px 100%, 0 50%);

  &::before {
    content: "";
    position: absolute;
    left: 10px;
    top: 50%;
    width: 5px;
    height: 5px;
    margin-top: -2.5px;
    border-radius: 50%;
    background: var(--paper);
  }
`;

/** 가격이 내렸거나 발매 예정일 때 사진 왼쪽 위에 붙는 표시. */
const Flag = styled.span<{ $tone: "drop" | "release" }>`
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 8px;
  border-radius: 6px;
  background: ${(p) => (p.$tone === "drop" ? "var(--sign)" : "var(--ink)")};
  color: #fff;
  font-size: 0.75rem;
  font-weight: 700;
  line-height: 1.6;
`;

const TypeLine = styled.p<{ $color: string }>`
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 18px;
  color: ${(p) => p.$color};
  font-size: 0.8125rem;
  font-weight: 700;

  &::before {
    content: "";
    width: 8px;
    height: 8px;
    border-radius: 2px;
    background: currentColor;
  }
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

const Meta = styled.p`
  margin-top: 6px;
  color: var(--ink-soft);
  font-size: 0.8125rem;
  line-height: 1.5;

  a {
    color: var(--ink);
    text-decoration: underline;
    text-decoration-color: var(--line);
    text-underline-offset: 3px;
  }

  a:hover {
    text-decoration-color: var(--ink);
  }

  s {
    margin-right: 6px;
    font-variant-numeric: tabular-nums;
  }
`;

export default function ProductCard({ product, showWork = true }: { product: ProductItem; showWork?: boolean }) {
  const [imageFailed, setImageFailed] = useState(false);
  const drop = dropPercent(product.price, product.previousPrice);
  const release = product.releaseMonth ? `${formatMonth(product.releaseMonth)} 발매` : product.preorder ? "예약" : null;
  const typeText = product.subCategory ? `${product.typeLabel} ${product.subCategory}` : product.typeLabel;

  return (
    <Card>
      <BuyLink
        href={product.productUrl}
        target="_blank"
        rel="noopener noreferrer nofollow"
        aria-label={`${product.title}, ${formatPrice(product.price)}${drop ? `, ${drop}% 내림` : ""}, ${product.source.name}에서 새 창으로 열기`}
      >
        <Photo>
          {product.imageUrl && !imageFailed ? (
            <img
              src={product.imageUrl}
              alt=""
              loading="lazy"
              referrerPolicy="no-referrer"
              onError={() => setImageFailed(true)}
            />
          ) : (
            <NoPhoto>이미지 없음</NoPhoto>
          )}
          {drop ? <Flag $tone="drop">{drop}% 내림</Flag> : release && <Flag $tone="release">{release}</Flag>}
          <PriceTag>{formatPrice(product.price)}</PriceTag>
        </Photo>
        <TypeLine $color={TYPE_COLOR[product.type]}>{typeText}</TypeLine>
        <Title>{product.title}</Title>
      </BuyLink>
      <Meta>
        {showWork && product.work && (
          <>
            <Link href={`/works/${product.work.id}`}>{product.work.title}</Link>
            <br />
          </>
        )}
        {drop && product.previousPrice !== null && <s>{formatPrice(product.previousPrice)}</s>}
        {product.source.name}에서 판매
        <br />
        <Link href={`/products/${product.id}`}>가격 변동·중고 찾기</Link>
      </Meta>
    </Card>
  );
}
