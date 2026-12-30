import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { BestOffer, NendoroidHeader, OfferList, RecordPanel } from "@/components/NendoroidViews";
import { Breadcrumbs, OffersLd } from "@/components/JsonLd";
import SameWork from "@/components/SameWork";
import UsedMarketLinks from "@/components/UsedMarketLinks";
import { Main, Notice, Section, SectionHead, SectionTitle, Skeleton } from "@/components/ui";
import { getAdmin } from "@/lib/admin";
import { fetchFigure, fetchItemMonths } from "@/lib/api";
import { first } from "@/lib/format";
import { figureRecordItem } from "@/lib/record-items";
import type { FigureDetail } from "@/lib/types";
import { usedQuery } from "@/lib/used";
import { moveOfferAction } from "../actions";

export async function generateMetadata({ params }: PageProps<"/figures/[id]">): Promise<Metadata> {
  const id = Number((await params).id);
  const detail = Number.isInteger(id) && id > 0 ? await fetchFigure(id) : null;
  if (!detail) return {};
  const { name, work } = detail.figure;
  return {
    title: `${name} 피규어 최저가 비교`,
    description: `${work ? `${work.title} ` : ""}${name} 피규어를 파는 쇼핑몰의 가격과 최저가를 비교합니다.`,
    alternates: { canonical: `/figures/${id}` },
  };
}

/** 관리자만 보는 칸: 자동으로 묶은 것이 틀렸을 때 상품을 떼어내거나 다른 피규어로 옮긴다. */
async function AdminTools({ detail, status }: { detail: FigureDetail; status: "moved" | "failed" | null }) {
  if (!(await getAdmin())) return null;
  const { figure, offers } = detail;
  return (
    <Section>
      <SectionHead>
        <SectionTitle>묶음 고치기 (관리자)</SectionTitle>
      </SectionHead>
      {status && (
        <p role="status" style={{ marginBottom: 12, fontWeight: 700 }}>
          {status === "moved" ? "옮겼습니다." : "옮기지 못했습니다."}
        </p>
      )}
      <p style={{ color: "var(--ink-soft)", marginBottom: 12 }}>
        이 피규어 번호 {figure.id}. 번호를 비우면 새 피규어로 떼어냅니다.
      </p>
      <ul style={{ display: "grid", gap: 10 }}>
        {offers.map((offer) => (
          <li key={offer.id}>
            <form action={moveOfferAction} style={{ display: "flex", flexWrap: "wrap", gap: 8, alignItems: "center" }}>
              <input type="hidden" name="productId" value={offer.id} />
              <input type="hidden" name="from" value={figure.id} />
              <span style={{ flex: "1 1 280px" }}>
                {offer.source.name} · {offer.title}
              </span>
              <input
                name="figureId"
                inputMode="numeric"
                pattern="[0-9]*"
                placeholder="옮길 피규어 번호"
                aria-label={`${offer.title}을(를) 옮길 피규어 번호`}
                style={{ width: 150, height: 36, padding: "0 10px", border: "2px solid var(--line)", borderRadius: 6 }}
              />
              <button
                type="submit"
                style={{ height: 36, padding: "0 14px", border: 0, borderRadius: 6, background: "var(--ink)", color: "#fff", fontWeight: 700, cursor: "pointer" }}
              >
                옮기기 / 떼어내기
              </button>
            </form>
          </li>
        ))}
      </ul>
    </Section>
  );
}

async function FigureContent({ params, searchParams }: PageProps<"/figures/[id]">) {
  const id = Number((await params).id);
  if (!Number.isInteger(id) || id <= 0) notFound();
  const [detail, months] = await Promise.all([fetchFigure(id), fetchItemMonths([`f:${id}`])]);
  if (!detail) notFound();
  const { figure, offers } = detail;
  const query = await searchParams;
  const status = first(query.moved) ? "moved" : first(query.failed) ? "failed" : null;

  const facts: { term: string; value: React.ReactNode }[] = [];
  if (figure.work) facts.push({ term: "작품", value: <Link href={`/works/${figure.work.id}`}>{figure.work.title}</Link> });

  const offerItems = offers.map((offer) => ({
    productId: offer.id,
    title: offer.title,
    price: offer.price,
    productUrl: offer.productUrl,
    source: offer.source,
    preorder: offer.preorder,
    soldOut: offer.soldOut,
  }));

  return (
    <>
      <Breadcrumbs
        path={[
          { name: "피규어 도감", href: "/figures" },
          ...(figure.work ? [{ name: figure.work.title, href: `/works/${figure.work.id}` }] : []),
          { name: figure.name, href: `/figures/${figure.id}` },
        ]}
      />
      <OffersLd name={figure.name} href={`/figures/${figure.id}`} offers={offers} />
      <NendoroidHeader kicker={figure.kind === "NENDOROID_DOLL" ? "넨도로이드 돌" : "피규어"} name={figure.name} nameJa={null} imageUrl={figure.imageUrl} facts={facts}>
        <BestOffer offers={offerItems} />
        <div style={{ marginTop: 24 }}>
          <UsedMarketLinks query={usedQuery(figure.name)} />
        </div>
      </NendoroidHeader>
      <Section id="offers">
        <SectionHead>
          <SectionTitle>판매처</SectionTitle>
        </SectionHead>
        {offers.length > 0 ? (
          <>
            <OfferList offers={offerItems} />
            <p style={{ marginTop: 12, color: "var(--ink-soft)", fontSize: "0.875rem" }}>
              상품명으로 자동 분류해 다른 버전이 섞였을 수 있습니다.
            </p>
          </>
        ) : (
          <Notice>지금 파는 곳이 없습니다.</Notice>
        )}
      </Section>
      <Section id="record">
        <SectionHead>
          <SectionTitle>내 기록</SectionTitle>
          <Link href="/collection">내 컬렉션 보기</Link>
        </SectionHead>
        <RecordPanel
          item={figureRecordItem({
            id: figure.id,
            name: figure.name,
            imageUrl: figure.imageUrl,
            series: figure.work?.title ?? null,
          })}
          catalogMonth={months[`f:${figure.id}`]}
        />
      </Section>
      {figure.work && (
        <Suspense fallback={<Skeleton $height={280} style={{ marginTop: 64 }} />}>
          <SameWork work={figure.work} except={`f:${figure.id}`} />
        </Suspense>
      )}
      <Suspense fallback={null}>
        <AdminTools detail={detail} status={status} />
      </Suspense>
    </>
  );
}

export default function FigurePage(props: PageProps<"/figures/[id]">) {
  return (
    <Main>
      <Suspense fallback={<Skeleton $height={480} style={{ marginTop: 48 }} />}>
        <FigureContent {...props} />
      </Suspense>
    </Main>
  );
}
