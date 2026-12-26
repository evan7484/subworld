"use client";

import logo from "@/assets/logo.png";
import Form from "next/form";
import Link from "next/link";
import styled from "styled-components";
import { TYPE_LABEL, typeSlug, type ProductType } from "@/lib/types";

const NAV_TYPES: ProductType[] = ["FIGURE", "GOODS", "CD", "LP"];

const Bar = styled.header`
  position: sticky;
  top: 0;
  z-index: 10;
  background: var(--ink);
  color: #fff;
`;

const Inner = styled.div`
  display: flex;
  align-items: center;
  gap: 8px 28px;
  width: min(100%, var(--page-width));
  margin: 0 auto;
  padding: 10px var(--gutter);

  @media (max-width: 720px) {
    flex-wrap: wrap;
  }
`;

const Logo = styled(Link)`
  display: flex;
  flex: none;
  align-items: center;
  gap: 8px;
  font-family: var(--font-display);
  font-size: 1.375rem;
  line-height: 1;
  letter-spacing: 0.01em;

  img {
    display: block;
    width: 32px;
    height: 32px;
  }
`;

const Nav = styled.nav`
  display: flex;
  gap: 4px;
  font-size: 0.9375rem;
  font-weight: 500;

  a {
    padding: 8px 10px;
    border-radius: 6px;
    white-space: nowrap;
  }

  a:hover {
    background: rgba(255, 255, 255, 0.14);
  }

  @media (max-width: 720px) {
    order: 3;
    width: 100%;
    margin: 0 -10px;
    overflow-x: auto;
  }
`;

const Search = styled(Form)`
  display: flex;
  flex: 1;
  max-width: 320px;
  margin-left: auto;

  input {
    flex: 1;
    min-width: 0;
    height: 38px;
    padding: 0 12px;
    border: 0;
    border-radius: 6px 0 0 6px;
    background: #fff;
    color: var(--ink);
  }

  button {
    height: 38px;
    padding: 0 14px;
    border: 0;
    border-radius: 0 6px 6px 0;
    background: var(--sign);
    color: #fff;
    font-weight: 700;
    cursor: pointer;
  }
`;

export default function SiteHeader({ account }: { account?: React.ReactNode }) {
  return (
    <Bar>
      <Inner>
        <Logo href="/">
          <img src={logo.src} alt="" width={32} height={32} />
          서브월드
        </Logo>
        <Nav aria-label="주요 메뉴">
          <Link href="/works">작품별</Link>
          {NAV_TYPES.map((type) => (
            <Link key={type} href={`/types/${typeSlug(type)}`}>
              {TYPE_LABEL[type]}
            </Link>
          ))}
          <Link href="/figures">피규어 도감</Link>
          <Link href="/nendoroids">넨도 도감</Link>
          <Link href="/releases">발매 일정</Link>
          <Link href="/deals">가격 인하</Link>
        </Nav>
        <Search action="/search" role="search">
          <input type="search" name="q" placeholder="작품명, 상품명" aria-label="검색어" required />
          <button type="submit">검색</button>
        </Search>
        {account}
      </Inner>
    </Bar>
  );
}
