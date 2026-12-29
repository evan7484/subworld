import { SENTRY_DSN, sentryOptions } from "@/lib/sentry-options";

// 첫 화면을 늦추지 않게 따로 받는다.
if (SENTRY_DSN) void import("@sentry/nextjs").then(({ init }) => init(sentryOptions));
