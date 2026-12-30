import type { captureRouterTransitionStart } from "@sentry/nextjs";
import { SENTRY_DSN, sentryOptions } from "@/lib/sentry-options";

let onTransition: typeof captureRouterTransitionStart | undefined;

// 첫 화면을 늦추지 않게 따로 받는다.
if (SENTRY_DSN) {
  void import("@sentry/nextjs").then((sentry) => {
    sentry.init(sentryOptions);
    onTransition = sentry.captureRouterTransitionStart;
  });
}

/** 화면 이동에 걸린 시간을 잰다. */
export const onRouterTransitionStart: typeof captureRouterTransitionStart = (...args) => onTransition?.(...args);
