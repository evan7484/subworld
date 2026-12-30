import type { Metadata } from "next";
import { io } from "next/cache";
import { Suspense } from "react";
import Hero from "@/components/Hero";
import ProductCard from "@/components/ProductCard";
import TypeTabs from "@/components/TypeTabs";
import WorkCard from "@/components/WorkCard";
import { JsonLd } from "@/components/JsonLd";
import { SITE_URL } from "@/lib/contact";
import { Main, MoreLink, Notice, ProductShelf, Section, SectionHead, SectionTitle, Skeleton, WorkGrid } from "@/components/ui";
import { fetchProducts, fetchReleaseMonths, fetchTypes, fetchWorks } from "@/lib/api";
import { formatMonth, seoulMonth } from "@/lib/format";
import { PRODUCT_TYPES, typeSlug, type ProductItem, type ProductType } from "@/lib/types";

/** 넓은 화면에서 한 줄에 다섯 개씩 두 줄. */
const SHELF_SIZE = 10;

const TYPE_HREFS = Object.fromEntries(PRODUCT_TYPES.map((t) => [t, `/types/${typeSlug(t)}`])) as Record<
  ProductType,
  string
>;

async function TypeIndex() {
  const types = await fetchTypes();
  if (types.every((t) => t.count === 0)) return null;
  return <TypeTabs types={types} hrefs={TYPE_HREFS} />;
}

async function PopularWorks() {
  const works = await fetchWorks({ size: 12 });
  if (works.items.length === 0) {
    return (
      <Notice>
        <strong>아직 수집된 상품이 없습니다</strong>
      </Notice>
    );
  }
  return (
    <WorkGrid>
      {works.items.map((work) => (
        <WorkCard key={work.id} work={work} />
      ))}
    </WorkGrid>
  );
}

/** 이번 달(없으면 가장 가까운 달)에 발매되는 예약 상품. 가챠는 발매 일정 화면에서 따로 본다. */
async function ComingSoon() {
  // 이번 달은 요청 시점에 정해야 한다: 미리 그려 둔 화면에 지난달이 남으면 안 된다.
  await io();
  const [next] = await fetchReleaseMonths(seoulMonth(new Date()), false);
  if (!next) return null;
  const products = await fetchProducts({ releaseMonth: next.month, gacha: false, size: SHELF_SIZE });
  return (
    <ProductSection title={`${formatMonth(next.month)} 발매`} more={{ href: `/releases?month=${next.month}`, label: "발매 일정 보기" }} items={products.items} />
  );
}

async function PriceDrops() {
  const products = await fetchProducts({ dropped: true, sort: "price_changed", size: SHELF_SIZE });
  return <ProductSection title="가격 내린 상품" more={{ href: "/deals", label: "전체 보기" }} items={products.items} />;
}

async function LatestProducts() {
  const products = await fetchProducts({ size: SHELF_SIZE });
  return <ProductSection title="새로 들어온 상품" items={products.items} />;
}

/** 상품이 없으면 제목까지 그리지 않는다. */
function ProductSection({ title, more, items }: { title: string; more?: { href: string; label: string }; items: ProductItem[] }) {
  if (items.length === 0) return null;
  return (
    <Section>
      <SectionHead>
        <SectionTitle>{title}</SectionTitle>
        {more && <MoreLink href={more.href}>{more.label}</MoreLink>}
      </SectionHead>
      <ProductShelf>
        {items.map((product) => (
          <ProductCard key={product.id} product={product} />
        ))}
      </ProductShelf>
    </Section>
  );
}

export const metadata: Metadata = { alternates: { canonical: "/" } };

export default function HomePage() {
  return (
    <Main>
      <JsonLd data={{ "@context": "https://schema.org", "@type": "WebSite", name: "서브월드", alternateName: "Subworld", url: SITE_URL }} />
      <Hero />
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={44} />}>
          <TypeIndex />
        </Suspense>
      </Section>
      <Section style={{ marginTop: 48 }}>
        <SectionHead>
          <SectionTitle>작품별로 보기</SectionTitle>
          <MoreLink href="/works">전체 작품 보기</MoreLink>
        </SectionHead>
        <Suspense fallback={<Skeleton />}>
          <PopularWorks />
        </Suspense>
      </Section>
      <Suspense fallback={<Skeleton style={{ marginTop: 64 }} />}>
        <ComingSoon />
        <PriceDrops />
        <LatestProducts />
      </Suspense>
    </Main>
  );
}
