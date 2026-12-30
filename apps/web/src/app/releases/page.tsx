import type { Metadata } from "next";
import { io } from "next/cache";
import { Suspense } from "react";
import MonthTabs from "@/components/MonthTabs";
import ProductListing from "@/components/ProductListing";
import Yes24Shelf from "@/components/Yes24Shelf";
import { Chip, ChipList, Main, Notice, PageHead, PageTitle, Section, SectionHead, SectionTitle, Skeleton } from "@/components/ui";
import { fetchReleaseMonths } from "@/lib/api";
import { first, formatMonth, pageFrom, seoulMonth } from "@/lib/format";
import { sortFrom } from "@/lib/types";
import { fetchYes24Releases, type Yes24Item } from "@/lib/yes24";

export const metadata: Metadata = {
  title: "발매 일정",
  description: "피규어, 애니 굿즈, 가챠, 만화 신간의 발매 일정을 달별로 보고 예약하세요.",
  alternates: { canonical: "/releases" },
};

const MAX_MONTHS = 12;

const inMonth = (month: string) => (item: Yes24Item) => item.date?.startsWith(month) ?? false;

/** "2027-01-15" → "1월 15일" */
function dayLabel(date: string): string {
  const [, m, d] = date.split("-");
  return `${Number(m)}월 ${Number(d)}일`;
}

async function ReleasesContent({ searchParams }: Pick<PageProps<"/releases">, "searchParams">) {
  const query = await searchParams;
  // 이번 달은 요청 시점에 정해야 한다: 미리 그려 둔 화면에 지난달이 남으면 안 된다.
  await io();
  const thisMonth = seoulMonth(new Date());
  const gacha = first(query.kind) === "gacha";
  const kind = gacha ? "gacha" : undefined;
  const [shopMonths, yes24] = await Promise.all([
    fetchReleaseMonths(thisMonth, gacha),
    gacha ? { figures: [], books: [] } : fetchYes24Releases(),
  ]);
  const kinds = (
    <ChipList aria-label="종류">
      <li>
        <Chip href="/releases" $active={!gacha} aria-current={gacha ? undefined : "true"}>
          피규어·굿즈
        </Chip>
      </li>
      <li>
        <Chip href="/releases?kind=gacha" $active={gacha} aria-current={gacha ? "true" : undefined}>
          가챠
        </Chip>
      </li>
    </ChipList>
  );

  // 쇼핑몰 예약 상품과 YES24 예약·신간을 월별로 따로 센다.
  const counts = new Map(shopMonths.map((m) => [m.month, { shop: m.count, yes24: 0 }]));
  for (const item of [...yes24.figures, ...yes24.books]) {
    const month = item.date!.slice(0, 7);
    if (month < thisMonth) continue;
    const count = counts.get(month) ?? { shop: 0, yes24: 0 };
    counts.set(month, { ...count, yes24: count.yes24 + 1 });
  }
  const months = [...counts]
    .map(([month, count]) => ({ month, ...count }))
    .sort((a, b) => a.month.localeCompare(b.month))
    .slice(0, MAX_MONTHS);

  if (months.length === 0) {
    return (
      <>
        {kinds}
        <Notice style={{ marginTop: 24 }}>
          <strong>잡힌 발매 일정이 없습니다</strong>
        </Notice>
      </>
    );
  }

  const requested = first(query.month);
  const { month, shop: shopCount } = months.find((m) => m.month === requested) ?? months[0];
  const figures = yes24.figures.filter(inMonth(month));
  const books = yes24.books.filter(inMonth(month));

  return (
    <>
      {kinds}
      <div style={{ marginTop: 20 }}>
        <MonthTabs months={months} active={month} kind={kind} />
      </div>
      {shopCount > 0 && (
        <Section style={{ marginTop: 40 }}>
          <SectionHead>
            <SectionTitle>{formatMonth(month)} 발매 {gacha ? "가챠" : "예약 상품"}</SectionTitle>
          </SectionHead>
          <ProductListing
            basePath="/releases"
            query={{ kind, month }}
            filter={{ releaseMonth: month, gacha }}
            sort={sortFrom(first(query.sort))}
            page={pageFrom(first(query.page))}
            empty="이 달에 발매되는 예약 상품이 없습니다."
          />
        </Section>
      )}
      {figures.length > 0 && (
        <Section style={{ marginTop: shopCount > 0 ? 64 : 40 }}>
          <SectionHead>
            <SectionTitle>YES24 예약 피규어</SectionTitle>
          </SectionHead>
          <Yes24Shelf items={figures} />
        </Section>
      )}
      {books.length > 0 && (
        <Section style={{ marginTop: shopCount > 0 || figures.length > 0 ? 64 : 40 }}>
          <SectionHead>
            <SectionTitle>만화·라이트노벨 신간</SectionTitle>
          </SectionHead>
          <Yes24Shelf items={books} notes={Object.fromEntries(books.map((b) => [b.id, dayLabel(b.date!)]))} />
        </Section>
      )}
    </>
  );
}

export default function ReleasesPage({ searchParams }: PageProps<"/releases">) {
  return (
    <Main>
      <PageHead>
        <PageTitle>발매 일정</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <ReleasesContent searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
