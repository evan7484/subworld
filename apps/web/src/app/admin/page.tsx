import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { AdminMenu } from "@/components/NendoroidViews";
import { Main, PageHead, PageTitle, Section, Skeleton } from "@/components/ui";
import { getAdmin } from "@/lib/admin";
import { fetchNendoroids, fetchWorks } from "@/lib/api";
import { formatCount } from "@/lib/format";

async function AdminContent({ searchParams }: Pick<PageProps<"/admin">, "searchParams">) {
  await searchParams;
  // 관리자가 아니면 화면이 있다는 것도 알리지 않는다.
  if (!(await getAdmin())) notFound();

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
    <AdminMenu>
      {menu.map((m) => (
        <li key={m.href}>
          <Link href={m.href}>
            {m.label}
            <span>{formatCount(m.count)}</span>
          </Link>
        </li>
      ))}
      <li>
        <Link href="/figures">피규어 묶음 (피규어 화면 아래에서 고치기)</Link>
      </li>
    </AdminMenu>
  );
}

export default function AdminPage({ searchParams }: PageProps<"/admin">) {
  return (
    <Main>
      <title>관리자 | 서브월드</title>
      <meta name="robots" content="noindex" />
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
