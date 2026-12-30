import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { editGenderAction, editKoreanAction } from "@/app/admin/nendoroids/actions";
import { BestOffer, GenderEditList, KoreanEditList, NendoroidHeader, OfferList, RecordPanel } from "@/components/NendoroidViews";
import { Breadcrumbs, OffersLd } from "@/components/JsonLd";
import SameWork from "@/components/SameWork";
import UsedMarketLinks from "@/components/UsedMarketLinks";
import { Main, Notice, Section, SectionHead, SectionTitle, Skeleton } from "@/components/ui";
import { getAdminViewer } from "@/lib/admin";
import { fetchNendoroid, fetchItemMonths } from "@/lib/api";
import { formatMonth, formatYen, nendoroidNumberLabel } from "@/lib/format";
import { nendoroidRecordItem } from "@/lib/record-items";
import { GENDER_LABEL } from "@/lib/types";

export async function generateMetadata({ params }: PageProps<"/nendoroids/[number]">): Promise<Metadata> {
  const number = decodeURIComponent((await params).number).toLowerCase();
  const detail = /^[0-9a-z-]{1,10}$/.test(number) ? await fetchNendoroid(number) : null;
  if (!detail) return {};
  const n = detail.nendoroid;
  const name = `넨도로이드 ${nendoroidNumberLabel(n.number)} ${n.name}`;
  return {
    // 파는 곳이 없으면 최저가도 없다.
    title: detail.offers.length > 0 ? `${name} 최저가 비교` : name,
    description: `${name}${n.series ? ` (${n.series})` : ""}의 ${detail.offers.length > 0 ? "국내 판매처별 가격과 최저가, " : ""}발매 정보를 봅니다.`,
    alternates: { canonical: `/nendoroids/${n.number}` },
  };
}

async function NendoroidContent({ params }: Pick<PageProps<"/nendoroids/[number]">, "params">) {
  const number = decodeURIComponent((await params).number).toLowerCase();
  if (!/^[0-9a-z-]{1,10}$/.test(number)) notFound();
  const [detail, months] = await Promise.all([fetchNendoroid(number), fetchItemMonths([`n:${number}`])]);
  if (!detail) notFound();
  const n = detail.nendoroid;
  const label = nendoroidNumberLabel(n.number);

  const facts: { term: string; value: React.ReactNode }[] = [];
  if (n.series) {
    facts.push({
      term: "작품",
      value: n.work ? <Link href={`/works/${n.work.id}`}>{n.series}</Link> : <span lang={detail.seriesKo ? undefined : "ja"}>{n.series}</span>,
    });
  }
  if (n.gender) facts.push({ term: "성별", value: GENDER_LABEL[n.gender] + (n.genderGuessed ? " (추정)" : "") });
  if (n.priceYen !== null) facts.push({ term: "일본 정가", value: formatYen(n.priceYen) });
  if (n.releaseMonth) facts.push({ term: "첫 발매", value: formatMonth(n.releaseMonth) });
  if (months[`n:${n.number}`]) facts.push({ term: "발매 예정", value: formatMonth(months[`n:${n.number}`]) });
  if (detail.rerelease) facts.push({ term: "재판", value: <span lang="ja">{detail.rerelease}</span> });
  if (detail.sculptor) facts.push({ term: "원형", value: <span lang="ja">{detail.sculptor}</span> });
  facts.push({
    term: "공식 페이지",
    value: (
      <a href={detail.officialUrl} target="_blank" rel="noopener noreferrer nofollow">
        굿스마일컴퍼니 ↗
      </a>
    ),
  });

  return (
    <>
      <Breadcrumbs
        path={[
          { name: "넨도로이드 도감", href: "/nendoroids" },
          ...(n.work ? [{ name: n.work.title, href: `/works/${n.work.id}` }] : []),
          { name: `${label} ${n.name}`, href: `/nendoroids/${n.number}` },
        ]}
      />
      <OffersLd name={`넨도로이드 ${label} ${n.name}`} href={`/nendoroids/${n.number}`} prices={detail.offers.map((o) => o.price)} />
      <NendoroidHeader numberLabel={label} name={n.name} nameJa={n.nameKo ? n.nameJa : null} imageUrl={n.imageUrl} facts={facts}>
        <BestOffer offers={detail.offers} />
        <div style={{ marginTop: 24 }}>
          <UsedMarketLinks query={`넨도로이드 ${n.nameKo ?? n.number}`} />
        </div>
      </NendoroidHeader>
      <Section id="offers">
        <SectionHead>
          <SectionTitle>국내 판매처</SectionTitle>
        </SectionHead>
        {detail.offers.length > 0 ? (
          <OfferList offers={detail.offers} />
        ) : (
          <Notice>지금 파는 곳이 없습니다.</Notice>
        )}
      </Section>
      <Section id="record">
        <SectionHead>
          <SectionTitle>내 기록</SectionTitle>
          <Link href="/collection">내 컬렉션 보기</Link>
        </SectionHead>
        <RecordPanel item={nendoroidRecordItem(n)} catalogMonth={months[`n:${n.number}`]} />
      </Section>
      {n.work && (
        <Suspense fallback={<Skeleton $height={280} style={{ marginTop: 64 }} />}>
          <SameWork work={n.work} except={`n:${n.number}`} />
        </Suspense>
      )}
    </>
  );
}

/** 관리자에게만: 이 넨도로이드의 이름·작품명·성별을 바로 고친다. */
async function AdminEdit({ params }: Pick<PageProps<"/nendoroids/[number]">, "params">) {
  const number = decodeURIComponent((await params).number).toLowerCase();
  if (!(await getAdminViewer()) || !/^[0-9a-z-]{1,10}$/.test(number)) return null;
  const detail = await fetchNendoroid(number);
  if (!detail) return null;
  const n = detail.nendoroid;
  const back = `/nendoroids/${n.number}`;
  return (
    <Section>
      <SectionHead>
        <SectionTitle>고치기 (관리자)</SectionTitle>
        <Link href="/admin">관리자 화면</Link>
      </SectionHead>
      <KoreanEditList key={`${n.nameKo}:${n.series}`} items={[n]} back={back} save={editKoreanAction} />
      <GenderEditList items={[n]} back={back} save={editGenderAction} />
    </Section>
  );
}

export default function NendoroidPage({ params }: PageProps<"/nendoroids/[number]">) {
  return (
    <Main>
      <Suspense fallback={<Skeleton $height={480} style={{ marginTop: 48 }} />}>
        <NendoroidContent params={params} />
      </Suspense>
      <Suspense fallback={null}>
        <AdminEdit params={params} />
      </Suspense>
    </Main>
  );
}
