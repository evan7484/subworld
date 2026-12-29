import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import FeedbackList from "@/components/FeedbackList";
import Pagination from "@/components/Pagination";
import { Chip, ChipList, Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { getAdminViewer } from "@/lib/admin";
import { fetchFeedback } from "@/lib/feedback";
import { first, formatCount, hrefWith, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { handleFeedbackAction } from "./actions";

export const metadata: Metadata = {
  title: "제보와 신고",
  robots: { index: false },
};

async function Content({ searchParams }: Pick<PageProps<"/admin/feedback">, "searchParams">) {
  const query = await searchParams;
  // 관리자가 아니면 화면이 있다는 것도 알리지 않는다.
  if (!(await getAdminViewer())) notFound();
  const done = first(query.done) === "1";
  const page = pageFrom(first(query.page));
  const result = await fetchFeedback(done, page);
  const current = { done: done ? "1" : undefined };

  return (
    <>
      <ChipList aria-label="볼 제보" style={{ margin: "0 0 16px" }}>
        <li>
          <Chip href="/admin/feedback" $active={!done} aria-current={!done ? "true" : undefined}>
            처리할 것
          </Chip>
        </li>
        <li>
          <Chip href="/admin/feedback?done=1" $active={done} aria-current={done ? "true" : undefined}>
            처리한 것
          </Chip>
        </li>
      </ChipList>
      <PageMeta style={{ margin: "16px 0" }} role="status">
        {first(query.failed) && "저장하지 못했습니다. "}
        {formatCount(result.totalItems)}건
      </PageMeta>
      {result.items.length === 0 ? (
        <Notice>{done ? "처리한 제보가 없습니다." : "처리할 제보가 없습니다."}</Notice>
      ) : (
        <>
          <FeedbackList
            items={result.items}
            back={hrefWith("", current, { page: page === 1 ? undefined : page })}
            handle={handleFeedbackAction}
          />
          <Pagination
            page={result.page}
            totalPages={result.totalPages}
            hrefs={pageHrefs(result.page, result.totalPages, (p) =>
              hrefWith("/admin/feedback", current, { page: p === 1 ? undefined : p }),
            )}
          />
        </>
      )}
    </>
  );
}

export default function AdminFeedbackPage({ searchParams }: PageProps<"/admin/feedback">) {
  return (
    <Main>
      <PageHead>
        <PageTitle>제보와 신고</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <Content searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
