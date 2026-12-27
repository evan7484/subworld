"use client";

import styled from "styled-components";

const Wrap = styled.section`
  padding: clamp(28px, 5vw, 48px) 0 0;
`;

const Headline = styled.h1`
  font-family: var(--font-display);
  font-weight: 400;
  font-size: clamp(2rem, 5vw, 3rem);
  line-height: 1.15;
`;

const Lead = styled.p`
  margin-top: 8px;
  color: var(--ink-soft);
`;

/** 검색창은 바로 위 헤더에 있어서 여기에 또 두지 않는다. */
export default function Hero() {
  return (
    <Wrap>
      <Headline>애니 굿즈 모아보기</Headline>
      <Lead>여러 쇼핑몰의 피규어, 굿즈, CD, LP를 작품별로.</Lead>
    </Wrap>
  );
}
