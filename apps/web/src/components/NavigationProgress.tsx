"use client";

import { usePathname, useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import styled, { keyframes } from "styled-components";
import { Spinner } from "./ui";

const grow = keyframes`
  0% { transform: scaleX(0); }
  30% { transform: scaleX(0.55); }
  100% { transform: scaleX(0.92); }
`;

const Bar = styled.div`
  position: fixed;
  z-index: 100;
  top: 0;
  left: 0;
  width: 100%;
  height: 3px;
  background: linear-gradient(90deg, #ff1d8e, #8a2be2 50%, #19d3f3);
  transform-origin: left;
  /* 금방 끝나는 이동에는 깜빡이지 않게 조금 기다렸다가 나타난다 */
  animation: ${grow} 8s cubic-bezier(0.1, 0.7, 0.2, 1) 0.15s both;
  pointer-events: none;

  @media (prefers-reduced-motion: reduce) {
    animation: none;
    transform: scaleX(0.6);
  }
`;

const show = keyframes`
  from { opacity: 0; }
  to { opacity: 1; }
`;

const Badge = styled.div`
  position: fixed;
  z-index: 100;
  top: 50%;
  left: 50%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 20px 12px 16px;
  border-radius: 999px;
  background: var(--shelf);
  box-shadow: 0 6px 28px rgba(23, 26, 58, 0.22);
  font-size: 0.9375rem;
  font-weight: 700;
  white-space: nowrap;
  transform: translate(-50%, -50%);
  animation: ${show} 0.15s ease-out 0.3s both;
  pointer-events: none;
`;

/**
 * 페이지 이동 표시: 맨 위 줄과 가운데 스피너. 같은 화면 안의 이동이면 목록([data-results])도 흐리게 한다(GlobalStyle). 같은 화면에서 쪽·정렬·검색어만 바뀔 때는 이전 내용이 그대로 남아
 * 눌렸는지 알 수 없으므로, 링크나 검색·필터 폼을 누른 순간부터 주소가 바뀔 때까지 보여준다.
 */
export default function NavigationProgress() {
  const location = `${usePathname()}?${useSearchParams()}`;
  // 이동을 시작했을 때의 주소. 지금 주소와 달라지면 이동이 끝난 것이다.
  const [startedAt, setStartedAt] = useState<string | null>(null);
  const active = startedAt !== null && startedAt === location;

  useEffect(() => {
    const here = () => `${window.location.pathname}?${new URLSearchParams(window.location.search)}`;

    const start = (nextPath: string) => {
      document.documentElement.toggleAttribute("data-refreshing", nextPath === window.location.pathname);
      setStartedAt(here());
    };

    const onClick = (event: MouseEvent) => {
      if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
      const anchor = (event.target as Element | null)?.closest?.("a");
      if (!anchor || anchor.target === "_blank" || anchor.hasAttribute("download")) return;
      const url = new URL(anchor.href, window.location.href);
      if (url.origin !== window.location.origin) return;
      // 로그인처럼 페이지를 통째로 바꾸는 이동은 브라우저가 알아서 표시한다.
      if (url.pathname.startsWith("/auth/")) return;
      if (`${url.pathname}?${url.searchParams}` === here()) return;
      start(url.pathname);
    };
    const onSubmit = (event: SubmitEvent) => {
      const form = event.target as HTMLFormElement;
      const action = form.getAttribute("action");
      // 주소로 이동하는 폼만 본다. 저장 폼(서버 액션)과 POST는 이동이 아니다.
      if (form.method !== "get" || !action?.startsWith("/")) return;
      const query = new URLSearchParams([...new FormData(form)].map(([name, value]) => [name, String(value)]));
      if (`${action}?${query}` !== here()) start(action);
    };

    // 캡처 단계에서 듣는다: Link가 기본 동작을 막기 전에 봐야 한다.
    document.addEventListener("click", onClick, true);
    document.addEventListener("submit", onSubmit, true);
    return () => {
      document.removeEventListener("click", onClick, true);
      document.removeEventListener("submit", onSubmit, true);
    };
  }, []);

  // 이동이 실패하거나 같은 주소로 끝나도 줄이 남지 않게 한다.
  useEffect(() => {
    if (startedAt === null) return;
    const timer = window.setTimeout(() => setStartedAt(null), 12_000);
    return () => window.clearTimeout(timer);
  }, [startedAt]);

  useEffect(() => {
    if (!active) document.documentElement.removeAttribute("data-refreshing");
  }, [active]);

  if (!active) return null;
  return (
    <>
      <Bar role="progressbar" aria-label="페이지를 불러오는 중" />
      <Badge aria-hidden>
        <Spinner /> 불러오는 중
      </Badge>
    </>
  );
}
