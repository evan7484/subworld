import { notFound } from "next/navigation";
import { Suspense } from "react";
import ProductListing from "@/components/ProductListing";
import TypeTabs from "@/components/TypeTabs";
import { Main, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { fetchWork } from "@/lib/api";
import { first, formatCount, hrefWith, pageFrom } from "@/lib/format";
import { PRODUCT_TYPES, sortFrom, typeFromSlug, typeSlug, type ProductType } from "@/lib/types";

async function WorkContent({ params, searchParams }: PageProps<"/works/[id]">) {
  const id = Number((await params).id);
  if (!Number.isInteger(id) || id <= 0) notFound();
  const work = await fetchWork(id);
  if (!work) notFound();

  const query = await searchParams;
  const type = typeFromSlug(first(query.type));
  const sort = sortFrom(first(query.sort));
  const basePath = `/works/${work.id}`;
  const typeHrefs = Object.fromEntries(
    PRODUCT_TYPES.map((t) => [t, hrefWith(basePath, {}, { type: typeSlug(t) })]),
  ) as Record<ProductType, string>;

  return (
    <>
      <title>{`${work.title} 굿즈 모아보기 | 서브컬쳐 월드`}</title>
      <PageHead>
        <PageTitle>{work.title}</PageTitle>
        <PageMeta>여러 쇼핑몰에서 모은 상품 {formatCount(work.productCount)}개</PageMeta>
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
          empty="이 작품에는 해당 종류의 상품이 아직 없습니다."
        />
      </Section>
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
