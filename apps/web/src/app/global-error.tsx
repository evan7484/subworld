"use client";

import { useEffect } from "react";
import { reportError } from "@/lib/report-error";

/** 레이아웃까지 깨졌을 때. 공통 스타일을 쓸 수 없어 최소한으로 그린다. */
export default function GlobalError({ error }: { error: unknown }) {
  useEffect(() => reportError(error), [error]);
  return (
    <html lang="ko">
      <body style={{ fontFamily: "sans-serif", padding: 32, color: "#171A3A" }}>
        <h1 style={{ fontSize: 22 }}>화면을 불러오지 못했습니다</h1>
        <button type="button" onClick={() => window.location.reload()}>
          새로고침
        </button>
      </body>
    </html>
  );
}
