"use client";

import { useActionState, useId, useSyncExternalStore } from "react";
import styled from "styled-components";
import { reportProductAction, sendFeedbackAction } from "@/app/feedback/actions";
import { MAX_MESSAGE, REASON_LABEL } from "@/lib/feedback";
import { Spinner } from "./ui";

const Form = styled.form`
  display: grid;
  gap: 16px;
  max-width: 560px;

  fieldset {
    display: grid;
    margin: 0;
    padding: 0;
    border: 0;
  }

  legend {
    padding: 0;
    margin-bottom: 4px;
    color: var(--ink-soft);
    font-size: 0.875rem;
  }

  fieldset label {
    display: flex;
    align-items: center;
    gap: 10px;
    min-height: 40px;
    cursor: pointer;
  }

  input[type="radio"] {
    flex: none;
    width: 18px;
    height: 18px;
    margin: 0;
    accent-color: var(--ink);
  }

  textarea {
    display: block;
    width: 100%;
    min-height: 140px;
    margin-top: 4px;
    padding: 10px 12px;
    border: 2px solid var(--line);
    border-radius: 8px;
    background: #fff;
    color: var(--ink);
    font: inherit;
    font-size: 1rem;
    resize: vertical;
  }

  textarea:focus-visible {
    border-color: var(--ink);
    outline: 0;
  }

  > label {
    color: var(--ink-soft);
    font-size: 0.875rem;
  }

  small {
    color: var(--ink-soft);
    font-size: 0.8125rem;
  }

  button {
    justify-self: start;
    min-width: 120px;
    height: 44px;
    padding: 0 24px;
    border: 0;
    border-radius: 8px;
    background: var(--ink);
    color: #fff;
    font-weight: 700;
    cursor: pointer;
  }

  button:disabled {
    opacity: 0.6;
    cursor: default;
  }
`;

/** 자동 프로그램만 채우는 칸. */
const Trap = styled.input`
  position: absolute;
  left: -9999px;
`;

const Result = styled.p<{ $ok: boolean }>`
  color: ${(p) => (p.$ok ? "var(--ink)" : "var(--sign)")};
  font-weight: 500;
`;

const Report = styled.details`
  margin-top: 20px;
  font-size: 0.9375rem;

  summary {
    width: fit-content;
    padding: 8px 0;
    color: var(--ink-soft);
    font-size: 0.875rem;
    text-decoration: underline;
    text-underline-offset: 3px;
    cursor: pointer;
  }

  > div {
    margin-top: 8px;
    padding: 16px;
    border: 1px solid var(--line);
    border-radius: 12px;
    background: var(--shelf);
  }

  textarea {
    min-height: 72px;
  }
`;

function Submit({ pending, children }: { pending: boolean; children: React.ReactNode }) {
  return (
    <button type="submit" disabled={pending}>
      {pending ? (
        <>
          <Spinner aria-hidden /> 보내는 중
        </>
      ) : (
        children
      )}
    </button>
  );
}

const FROM_KEY = "subworld:feedback-from";

/** 푸터의 제보 링크를 누를 때 보던 화면을 적어 둔다. */
export function rememberPage() {
  try {
    window.sessionStorage.setItem(FROM_KEY, window.location.pathname + window.location.search);
  } catch {}
}

function readPage(): string {
  try {
    return window.sessionStorage.getItem(FROM_KEY) ?? "";
  } catch {
    return "";
  }
}

const never = () => () => {};

/** 버그 제보와 건의. */
export function FeedbackForm() {
  const [state, action, pending] = useActionState(sendFeedbackAction, null);
  const page = useSyncExternalStore(never, readPage, () => "");
  if (state?.ok) return <Result $ok>{state.message}</Result>;
  return (
    <Form action={action}>
      <fieldset>
        <legend>종류</legend>
        <label>
          <input type="radio" name="kind" value="BUG" defaultChecked /> 버그 제보
        </label>
        <label>
          <input type="radio" name="kind" value="SUGGESTION" /> 건의
        </label>
      </fieldset>
      <label>
        내용
        <textarea name="message" required maxLength={MAX_MESSAGE} placeholder="무엇을 했을 때 어떻게 됐는지 적어 주시면 빨리 고칠 수 있습니다." />
      </label>
      <input type="hidden" name="page" value={page} />
      <Trap name="website" tabIndex={-1} autoComplete="off" aria-hidden />
      <small>
        {page && `보던 화면(${decodeSafely(page)})도 함께 보냅니다. `}버그 제보에는 브라우저 종류와 버전이 함께 갑니다. 답장은 드리지
        못하니 연락처 같은 개인정보는 적지 마세요.
      </small>
      <Submit pending={pending}>보내기</Submit>
      {state && (
        <Result $ok={false} role="alert">
          {state.message}
        </Result>
      )}
    </Form>
  );
}

function decodeSafely(path: string): string {
  try {
    return decodeURIComponent(path);
  } catch {
    return path;
  }
}

/** 상품 상세의 신고. */
export function ReportProduct({ productId }: { productId: number }) {
  const [state, action, pending] = useActionState(reportProductAction, null);
  const title = useId();
  return (
    <Report>
      <summary id={title}>상품 정보가 이상해요</summary>
      <div>
        {state?.ok ? (
          <Result $ok role="status">
            {state.message}
          </Result>
        ) : (
          <Form action={action} aria-labelledby={title}>
            <input type="hidden" name="productId" value={productId} />
            <fieldset>
              <legend>무엇이 이상한가요?</legend>
              {Object.entries(REASON_LABEL).map(([value, label]) => (
                <label key={value}>
                  <input type="radio" name="reason" value={value} required /> {label}
                </label>
              ))}
            </fieldset>
            <label>
              자세한 내용 (그 밖의 문제일 때만 꼭 적어 주세요)
              <textarea name="message" maxLength={MAX_MESSAGE} />
            </label>
            <Trap name="website" tabIndex={-1} autoComplete="off" aria-hidden />
            <Submit pending={pending}>신고하기</Submit>
            {state && (
              <Result $ok={false} role="alert">
                {state.message}
              </Result>
            )}
          </Form>
        )}
      </div>
    </Report>
  );
}
