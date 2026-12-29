import type { Instrumentation } from "next";
import { SENTRY_DSN, sentryOptions } from "@/lib/sentry-options";

export async function register() {
  if (SENTRY_DSN && process.env.NEXT_RUNTIME === "nodejs") (await import("@sentry/nextjs")).init(sentryOptions);
}

/** 화면을 그리거나 요청을 처리하다 난 오류. */
export const onRequestError: Instrumentation.onRequestError = async (...args) => {
  if (SENTRY_DSN) (await import("@sentry/nextjs")).captureRequestError(...args);
};
