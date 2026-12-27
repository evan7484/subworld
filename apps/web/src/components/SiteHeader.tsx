"use client";

import logo from "@/assets/logo.png";
import Form from "next/form";
import Link from "next/link";
import { useEffect, useRef } from "react";
import styled from "styled-components";
import { TYPE_LABEL, typeSlug, type ProductType } from "@/lib/types";

const NAV_TYPES: ProductType[] = ["FIGURE", "GOODS", "GACHA", "CD", "LP"];

const Bar = styled.header`
  position: sticky;
  top: 0;
  z-index: 10;
  background: var(--ink);
  color: #fff;

  /* 휴대폰에서는 내릴 때 숨기고 올릴 때 다시 보여준다. 안에 초점이 있으면 숨기지 않는다. */
  @media (max-width: 640px) {
    transition: transform 0.25s cubic-bezier(0.22, 1, 0.36, 1);

    &[data-hidden="true"]:not(:focus-within) {
      transform: translateY(-100%);
    }
  }
`;

const Inner = styled.div`
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 28px;
  width: min(100%, var(--page-width));
  margin: 0 auto;
  padding: 10px var(--gutter) 6px;

  @media (max-width: 640px) {
    flex-wrap: wrap;
    gap: 4px 8px;
    padding: 8px var(--gutter) 2px;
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

  @media (max-width: 640px) {
    span {
      position: absolute;
      width: 1px;
      height: 1px;
      overflow: hidden;
      clip-path: inset(50%);
      white-space: nowrap;
    }
  }
`;

/** 메뉴가 많아 로고·검색 아래 줄을 따로 쓴다. */
const Nav = styled.nav`
  display: flex;
  order: 3;
  width: calc(100% + 20px);
  margin: 0 -10px;
  overflow-x: auto;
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

  @media (max-width: 640px) {
    width: calc(100% + 2 * var(--gutter));
    margin: 0 calc(-1 * var(--gutter));
    padding: 0 calc(var(--gutter) - 10px);
    scrollbar-width: none;

    a {
      padding: 10px;
    }

    /* 가로로 미는 줄이라 바깥으로 그린 초점 테두리는 잘린다 */
    a:focus-visible {
      outline-color: #fff;
      outline-offset: -3px;
    }
  }
`;

/** 휴대폰에서만: 첫 줄에 자리가 없는 계정 메뉴를 메뉴 줄 끝에 둔다. */
const NavAccount = styled.div`
  display: none;

  @media (max-width: 640px) {
    display: flex;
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

  svg {
    display: none;
  }

  @media (max-width: 640px) {
    min-width: 0;
    max-width: none;
    margin-left: 4px;

    input,
    button {
      height: 40px;
    }

    button {
      display: grid;
      flex: none;
      place-items: center;
      width: 44px;
      padding: 0;
    }

    button span {
      display: none;
    }

    svg {
      display: block;
    }
  }
`;

/** 아래로 내리는 중이면 헤더에 data-hidden을 단다. 다시 그리지 않도록 DOM에 직접 적는다. */
function useHideOnScroll() {
  const ref = useRef<HTMLElement>(null);
  useEffect(() => {
    let last = window.scrollY;
    const onScroll = () => {
      const bar = ref.current;
      const y = Math.max(0, window.scrollY);
      if (!bar || Math.abs(y - last) < 8) return;
      bar.dataset.hidden = String(y > last && y > bar.offsetHeight);
      last = y;
    };
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);
  return ref;
}

export default function SiteHeader({
  account,
  navAccount,
}: {
  account?: React.ReactNode;
  /** 휴대폰에서 메뉴 줄 끝에 붙는 관리자·로그인·로그아웃 */
  navAccount?: React.ReactNode;
}) {
  const bar = useHideOnScroll();
  return (
    <Bar ref={bar}>
      <Inner>
        <Logo href="/">
          <img src={logo.src} alt="" width={32} height={32} />
          <span>서브월드</span>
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
          <NavAccount>{navAccount}</NavAccount>
        </Nav>
        <Search action="/search" role="search">
          <input type="search" name="q" placeholder="작품명, 상품명" aria-label="검색어" required />
          <button type="submit" aria-label="검색">
            <span>검색</span>
            <svg width="20" height="20" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden>
              <circle cx="8.5" cy="8.5" r="5.5" />
              <path d="m13 13 4.5 4.5" />
            </svg>
          </button>
        </Search>
        {account}
      </Inner>
    </Bar>
  );
}
