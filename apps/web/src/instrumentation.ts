import type { Instrumentation } from "next";
import { SENTRY_DSN, sentryOptions } from "@/lib/sentry-options";

export async function register() {
  if (SENTRY_DSN && process.env.NEXT_RUNTIME === "nodejs") {
    // 우리 API에만 이어 붙인다. 다른 회사 서버에는 추적 번호를 보내지 않는다.
    const tracePropagationTargets = process.env.API_BASE_URL ? [process.env.API_BASE_URL] : [];
    (await import("@sentry/nextjs")).init({ ...sentryOptions, tracePropagationTargets });
  }
}

/** 화면을 그리거나 요청을 처리하다 난 오류. */
export const onRequestError: Instrumentation.onRequestError = async (...args) => {
  if (SENTRY_DSN) (await import("@sentry/nextjs")).captureRequestError(...args);
};
