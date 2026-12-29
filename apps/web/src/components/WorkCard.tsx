"use client";

import Link from "next/link";
import { useState } from "react";
import styled from "styled-components";
import { formatCount } from "@/lib/format";
import type { WorkSummary } from "@/lib/types";

const Cover = styled.div`
  aspect-ratio: 4 / 3;
  overflow: hidden;
  border: 1px solid var(--line);
  border-bottom: 0;
  border-radius: 10px 10px 0 0;
  background: var(--shelf);

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
`;

const Initial = styled.div`
  display: grid;
  place-items: center;
  height: 100%;
  background: var(--line);
  color: var(--ink);
  font-family: var(--font-display);
  font-size: 2.5rem;
`;

/** 선반 앞에 붙는 이름표 띠. */
const Label = styled.div`
  padding: 10px 12px 12px;
  border-radius: 0 0 10px 10px;
  background: var(--ink);
  color: #fff;

  strong {
    display: block;
    overflow: hidden;
    font-weight: 700;
    line-height: 1.35;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  span {
    font-size: 0.8125rem;
    opacity: 0.75;
  }
`;

const CardLink = styled(Link)`
  display: block;

  &:hover ${Label} {
    background: var(--sign);
  }
`;

/** 검색 결과 위쪽의 작품 줄. 휴대폰에서는 한 줄로 두고 옆으로 민다. */
export const WorkRowList = styled.ul`
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;

  @media (max-width: 640px) {
    grid-auto-columns: 72%;
    grid-auto-flow: column;
    grid-template-columns: none;
    margin: -4px calc(-1 * var(--gutter));
    padding: 4px var(--gutter);
    overflow-x: auto;
    scroll-padding: 0 var(--gutter);
    scroll-snap-type: x proximity;
    scrollbar-width: none;

    > li {
      scroll-snap-align: start;
    }
  }
`;

const RowLink = styled(Link)`
  display: grid;
  grid-template-columns: 56px minmax(0, 1fr);
  align-items: center;
  gap: 12px;
  height: 100%;
  padding: 8px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: var(--shelf);

  &:hover {
    border-color: var(--ink);
  }

  strong {
    display: -webkit-box;
    overflow: hidden;
    font-weight: 700;
    line-height: 1.35;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  span {
    color: var(--ink-soft);
    font-size: 0.8125rem;
  }
`;

const Thumb = styled.div`
  height: 56px;
  overflow: hidden;
  border-radius: 6px;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  ${Initial} {
    font-size: 1.5rem;
  }
`;

function WorkImage({ work }: { work: WorkSummary }) {
  const [failed, setFailed] = useState(false);
  return work.imageUrl && !failed ? (
    <img src={work.imageUrl} alt="" loading="lazy" referrerPolicy="no-referrer" onError={() => setFailed(true)} />
  ) : (
    <Initial aria-hidden>{work.title.slice(0, 1)}</Initial>
  );
}

export function WorkRow({ work }: { work: WorkSummary }) {
  return (
    <li>
      <RowLink href={`/works/${work.id}`}>
        <Thumb>
          <WorkImage work={work} />
        </Thumb>
        <div>
          <strong>{work.title}</strong>
          <span>상품 {formatCount(work.productCount)}개</span>
        </div>
      </RowLink>
    </li>
  );
}

export default function WorkCard({ work }: { work: WorkSummary }) {
  return (
    <li>
      <CardLink href={`/works/${work.id}`}>
        <Cover>
          <WorkImage work={work} />
        </Cover>
        <Label>
          <strong>{work.title}</strong>
          <span>상품 {formatCount(work.productCount)}개</span>
        </Label>
      </CardLink>
    </li>
  );
}
