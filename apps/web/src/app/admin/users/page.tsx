import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import Pagination from "@/components/Pagination";
import UserTable from "@/components/UserTable";
import { Main, PageHead, PageTitle, Section, Skeleton } from "@/components/ui";
import { getAdminViewer } from "@/lib/admin";
import { first, hrefWith, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { fetchUserStats } from "@/lib/users";

export const metadata: Metadata = {
  title: "사용자",
  robots: { index: false },
};

async function Content({ searchParams }: Pick<PageProps<"/admin/users">, "searchParams">) {
  const query = await searchParams;
  // 관리자가 아니면 화면이 있다는 것도 알리지 않는다.
  if (!(await getAdminViewer())) notFound();
  const stats = await fetchUserStats(pageFrom(first(query.page)));
  const { page, totalPages } = stats.users;
  return (
    <>
      <UserTable stats={stats} />
      <Pagination
        page={page}
        totalPages={totalPages}
        hrefs={pageHrefs(page, totalPages, (p) => hrefWith("/admin/users", {}, { page: p === 1 ? undefined : p }))}
      />
    </>
  );
}

export default function AdminUsersPage({ searchParams }: PageProps<"/admin/users">) {
  return (
    <Main>
      <PageHead>
        <PageTitle>사용자</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <Content searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
