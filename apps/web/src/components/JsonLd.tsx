import { SITE_URL } from "@/lib/contact";

/** 검색 엔진이 읽는 구조화 데이터. 화면에 실제로 보이는 내용만 적는다. */
export function JsonLd({ data }: { data: object }) {
  // 상품명에 </script>가 들어 있어도 스크립트가 끝나지 않게 한다.
  return <script type="application/ld+json" dangerouslySetInnerHTML={{ __html: JSON.stringify(data).replace(/</g, "\\u003c") }} />;
}

/** 검색 결과에 주소 대신 나오는 "도감 > 작품 > 이름" */
export function Breadcrumbs({ path }: { path: { name: string; href: string }[] }) {
  return (
    <JsonLd
      data={{
        "@context": "https://schema.org",
        "@type": "BreadcrumbList",
        itemListElement: path.map(({ name, href }, i) => ({ "@type": "ListItem", position: i + 1, name, item: SITE_URL + href })),
      }}
    />
  );
}

/** 여러 쇼핑몰에서 파는 상품 한 종의 가격대. 아는 가격이 없으면 아무것도 적지 않는다. 품절된 곳은 모두 품절일 때만 넣는다. */
export function OffersLd({ name, href, offers }: { name: string; href: string; offers: { price: number | null; soldOut: boolean }[] }) {
  const soldOut = offers.every((o) => o.soldOut);
  const known = offers.filter((o) => soldOut || !o.soldOut).flatMap((o) => o.price ?? []);
  if (known.length === 0) return null;
  return (
    <JsonLd
      data={{
        "@context": "https://schema.org",
        "@type": "Product",
        name,
        url: SITE_URL + href,
        offers: {
          "@type": "AggregateOffer",
          priceCurrency: "KRW",
          lowPrice: Math.min(...known),
          highPrice: Math.max(...known),
          offerCount: known.length,
          ...(soldOut && { availability: "https://schema.org/OutOfStock" }),
        },
      }}
    />
  );
}
