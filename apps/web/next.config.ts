import path from "node:path";
import { withSentryConfig } from "@sentry/nextjs/config";
import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // Docker 이미지용: 필요한 파일만 모아 담는다. 켜면 `next start`를 쓸 수 없어 이미지를 만들 때만 켠다.
  ...(process.env.STANDALONE && {
    output: "standalone" as const,
    outputFileTracingRoot: path.join(__dirname, "../.."),
  }),
  cacheComponents: true,
  partialPrefetching: true,
  // 이전 주소를 도메인까지만 넘긴다. 검색어가 든 주소가 방문 통계나 다른 사이트로 새지 않는다.
  headers: async () => [
    {
      source: "/:path*",
      headers: [
        { key: "Referrer-Policy", value: "strict-origin" },
        // 다른 사이트가 우리 화면을 몰래 끼워 넣어 누르게 하지 못한다.
        { key: "Content-Security-Policy", value: "frame-ancestors 'none'; base-uri 'self'; object-src 'none'" },
        { key: "X-Frame-Options", value: "DENY" },
        { key: "X-Content-Type-Options", value: "nosniff" },
        { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
      ],
    },
  ],
  compiler: {
    styledComponents: true,
  },
};

// 압축된 코드의 오류 위치를 원래 파일과 줄로 보여 주도록 소스맵을 Sentry에 올린다. 브라우저용 소스맵은 올린 뒤 지운다.
// 토큰은 Vercel에만 있어 로컬과 CI의 빌드는 그대로다.
export default process.env.SENTRY_AUTH_TOKEN
  ? withSentryConfig(nextConfig, {
      org: "subworld",
      project: "subworld-web",
      authToken: process.env.SENTRY_AUTH_TOKEN,
      sourcemaps: { delete: true },
      telemetry: false,
    })
  : nextConfig;
