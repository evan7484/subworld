import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import PriceHistory from "@/components/PriceHistory";
import ProductSummary from "@/components/ProductSummary";
import UsedMarketLinks from "@/components/UsedMarketLinks";
import { Main, Notice, Section, SectionHead, SectionTitle, Skeleton } from "@/components/ui";
import { fetchProduct } from "@/lib/api";
import { nendoroidNumberLabel } from "@/lib/format";
import { usedQuery } from "@/lib/used";

async function ProductContent({ params }: Pick<PageProps<"/products/[id]">, "params">) {
  const id = Number((await params).id);
  if (!Number.isInteger(id) || id <= 0) notFound();
  const detail = await fetchProduct(id);
  if (!detail) notFound();
  const { product, prices } = detail;

  return (
    <>
      <title>{`${product.title} 가격 변동 | 서브월드`}</title>
      <ProductSummary product={product}>
        <div style={{ marginTop: 24 }}>
          <UsedMarketLinks query={usedQuery(product.title)} />
        </div>
      </ProductSummary>
      {product.nendoroidNumber ? (
        <Notice style={{ marginTop: 32 }}>
          이 상품은 넨도로이드 {nendoroidNumberLabel(product.nendoroidNumber)}입니다.{" "}
          <Link href={`/nendoroids/${product.nendoroidNumber}`} style={{ textDecoration: "underline" }}>
            넨도 도감에서 다른 판매처를 보고 기록하기
          </Link>
        </Notice>
      ) : (
        product.figureId !== null && (
          <Notice style={{ marginTop: 32 }}>
            <Link href={`/figures/${product.figureId}`} style={{ textDecoration: "underline" }}>
              도감에서 다른 판매처를 보고 기록하기
            </Link>
          </Notice>
        )
      )}
      <Section style={{ maxWidth: 720 }}>
        <SectionHead>
          <SectionTitle>가격 변동</SectionTitle>
        </SectionHead>
        <PriceHistory prices={prices} lastSeenAt={product.lastSeenAt} />
      </Section>
    </>
  );
}

export default function ProductPage({ params }: PageProps<"/products/[id]">) {
  return (
    <Main>
      <Suspense fallback={<Skeleton $height={480} style={{ marginTop: 48 }} />}>
        <ProductContent params={params} />
      </Suspense>
    </Main>
  );
}
