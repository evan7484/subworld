import type { ErrorEvent } from "@sentry/nextjs";
import { cleanUrl } from "./clean-url";

/** 브라우저에도 들어가는 공개 값이다. 없으면 오류를 모으지 않는다. */
export const SENTRY_DSN = process.env.NEXT_PUBLIC_SENTRY_DSN;

function withoutTypedText(event: ErrorEvent): ErrorEvent {
  if (event.request) {
    const { url, method } = event.request;
    event.request = { url: url && cleanUrl(url), method };
  }
  delete event.user;
  for (const crumb of event.breadcrumbs ?? []) {
    for (const key of ["url", "from", "to"]) {
      if (typeof crumb.data?.[key] === "string") crumb.data[key] = cleanUrl(crumb.data[key]);
    }
  }
  return event;
}

/**
 * 오류만 모은다. 이 SDK는 따로 막지 않으면 쿠키, IP, 요청 본문까지 모두 보내므로 하나씩 끈다.
 * 화면 녹화와 성능 측정은 쓰지 않는다.
 */
export const sentryOptions = {
  dsn: SENTRY_DSN,
  environment: process.env.NEXT_PUBLIC_VERCEL_ENV ?? process.env.VERCEL_ENV ?? "development",
  dataCollection: {
    userInfo: false,
    cookies: false,
    httpHeaders: { request: false, response: false },
    httpBodies: [],
    urlQueryParams: false,
    genAI: { inputs: false, outputs: false },
    databaseQueryData: false,
    stackFrameVariables: false,
  },
  beforeSend: withoutTypedText,
};
