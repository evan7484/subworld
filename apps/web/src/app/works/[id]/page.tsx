import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import ProductListing from "@/components/ProductListing";
import { Breadcrumbs } from "@/components/JsonLd";
import SameWork from "@/components/SameWork";
import TypeTabs from "@/components/TypeTabs";
import UsedMarketLinks from "@/components/UsedMarketLinks";
import Yes24Shelf from "@/components/Yes24Shelf";
import { Main, PageHead, PageMeta, PageTitle, Section, SectionHead, SectionTitle, Skeleton } from "@/components/ui";
import { fetchYes24ForWork, isYes24Enabled, yes24SearchUrl, type Yes24Item } from "@/lib/yes24";
import { fetchWork } from "@/lib/api";
import { productFiltersFrom } from "@/lib/filters";
import { first, formatCount, hrefWith, pageFrom } from "@/lib/format";
import { GENRE_LABEL, PRODUCT_TYPES, productSortFrom, typeFromSlug, typeSlug, type ProductType, nendoFilterFrom } from "@/lib/types";

export async function generateMetadata({ params }: PageProps<"/works/[id]">): Promise<Metadata> {
  const id = Number((await params).id);
  const work = Number.isInteger(id) && id > 0 ? await fetchWork(id) : null;
  if (!work) return {};
  return {
    title: `${work.title} 피규어·굿즈 모음`,
    description: `${work.title}의 피규어, 굿즈, 음반 ${formatCount(work.productCount)}개를 모아 쇼핑몰별 가격과 발매 일정을 봅니다.`,
    alternates: { canonical: `/works/${id}` },
  };
}

const SHELF_SIZE = 12;

/** 쇼핑몰 크롤링으로는 못 모으는 원작 도서·음반·영상을 YES24에서 찾아 붙인다. */
async function Yes24Sections({ title }: { title: string }) {
  const shelf = await fetchYes24ForWork(title);
  const sections: { name: string; items: Yes24Item[] }[] = [
    { name: "원작·도서", items: shelf.books },
    { name: "음반", items: shelf.music },
    { name: "블루레이·DVD", items: shelf.video },
  ].filter((section) => section.items.length > 0);

  return sections.map((section) => (
    <Section key={section.name}>
      <SectionHead>
        <SectionTitle>{section.name}</SectionTitle>
      </SectionHead>
      <Yes24Shelf items={section.items.slice(0, SHELF_SIZE)} moreHref={yes24SearchUrl(title)} />
    </Section>
  ));
}

async function WorkContent({ params, searchParams }: PageProps<"/works/[id]">) {
  const id = Number((await params).id);
  if (!Number.isInteger(id) || id <= 0) notFound();
  const work = await fetchWork(id);
  if (!work) notFound();

  const query = await searchParams;
  const type = typeFromSlug(first(query.type));
  const sort = productSortFrom(first(query.sort));
  const basePath = `/works/${work.id}`;
  const typeHrefs = Object.fromEntries(
    PRODUCT_TYPES.map((t) => [t, hrefWith(basePath, {}, { type: typeSlug(t) })]),
  ) as Record<ProductType, string>;

  return (
    <>
      <Breadcrumbs path={[{ name: "작품별", href: "/works" }, { name: work.title, href: basePath }]} />
      <PageHead>
        <PageTitle>{work.title}</PageTitle>
        <PageMeta>
          {work.genre && (
            <>
              <Link href={`/works?genre=${work.genre.toLowerCase()}`}>{GENRE_LABEL[work.genre]}</Link>
              {" · "}
            </>
          )}
          상품 {formatCount(work.productCount)}개
        </PageMeta>
        <div style={{ marginTop: 16 }}>
          <UsedMarketLinks query={work.title} />
        </div>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <TypeTabs types={work.types} active={type} hrefs={typeHrefs} allHref={basePath} />
        <ProductListing
          basePath={basePath}
          query={{ type: type && typeSlug(type) }}
          filter={{ workId: work.id, type }}
          sort={sort}
          page={pageFrom(first(query.page))}
          showWork={false}
          nendo={!type || type === "FIGURE" ? nendoFilterFrom(first(query.nendo)) : undefined}
          filters={productFiltersFrom(query)}
          empty="이 작품에는 해당 종류의 상품이 아직 없습니다."
        />
      </Section>
      <Suspense fallback={<Skeleton $height={280} style={{ marginTop: 64 }} />}>
        <SameWork work={work} />
      </Suspense>
      {isYes24Enabled() && (
        <Suspense fallback={<Skeleton $height={280} style={{ marginTop: 64 }} />}>
          <Yes24Sections title={work.title} />
        </Suspense>
      )}
    </>
  );
}

export default function WorkPage(props: PageProps<"/works/[id]">) {
  return (
    <Main>
      <Suspense fallback={<Skeleton $height={480} style={{ marginTop: 48 }} />}>
        <WorkContent {...props} />
      </Suspense>
    </Main>
  );
}
