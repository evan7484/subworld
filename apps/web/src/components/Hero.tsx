"use client";

import Form from "next/form";
import styled from "styled-components";

const Wrap = styled.section`
  padding: clamp(40px, 8vw, 88px) 0 8px;
`;

const Headline = styled.h1`
  max-width: 14em;
  font-family: var(--font-display);
  font-weight: 400;
  font-size: clamp(2.5rem, 8vw, 5rem);
  line-height: 1.08;
`;

const Lead = styled.p`
  max-width: 34em;
  margin-top: 20px;
  color: var(--ink-soft);
  font-size: 1.125rem;
`;

const Search = styled(Form)`
  display: flex;
  max-width: 560px;
  margin-top: 28px;
  border: 3px solid var(--ink);
  border-radius: 10px;
  background: var(--shelf);

  input {
    flex: 1;
    min-width: 0;
    height: 56px;
    padding: 0 18px;
    border: 0;
    border-radius: 7px 0 0 7px;
    background: transparent;
    font-size: 1.0625rem;
  }

  button {
    padding: 0 26px;
    border: 0;
    border-radius: 0 6px 6px 0;
    background: var(--sign);
    color: #fff;
    font-size: 1.0625rem;
    font-weight: 700;
    cursor: pointer;
  }

  button:hover {
    background: var(--ink);
  }
`;

export default function Hero() {
  return (
    <Wrap>
      <Headline>흩어진 최애 굿즈를 한 선반에</Headline>
      <Lead>
        여러 쇼핑몰의 피규어, 굿즈, CD, LP를 작품별로 모았습니다. 마음에 드는 상품을 누르면 파는 곳으로 바로
        이동합니다.
      </Lead>
      <Search action="/search" role="search">
        <input type="search" name="q" placeholder="작품명이나 상품명으로 찾기" aria-label="검색어" required />
        <button type="submit">찾기</button>
      </Search>
    </Wrap>
  );
}
