import CollectCard from "@/components/CollectCard";
import { NendoroidGrid } from "@/components/NendoroidViews";
import { MoreLink, Section, SectionHead, SectionTitle } from "@/components/ui";
import { fetchFigures, fetchNendoroids } from "@/lib/api";
import { formatCount, formatPrice, hrefWith } from "@/lib/format";
import { figureRecordItem, nendoroidRecordItem } from "@/lib/record-items";

const SHOWN = 12;

/** 한 작품의 넨도로이드와 피규어 도감. 작품 화면과 도감 상세가 서로 이어지게 한다. */
export default async function SameWork({
  work,
  except,
}: {
  work: { id: number; title: string };
  /** 지금 보고 있는 항목의 기록 키 ("n:2069") */
  except?: string;
}) {
  // 지금 보는 것을 빼고도 칸이 차게 하나 더 받는다.
  const [nendoroids, figures] = await Promise.all([
    fetchNendoroids({ workId: work.id, size: SHOWN + 1 }),
    fetchFigures({ workId: work.id, size: SHOWN + 1 }),
  ]);
  const shelves = [
    {
      name: "넨도로이드",
      path: "/nendoroids",
      total: nendoroids.totalItems,
      items: nendoroids.items.map((n) => ({ item: nendoroidRecordItem(n), note: n.releaseMonth ?? undefined })),
    },
    {
      name: "피규어",
      path: "/figures",
      total: figures.totalItems,
      items: figures.items.map((f) => ({
        item: figureRecordItem({ id: f.id, name: f.name, imageUrl: f.imageUrl, series: work.title }),
        note: f.minPrice !== null ? `${formatPrice(f.minPrice)}부터` : undefined,
      })),
    },
  ];
  return shelves.map(({ name, path, total, items }) => {
    const shown = items.filter(({ item }) => item.key !== except).slice(0, SHOWN);
    if (shown.length === 0) return null;
    return (
      <Section key={path}>
        <SectionHead>
          <SectionTitle>
            {work.title} {name}
          </SectionTitle>
          {total > SHOWN && <MoreLink href={hrefWith(path, {}, { q: work.title })}>{formatCount(total)}종 모두 보기</MoreLink>}
        </SectionHead>
        <NendoroidGrid>
          {shown.map(({ item, note }) => (
            <CollectCard key={item.key} item={item} note={note ?? ""} />
          ))}
        </NendoroidGrid>
      </Section>
    );
  });
}
