"use client";

import Link from "next/link";
import { useState } from "react";
import styled from "styled-components";
import QuickRecord from "./QuickRecord";
import type { RecordItem } from "@/lib/record-items";
import { useRecord } from "@/lib/records-store";
import { RECORD_COLOR, RECORD_LABEL } from "@/lib/types";

const CardLink = styled(Link)`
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
  color: var(--ink-soft);
  font-size: 0.875rem;

  img {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    border-radius: 10px;
    object-fit: cover;
    object-position: top;
  }
`;

const NoPhoto = styled.div`
  display: grid;
  place-items: center;
  height: 100%;
`;

/** 상자 번호표. */
const NumberTag = styled.span`
  position: absolute;
  left: 8px;
  bottom: 8px;
  padding: 1px 8px;
  border-radius: 6px;
  background: var(--ink);
  color: #fff;
  font-size: 0.8125rem;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
`;

const StatusTag = styled.span<{ $color: string }>`
  position: absolute;
  top: 8px;
  right: 8px;
  padding: 1px 8px;
  border-radius: 6px;
  background: ${(p) => p.$color};
  color: #fff;
  font-size: 0.75rem;
  font-weight: 700;
`;

const Name = styled.h3`
  display: -webkit-box;
  margin-top: 10px;
  overflow: hidden;
  font-size: 0.9375rem;
  font-weight: 500;
  line-height: 1.45;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
`;

const Series = styled.p`
  margin-top: 2px;
  overflow: hidden;
  color: var(--ink-soft);
  font-size: 0.8125rem;
  text-overflow: ellipsis;
  white-space: nowrap;
`;

/** 도감과 "내 컬렉션"의 카드 한 장. 이 브라우저에 기록이 있으면 상태를 표시한다. */
export default function CollectCard({
  item,
  note,
  quick = true,
}: {
  item: RecordItem;
  /** 작품명 대신 보여줄 말 (가격, 수량·구매가 등) */
  note?: string;
  /** 보유·찜 버튼을 붙일지. 이미 기록한 것만 모인 "내 컬렉션"에서는 끈다 */
  quick?: boolean;
}) {
  const [failed, setFailed] = useState(false);
  const status = useRecord(item.key)?.status;
  return (
    <li>
      <CardLink href={item.href}>
        <Photo>
          {item.imageUrl && !failed ? (
            <img src={item.imageUrl} alt="" loading="lazy" onError={() => setFailed(true)} />
          ) : (
            <NoPhoto>이미지 없음</NoPhoto>
          )}
          {item.tag && <NumberTag>{item.tag}</NumberTag>}
          {status && (!quick || status === "PREORDER") && <StatusTag $color={RECORD_COLOR[status]}>{RECORD_LABEL[status]}</StatusTag>}
        </Photo>
        <Name lang={item.ja ? "ja" : undefined}>{item.name}</Name>
        <Series>{note ?? item.series ?? ""}</Series>
      </CardLink>
      {quick && <QuickRecord item={item} />}
    </li>
  );
}
