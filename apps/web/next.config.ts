import path from "node:path";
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
  headers: async () => [{ source: "/:path*", headers: [{ key: "Referrer-Policy", value: "strict-origin" }] }],
  compiler: {
    styledComponents: true,
  },
};

export default nextConfig;
