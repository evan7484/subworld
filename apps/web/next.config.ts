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
  // 검색 엔진에 나오지 않게 한다. 정식으로 공개할 때 지운다.
  headers: async () => [
    { source: "/:path*", headers: [{ key: "X-Robots-Tag", value: "noindex, nofollow" }] },
  ],
  compiler: {
    styledComponents: true,
  },
};

export default nextConfig;
