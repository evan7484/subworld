import type { Breadcrumb, ErrorEvent } from "@sentry/nextjs";
import { SITE_URL } from "./contact";

/** 브라우저에도 들어가는 공개 값이다. 없으면 아무것도 모으지 않는다. */
export const SENTRY_DSN = process.env.NEXT_PUBLIC_SENTRY_DSN;

const isOurs = (url: string) =>
  [process.env.API_BASE_URL, SITE_URL, typeof window === "undefined" ? undefined : window.location.origin].some((own) => own && url.startsWith(own));

/**
 * 글 속의 주소에서 새면 안 되는 부분을 뗀다. 검색어와 진열장 이름은 ? 뒤에 있고,
 * 디스코드 웹훅이나 푸시 구독처럼 경로가 곧 비밀인 주소도 있어 다른 회사 주소는 도메인만 남긴다.
 */
const cleanText = (text: string) =>
  text
    .replace(/https?:\/\/[^\s"'<>)]+/g, (url) => (isOurs(url) || !URL.canParse(url) ? url : new URL(url).origin))
    .replace(/\?[^\s"'<>)]*/g, "");

function cleanValues(values: Record<string, unknown> | undefined) {
  const full = values?.["url.full"] ?? values?.["http.url"] ?? values?.url;
  if (typeof full === "string" && /^https?:/.test(full) && !isOurs(full)) {
    for (const key of ["url.path", "http.target", "http.route"]) delete values![key];
  }
  for (const [key, value] of Object.entries(values ?? {})) {
    if (/query|fragment/i.test(key)) delete values![key];
    else if (typeof value === "string") values![key] = cleanText(value);
  }
}

function cleanError(event: ErrorEvent): ErrorEvent {
  if (event.request) {
    const { url, method } = event.request;
    event.request = { url: url && cleanText(url), method };
  }
  delete event.user;
  if (event.transaction) event.transaction = cleanText(event.transaction);
  for (const exception of event.exception?.values ?? []) {
    if (exception.value) exception.value = cleanText(exception.value);
  }
  event.breadcrumbs?.forEach((crumb: Breadcrumb) => {
    if (crumb.message) crumb.message = cleanText(crumb.message);
    cleanValues(crumb.data);
  });
  return event;
}

/**
 * 오류와, 열 번에 한 번꼴로 화면이 뜨는 데 걸린 시간을 모은다. 이 SDK는 따로 막지 않으면
 * 쿠키, IP, 요청 본문까지 모두 보내므로 하나씩 끈다. 화면 녹화와 로그는 쓰지 않는다.
 */
export const sentryOptions = {
  dsn: SENTRY_DSN,
  environment: process.env.NEXT_PUBLIC_VERCEL_ENV ?? process.env.VERCEL_ENV ?? "development",
  release: process.env.NEXT_PUBLIC_VERCEL_GIT_COMMIT_SHA ?? process.env.VERCEL_GIT_COMMIT_SHA,
  tracesSampleRate: process.env.NODE_ENV === "development" ? 1 : 0.1,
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
  beforeSend: cleanError,
  beforeSendSpan: <S extends { name: string; attributes: Record<string, unknown> }>(span: S): S => {
    span.name = cleanText(span.name);
    cleanValues(span.attributes);
    return span;
  },
};
