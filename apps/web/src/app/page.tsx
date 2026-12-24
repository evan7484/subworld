import { Suspense } from "react";
import Hero from "@/components/Hero";
import ProductCard from "@/components/ProductCard";
import TypeTabs from "@/components/TypeTabs";
import WorkCard from "@/components/WorkCard";
import { Main, MoreLink, Notice, ProductGrid, Section, SectionHead, SectionTitle, Skeleton, WorkGrid } from "@/components/ui";
import { fetchProducts, fetchTypes, fetchWorks } from "@/lib/api";
import { PRODUCT_TYPES, typeSlug, type ProductType } from "@/lib/types";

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
        API 서버에서 크롤링을 한 번 실행하면 작품이 여기에 채워집니다.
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

async function LatestProducts() {
  const products = await fetchProducts({ size: 12 });
  if (products.items.length === 0) return <Notice>새로 들어온 상품이 없습니다.</Notice>;
  return (
    <ProductGrid>
      {products.items.map((product) => (
        <ProductCard key={product.id} product={product} />
      ))}
    </ProductGrid>
  );
}

export default function HomePage() {
  return (
    <Main>
      <Hero />
      <Section style={{ marginTop: 32 }}>
        <Suspense fallback={<Skeleton $height={44} />}>
          <TypeIndex />
        </Suspense>
      </Section>
      <Section>
        <SectionHead>
          <SectionTitle>작품별로 보기</SectionTitle>
          <MoreLink href="/works">전체 작품 보기</MoreLink>
        </SectionHead>
        <Suspense fallback={<Skeleton />}>
          <PopularWorks />
        </Suspense>
      </Section>
      <Section>
        <SectionHead>
          <SectionTitle>새로 들어온 상품</SectionTitle>
        </SectionHead>
        <Suspense fallback={<Skeleton />}>
          <LatestProducts />
        </Suspense>
      </Section>
    </Main>
  );
}
