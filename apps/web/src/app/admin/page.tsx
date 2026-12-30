import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { AdminMenu } from "@/components/NendoroidViews";
import { Main, PageHead, PageTitle, Section, Skeleton } from "@/components/ui";
import { getAdmin, getAdminViewer } from "@/lib/admin";
import { fetchNendoroids, fetchWorks } from "@/lib/api";
import { SITE_URL } from "@/lib/contact";
import { fetchFeedback } from "@/lib/feedback";
import { fetchUserStats } from "@/lib/users";
import { formatCount } from "@/lib/format";

export const metadata: Metadata = {
  title: "관리자",
  robots: { index: false },
};

/** 도감을 고치는 메뉴. 피규어 묶음은 원본이 있는 서버(로컬)에서만 고칠 수 있다. */
async function EditMenu({ local }: { local: boolean }) {
  const [names, noName, genders, genres, noGenre] = await Promise.all([
    fetchNendoroids({ guessedKo: true, size: 1 }),
    fetchNendoroids({ missingKo: true, size: 1 }),
    fetchNendoroids({ guessedGender: true, size: 1 }),
    fetchWorks({ guessedGenre: true, size: 1 }),
    fetchWorks({ missingGenre: true, size: 1 }),
  ]);
  const menu = [
    { href: "/admin/nendoroids", label: "넨도로이드 번역 검토", count: names.totalItems },
    { href: "/admin/nendoroids?fill=ko", label: "넨도로이드 한글 이름 없음", count: noName.totalItems },
    { href: "/admin/nendoroids?fill=review", label: "넨도로이드 추정 성별 검토", count: genders.totalItems },
    { href: "/admin/works", label: "작품 추정 장르 검토", count: genres.totalItems },
    { href: "/admin/works?fill=missing", label: "작품 장르 없음", count: noGenre.totalItems },
  ];
  return (
    <>
      {menu.map((m) => (
        <li key={m.href}>
          <Link href={m.href}>
            {m.label}
            <span>{formatCount(m.count)}</span>
          </Link>
        </li>
      ))}
      {local && (
        <li>
          <Link href="/figures">피규어 묶음 (피규어 화면 아래에서 고치기)</Link>
        </li>
      )}
    </>
  );
}

async function AdminContent({ searchParams }: Pick<PageProps<"/admin">, "searchParams">) {
  await searchParams;
  // 관리자가 아니면 화면이 있다는 것도 알리지 않는다.
  if (!(await getAdminViewer())) notFound();

  const local = (await getAdmin()) !== null;
  return (
    <AdminMenu>
      {local ? (
        // 제보와 사용자는 공개 서버에 쌓인다. 로컬에서는 공개 사이트의 화면으로 보낸다.
        <li>
          <a href={`${SITE_URL}/admin`}>사용자, 제보와 신고 (공개 사이트에서 보기)</a>
        </li>
      ) : (
        <>
          <li>
            <Link href="/admin/users">
              사용자
              <span>{formatCount((await fetchUserStats()).total)}</span>
            </Link>
          </li>
          <li>
            <Link href="/admin/feedback">
              제보와 신고
              <span>{formatCount((await fetchFeedback(false)).totalItems)}</span>
            </Link>
          </li>
        </>
      )}
      <EditMenu local={local} />
    </AdminMenu>
  );
}

export default function AdminPage({ searchParams }: PageProps<"/admin">) {
  return (
    <Main>
      <PageHead>
        <PageTitle>관리자</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={320} />}>
          <AdminContent searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
