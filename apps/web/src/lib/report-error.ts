import { SENTRY_DSN } from "./sentry-options";

/** 오류 화면이 받은 오류를 보낸다. 오류 화면이 이미 잡은 것은 저절로 보내지지 않는다. */
export function reportError(error: unknown) {
  console.error(error);
  // digest가 붙은 것은 서버에서 난 오류다. 서버가 자세한 내용과 함께 이미 보냈다.
  if ((error as { digest?: string } | null)?.digest) return;
  if (SENTRY_DSN) void import("@sentry/nextjs").then(({ captureException }) => captureException(error));
}
