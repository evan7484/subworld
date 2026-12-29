"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import styled from "styled-components";
import logo from "@/assets/logo.png";
import { Spinner } from "./ui";

/** 화면 가운데의 카드. 위아래로 헤더와 푸터가 있어 남는 높이의 가운데보다 조금 위에 둔다. */
export const LoginMain = styled.main`
  display: grid;
  justify-items: center;
  align-content: center;
  min-height: min(620px, calc(100svh - 120px));
  padding: 32px var(--gutter) 48px;
`;

const Card = styled.div`
  width: min(100%, 400px);
  padding: 36px 28px 28px;
  border: 1px solid var(--line);
  border-radius: 16px;
  background: var(--shelf);
  text-align: center;

  > img {
    margin: 0 auto 12px;
  }

  h1 {
    font-family: var(--font-display);
    font-size: 1.625rem;
    font-weight: 400;
    line-height: 1.3;
  }

  > p {
    margin-top: 6px;
    color: var(--ink-soft);
    font-size: 0.9375rem;
    text-wrap: balance;
  }
`;

const Buttons = styled.div`
  display: grid;
  gap: 10px;
  min-height: 114px;
  margin-top: 24px;
`;

/* 색과 로고는 각 회사의 로그인 버튼 규정을 따른다. */
const Provider = styled.a<{ $kakao: boolean }>`
  position: relative;
  display: grid;
  place-items: center;
  height: 52px;
  padding: 0 48px;
  border: 1px solid ${(p) => (p.$kakao ? "#FEE500" : "#747775")};
  border-radius: 12px;
  background: ${(p) => (p.$kakao ? "#FEE500" : "#FFFFFF")};
  color: ${(p) => (p.$kakao ? "rgba(0, 0, 0, 0.85)" : "#1F1F1F")};
  font-weight: 500;

  &:hover {
    filter: brightness(0.96);
  }

  > :first-child {
    position: absolute;
    left: 18px;
    top: 50%;
    transform: translateY(-50%);
  }
`;

const Loading = styled.span`
  display: grid;

  > * {
    font-size: 1rem;
  }
`;

const ErrorText = styled.p`
  && {
    margin-top: 16px;
    color: var(--sign);
    font-weight: 500;
  }
`;

const Foot = styled.div`
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 4px 20px;
  margin-top: 16px;
  color: var(--ink-soft);
  font-size: 0.875rem;

  a {
    padding: 8px 0;
    text-decoration: underline;
    text-underline-offset: 3px;
  }

  a:hover {
    color: var(--ink);
  }
`;

function KakaoSymbol() {
  return (
    <svg width="20" height="20" viewBox="0 0 24 24" aria-hidden>
      <path
        fill="#000"
        d="M12 3C6.48 3 2 6.54 2 10.9c0 2.82 1.87 5.29 4.69 6.69l-.96 3.56c-.09.32.27.57.55.39l4.2-2.79c.5.05 1 .08 1.52.08 5.52 0 10-3.54 10-7.93S17.52 3 12 3z"
      />
    </svg>
  );
}

function GoogleSymbol() {
  return (
    <svg width="20" height="20" viewBox="0 0 48 48" aria-hidden>
      <path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z" />
      <path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z" />
      <path fill="#FBBC05" d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z" />
      <path fill="#34A853" d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z" />
    </svg>
  );
}

export function LoginCard({ children }: { children: React.ReactNode }) {
  return (
    <Card>
      <img src={logo.src} alt="" width={56} height={56} />
      <h1>로그인</h1>
      <p>내 컬렉션을 백업하고 다른 기기에서도 이어 보세요.</p>
      {children}
      <Foot>
        <Link href="/collection">로그인 없이 쓰기</Link>
        <Link href="/privacy">개인정보처리방침</Link>
      </Foot>
    </Card>
  );
}

export function ProviderButtons({
  providers,
  next,
  error,
}: {
  providers: { id: string; name: string }[];
  next: string;
  error?: string;
}) {
  const [pending, setPending] = useState<string | null>(null);
  // 로그인 화면에서 뒤로 돌아오면 멈춰 있던 화면이 그대로 살아나므로 표시를 지운다.
  useEffect(() => {
    const reset = () => setPending(null);
    window.addEventListener("pageshow", reset);
    return () => window.removeEventListener("pageshow", reset);
  }, []);

  return (
    <>
      {error && <ErrorText role="alert">{error}</ErrorText>}
      {providers.length === 0 && <ErrorText>로그인이 아직 설정되지 않았습니다.</ErrorText>}
      <Buttons>
        {providers.map((p) => (
          // 라우트 핸들러로 가는 전체 이동이라 Link가 아닌 a를 쓴다.
          <Provider
            key={p.id}
            $kakao={p.id === "kakao"}
            href={`/auth/login/${p.id}?next=${encodeURIComponent(next)}`}
            onClick={() => setPending(p.id)}
          >
            {pending === p.id ? (
              <Loading aria-hidden>
                <Spinner />
              </Loading>
            ) : p.id === "kakao" ? (
              <KakaoSymbol />
            ) : (
              <GoogleSymbol />
            )}
            <span>{p.id === "kakao" ? "카카오 로그인" : "Google 계정으로 로그인"}</span>
          </Provider>
        ))}
      </Buttons>
    </>
  );
}

/** 버튼이 올 자리. 카드 높이가 바뀌지 않게 한다. */
export function ProviderPlaceholder() {
  return <Buttons aria-hidden />;
}
