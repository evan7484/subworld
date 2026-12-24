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

export default function WorkCard({ work }: { work: WorkSummary }) {
  const [imageFailed, setImageFailed] = useState(false);

  return (
    <li>
      <CardLink href={`/works/${work.id}`}>
        <Cover>
          {work.imageUrl && !imageFailed ? (
            <img
              src={work.imageUrl}
              alt=""
              loading="lazy"
              referrerPolicy="no-referrer"
              onError={() => setImageFailed(true)}
            />
          ) : (
            <Initial aria-hidden>{work.title.slice(0, 1)}</Initial>
          )}
        </Cover>
        <Label>
          <strong>{work.title}</strong>
          <span>상품 {formatCount(work.productCount)}개</span>
        </Label>
      </CardLink>
    </li>
  );
}
