import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import CollectCard from "@/components/CollectCard";
import { NendoroidGrid } from "@/components/NendoroidViews";
import { Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { fetchFigureBatch, fetchNendoroidBatch } from "@/lib/api";
import { figureRecordItem, nendoroidRecordItem } from "@/lib/record-items";
import { parseShelf } from "@/lib/shelf";

export const metadata: Metadata = {
  title: "진열장",
  robots: { index: false },
};

async function Shelf({ searchParams }: Pick<PageProps<"/shelf">, "searchParams">) {
  const shelf = parseShelf(await searchParams);
  const [nendoroids, figures] = await Promise.all([
    fetchNendoroidBatch(shelf.numbers),
    fetchFigureBatch(shelf.figureIds),
  ]);
  const items = [
    ...nendoroids.map(nendoroidRecordItem),
    ...figures.map((f) => figureRecordItem({ id: f.id, name: f.name, imageUrl: f.imageUrl, series: f.work?.title ?? null })),
  ];
  const what = shelf.wish ? "찜 목록" : "진열장";
  const counts = [
    nendoroids.length > 0 && `넨도로이드 ${nendoroids.length}종`,
    figures.length > 0 && `피규어 ${figures.length}종`,
  ].filter(Boolean);
  return (
    <>
      <PageHead>
        <PageTitle>{shelf.name ? `${shelf.name}의 ${what}` : what}</PageTitle>
        {counts.length > 0 && <PageMeta>{counts.join(" · ")}</PageMeta>}
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        {items.length === 0 ? (
          <Notice>
            <strong>보여줄 것이 없습니다</strong>
            <Link href="/collection">내 컬렉션 만들기</Link>
          </Notice>
        ) : (
          <NendoroidGrid>
            {items.map((item) => (
              <CollectCard key={item.key} item={item} />
            ))}
          </NendoroidGrid>
        )}
      </Section>
    </>
  );
}

export default function ShelfPage({ searchParams }: PageProps<"/shelf">) {
  return (
    <Main>
      <Suspense fallback={<Skeleton $height={480} style={{ marginTop: 48 }} />}>
        <Shelf searchParams={searchParams} />
      </Suspense>
    </Main>
  );
}
