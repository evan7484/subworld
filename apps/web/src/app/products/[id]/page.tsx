import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { editWorkImageAction } from "@/app/products/actions";
import CountView from "@/components/CountView";
import { ReportProduct } from "@/components/FeedbackForms";
import PriceHistory from "@/components/PriceHistory";
import ProductSummary from "@/components/ProductSummary";
import UsedMarketLinks from "@/components/UsedMarketLinks";
import { Main, Section, SectionHead, SectionTitle, Skeleton } from "@/components/ui";
import { getAdmin } from "@/lib/admin";
import { fetchProduct, fetchWork } from "@/lib/api";
import { usedQuery } from "@/lib/used";

export async function generateMetadata({ params }: PageProps<"/products/[id]">): Promise<Metadata> {
  const id = Number((await params).id);
  const detail = Number.isInteger(id) && id > 0 ? await fetchProduct(id) : null;
  // 쇼핑몰의 상품 화면과 내용이 겹치므로 검색 결과에는 내지 않는다.
  return { title: detail?.product.title, robots: { index: false } };
}

async function ProductContent({ params }: Pick<PageProps<"/products/[id]">, "params">) {
  const id = Number((await params).id);
  if (!Number.isInteger(id) || id <= 0) notFound();
  const detail = await fetchProduct(id);
  if (!detail) notFound();
  const { product, prices, views } = detail;
  const dexHref = product.nendoroidNumber
    ? `/nendoroids/${product.nendoroidNumber}`
    : product.figureId !== null
      ? `/figures/${product.figureId}`
      : undefined;

  return (
    <>
      <CountView productId={product.id} />
      <ProductSummary product={product} dexHref={dexHref} views={views}>
        <div style={{ marginTop: 24 }}>
          <UsedMarketLinks query={usedQuery(product.title)} />
        </div>
        <ReportProduct productId={product.id} />
      </ProductSummary>
      <Section style={{ maxWidth: 720 }}>
        <SectionHead>
          <SectionTitle>가격 변동</SectionTitle>
        </SectionHead>
        <PriceHistory prices={prices} lastSeenAt={product.lastSeenAt} />
      </Section>
    </>
  );
}

/** 관리자에게만: 이 상품의 사진을 작품 카드의 대표 사진으로 정한다. */
async function AdminTools({ params }: Pick<PageProps<"/products/[id]">, "params">) {
  const id = Number((await params).id);
  if (!(await getAdmin()) || !Number.isInteger(id) || id <= 0) return null;
  const product = (await fetchProduct(id))?.product;
  if (!product?.work || !product.imageUrl) return null;
  const work = await fetchWork(product.work.id);
  if (!work) return null;
  const chosen = work.imageManual && work.imageUrl === product.imageUrl;
  return (
    <Section>
      <SectionHead>
        <SectionTitle>작품 대표 사진 (관리자)</SectionTitle>
      </SectionHead>
      <form action={editWorkImageAction} style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: 12 }}>
        <input type="hidden" name="workId" value={work.id} />
        <input type="hidden" name="productId" value={product.id} />
        <span>
          {work.title}: {chosen ? "이 사진을 쓰는 중" : work.imageManual ? "직접 고른 다른 사진을 쓰는 중" : "자동으로 고른 사진을 쓰는 중"}
        </span>
        {!chosen && (
          <button type="submit" name="mode" value="use" style={ADMIN_BUTTON}>
            이 사진으로 바꾸기
          </button>
        )}
        {work.imageManual && (
          <button type="submit" name="mode" value="auto" style={ADMIN_BUTTON}>
            자동 선택으로 되돌리기
          </button>
        )}
      </form>
    </Section>
  );
}

const ADMIN_BUTTON = {
  height: 40,
  padding: "0 16px",
  border: 0,
  borderRadius: 8,
  background: "var(--ink)",
  color: "#fff",
  fontWeight: 700,
  cursor: "pointer",
} as const;

export default function ProductPage({ params }: PageProps<"/products/[id]">) {
  return (
    <Main>
      <Suspense fallback={<Skeleton $height={480} style={{ marginTop: 48 }} />}>
        <ProductContent params={params} />
      </Suspense>
      <Suspense fallback={null}>
        <AdminTools params={params} />
      </Suspense>
    </Main>
  );
}
