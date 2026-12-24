"use client";

import Link from "next/link";
import styled from "styled-components";
import { pageWindow } from "@/lib/paging";

const Nav = styled.nav`
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 6px;
  margin-top: 48px;
`;

const PageLink = styled(Link)<{ $active?: boolean }>`
  min-width: 40px;
  padding: 6px 12px;
  border: 2px solid ${(p) => (p.$active ? "var(--ink)" : "var(--line)")};
  border-radius: 8px;
  background: ${(p) => (p.$active ? "var(--ink)" : "var(--shelf)")};
  color: ${(p) => (p.$active ? "#fff" : "var(--ink)")};
  font-weight: 500;
  font-variant-numeric: tabular-nums;
  text-align: center;

  &:hover {
    border-color: var(--ink);
  }
`;

export default function Pagination({
  page,
  totalPages,
  hrefs,
}: {
  page: number;
  totalPages: number;
  /** 쪽 번호 → 주소. 서버에서 미리 만들어 넘긴다 (함수는 클라이언트 컴포넌트로 못 넘긴다) */
  hrefs: Record<number, string>;
}) {
  if (totalPages <= 1) return null;
  const pages = pageWindow(page, totalPages);

  return (
    <Nav aria-label="쪽 이동">
      {page > 1 && <PageLink href={hrefs[page - 1]}>이전</PageLink>}
      {pages.map((p) => (
        <PageLink key={p} href={hrefs[p]} $active={p === page} aria-current={p === page ? "page" : undefined}>
          {p}
        </PageLink>
      ))}
      {page < totalPages && <PageLink href={hrefs[page + 1]}>다음</PageLink>}
    </Nav>
  );
}
