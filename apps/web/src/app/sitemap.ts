import type { MetadataRoute } from "next";
import { cacheLife } from "next/cache";
import { connection } from "next/server";
import { fetchSitemap } from "@/lib/api";
import { SITE_URL } from "@/lib/contact";
import { PRODUCT_TYPES, typeSlug } from "@/lib/types";

/** 수집할 때만 바뀐다. 실패는 던져서 캐시에 남지 않게 한다. */
async function ids() {
  "use cache";
  cacheLife("days");
  return fetchSitemap();
}

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  await connection();
  const fixed = ["", "/works", "/figures", "/nendoroids", "/releases", "/deals", ...PRODUCT_TYPES.map((t) => `/types/${typeSlug(t)}`)];
  let found: Awaited<ReturnType<typeof fetchSitemap>> = { works: [], nendoroids: [], figures: [] };
  try {
    found = await ids();
  } catch (error) {
    console.error("사이트맵 목록 실패", error);
  }
  return [
    ...fixed,
    ...found.works.map((id) => `/works/${id}`),
    ...found.nendoroids.map((n) => `/nendoroids/${encodeURIComponent(n)}`),
    ...found.figures.map((id) => `/figures/${id}`),
  ].map((path) => ({ url: SITE_URL + path }));
}
