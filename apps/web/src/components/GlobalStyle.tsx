"use client";

import { createGlobalStyle } from "styled-components";

/**
 * 디자인 토큰. 형광등 아래 진열장(차가운 흰색) 위에 남색 잉크,
 * 간판 분홍은 행동(링크·버튼)에만, 노랑은 가격표에만 쓴다.
 */
const GlobalStyle = createGlobalStyle`
  :root {
    --paper: #F1F3FA;
    --shelf: #FFFFFF;
    --ink: #171A3A;
    --ink-soft: #5B5F85;
    --line: #D5D9EC;
    --sign: #E4215F;
    --tag: #FFDD3C;

    --font-body: var(--font-plex), "Apple SD Gothic Neo", "Malgun Gothic", sans-serif;
    --font-display: var(--font-hansans), var(--font-plex), sans-serif;

    --page-width: 1180px;
    --gutter: clamp(16px, 4vw, 32px);
  }

  *, *::before, *::after { box-sizing: border-box; }

  html { -webkit-text-size-adjust: 100%; }

  body {
    margin: 0;
    background: var(--paper);
    color: var(--ink);
    font-family: var(--font-body);
    font-size: 16px;
    line-height: 1.6;
    word-break: keep-all;
    overflow-wrap: anywhere;
  }

  body:has(dialog[open]) { overflow: hidden; }

  a { color: inherit; text-decoration: none; }
  img { display: block; max-width: 100%; }
  h1, h2, h3, p { margin: 0; }
  ul, ol { margin: 0; padding: 0; list-style: none; }
  button, input { font: inherit; color: inherit; }

  /* 필터·정렬·쪽 이동으로 목록이 바뀌는 동안. NavigationProgress가 켜고 끈다. */
  [data-results] { transition: opacity 0.15s; }
  html[data-refreshing] [data-results] { opacity: 0.4; transition-delay: 0.3s; }

  :focus-visible {
    outline: 3px solid var(--sign);
    outline-offset: 2px;
  }

  @media (prefers-reduced-motion: reduce) {
    *, *::before, *::after { transition: none !important; animation: none !important; }
  }
`;

export default GlobalStyle;
