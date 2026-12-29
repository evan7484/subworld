"use client";

import { useState } from "react";
import styled from "styled-components";
import { forgetBackup } from "@/lib/records-store";
import { Spinner } from "./ui";

const Details = styled.details`
  margin-top: 12px;
  font-size: 0.875rem;

  summary {
    width: fit-content;
    padding: 6px 0;
    cursor: pointer;
    text-decoration: underline;
    text-underline-offset: 3px;
  }

  p {
    margin: 4px 0 12px;
  }

  button {
    padding: 10px 16px;
    border: 1px solid var(--sign);
    border-radius: 8px;
    background: none;
    color: var(--sign);
    font: inherit;
    font-weight: 700;
    cursor: pointer;
  }
`;

export default function DeleteAccount() {
  const [pending, setPending] = useState(false);
  return (
    <Details>
      <summary>회원 탈퇴</summary>
      <p>계정과 백업한 기록을 지웁니다. 되돌릴 수 없습니다. 이 브라우저의 기록은 남습니다.</p>
      <form
        action="/auth/delete"
        method="post"
        onSubmit={() => {
          forgetBackup();
          setPending(true);
        }}
      >
        <button type="submit" disabled={pending}>
          {pending ? (
            <>
              <Spinner aria-hidden /> 지우는 중
            </>
          ) : (
            "탈퇴하기"
          )}
        </button>
      </form>
    </Details>
  );
}
