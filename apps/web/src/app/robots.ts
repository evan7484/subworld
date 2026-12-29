import type { MetadataRoute } from "next";
import { SITE_URL } from "@/lib/contact";

/**
 * 작품과 도감은 보여주고 나머지는 읽지 않게 한다. 상품 상세와 필터를 건 목록까지 열면 수십만 화면이라
 * 검색 로봇이 API와 DB의 무료 한도를 다 쓴다.
 */
const PRIVATE = ["/admin", "/auth/", "/collection", "/feedback", "/login", "/products/", "/push/", "/search", "/shelf", "/suggest", "/*?*"];

/** 검색 결과로 손님을 보내지 않고 내용만 모아 가는 로봇. */
const COLLECTORS = [
  "GPTBot", "CCBot", "ClaudeBot", "anthropic-ai", "Google-Extended", "Applebot-Extended", "Bytespider", "Amazonbot",
  "meta-externalagent", "cohere-ai", "Diffbot", "AhrefsBot", "SemrushBot", "MJ12bot", "DotBot", "DataForSeoBot", "PetalBot",
];

export default function robots(): MetadataRoute.Robots {
  return {
    rules: [
      // 스크립트와 스타일 주소에는 ?가 붙기도 한다.
      { userAgent: "*", allow: ["/", "/_next/"], disallow: PRIVATE },
      { userAgent: COLLECTORS, disallow: "/" },
    ],
    sitemap: `${SITE_URL}/sitemap.xml`,
  };
}
