"use client";

import Link from "next/link";
import styled from "styled-components";
import { rememberPage } from "./FeedbackForms";

const Foot = styled.footer`
  border-top: 1px solid var(--line);
  background: var(--shelf);
  color: var(--ink-soft);
  font-size: 0.875rem;

  p {
    width: min(100%, var(--page-width));
    max-width: 70ch;
    margin: 0 auto;
    padding: 28px var(--gutter) 12px;
  }

  nav {
    display: flex;
    flex-wrap: wrap;
    gap: 4px 20px;
    width: min(100%, var(--page-width));
    max-width: 70ch;
    margin: 0 auto;
    padding: 0 var(--gutter) 32px;
  }

  a {
    padding: 8px 0;
    color: var(--ink);
    text-decoration: underline;
    text-underline-offset: 3px;
  }
`;

export default function SiteFooter() {
  return (
    <Foot>
      <p>
        서브월드는 상품을 직접 팔지 않습니다. 상품 정보와 이미지는 각 쇼핑몰의 것이고, 가격과 재고는 수집한
        시점 기준이라 실제와 다를 수 있습니다. 구매는 각 쇼핑몰에서 진행하세요. 도서·음반·영상 일부는 YES24 Open API로 조회한
        정보이며 서브월드는 YES24와 제휴하거나 YES24가 운영하는 서비스가 아닙니다.
      </p>
      <nav aria-label="정책">
        <Link href="/privacy">
          <strong>개인정보처리방침</strong>
        </Link>
        <Link href="/takedown">저작권과 삭제 요청</Link>
        <Link href="/feedback" onClick={rememberPage}>
          버그 제보·건의
        </Link>
      </nav>
    </Foot>
  );
}
