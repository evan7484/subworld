"use client";

import Link from "next/link";
import { useState } from "react";
import styled from "styled-components";
import { nendoroidNumberLabel } from "@/lib/format";
import { useRecord } from "@/lib/records-store";
import { RECORD_COLOR, RECORD_LABEL, type NendoroidItem } from "@/lib/types";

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

export default function NendoroidCard({
  nendoroid,
  note,
}: {
  nendoroid: NendoroidItem;
  /** 작품명 대신 보여줄 말 (내 기록의 수량·구매가 등) */
  note?: string;
}) {
  const [failed, setFailed] = useState(false);
  // 이 브라우저에 적어 둔 기록이 있으면 상태를 표시한다.
  const status = useRecord(nendoroid.number)?.status;
  return (
    <li>
      <CardLink href={`/nendoroids/${nendoroid.number}`}>
        <Photo>
          {nendoroid.imageUrl && !failed ? (
            <img
              src={nendoroid.imageUrl}
              alt=""
              loading="lazy"
              referrerPolicy="no-referrer"
              onError={() => setFailed(true)}
            />
          ) : (
            <NoPhoto>이미지 없음</NoPhoto>
          )}
          <NumberTag>{nendoroidNumberLabel(nendoroid.number)}</NumberTag>
          {status && <StatusTag $color={RECORD_COLOR[status]}>{RECORD_LABEL[status]}</StatusTag>}
        </Photo>
        <Name lang={nendoroid.nameKo ? undefined : "ja"}>{nendoroid.name}</Name>
        <Series>{note ?? nendoroid.series ?? ""}</Series>
      </CardLink>
    </li>
  );
}
