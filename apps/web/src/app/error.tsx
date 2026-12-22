"use client";

import { useEffect } from "react";
import { Main, Notice, PageHead, PageTitle } from "@/components/ui";

export default function ErrorPage({ error, retry }: { error: unknown; retry: () => void }) {
  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <Main>
      <PageHead>
        <PageTitle>상품 정보를 불러오지 못했습니다</PageTitle>
      </PageHead>
      <Notice style={{ marginTop: 24 }}>
        <strong>상품 서버에 연결할 수 없습니다</strong>
        잠시 뒤에 다시 시도하세요.
        <br />
        <button type="button" onClick={() => retry()} style={{ marginTop: 12, textDecoration: "underline", background: "none", border: 0, cursor: "pointer" }}>
          다시 불러오기
        </button>
      </Notice>
    </Main>
  );
}
