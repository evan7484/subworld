import { notFound } from "next/navigation";
import { Suspense } from "react";
import { KoreanEditList, NendoroidSearch } from "@/components/NendoroidViews";
import Pagination from "@/components/Pagination";
import { Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { getAdmin } from "@/lib/admin";
import { fetchNendoroids } from "@/lib/api";
import { first, formatCount, hrefWith, nendoroidNumberLabel, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { editKoreanAction } from "./actions";

async function AdminContent({ searchParams }: Pick<PageProps<"/admin/nendoroids">, "searchParams">) {
  const query = await searchParams;
  // 관리자가 아니면 화면이 있다는 것도 알리지 않는다.
  if (!(await getAdmin())) notFound();

  const q = first(query.q)?.trim() ?? "";
  const page = pageFrom(first(query.page));
  // 검색어가 있으면 이미 한글 이름이 있는 것도 고칠 수 있게 전부 보여준다.
  const result = await fetchNendoroids({ q, missingKo: q === "", sort: "number_desc", page, size: 30 });
  const current = { q: q || undefined };
  const back = hrefWith("", current, { page: page === 1 ? undefined : page });
  const saved = first(query.saved);
  const failed = first(query.failed);

  return (
    <>
      <NendoroidSearch q={q} action="/admin/nendoroids" />
      <PageMeta style={{ margin: "16px 0" }} role="status">
        {saved && `${nendoroidNumberLabel(saved)} 저장했습니다. `}
        {failed && `${nendoroidNumberLabel(failed)} 저장하지 못했습니다. 한글 이름은 비울 수 없습니다. `}
        {q ? `“${q}” ${formatCount(result.totalItems)}종` : `한글 이름이 없는 넨도로이드 ${formatCount(result.totalItems)}종`}
      </PageMeta>
      {result.totalItems === 0 ? (
        <Notice>{q ? "맞는 넨도로이드가 없습니다." : "한글 이름이 빠진 넨도로이드가 없습니다."}</Notice>
      ) : (
        <>
          <KoreanEditList items={result.items} back={back} save={editKoreanAction} />
          <Pagination
            page={result.page}
            totalPages={result.totalPages}
            hrefs={pageHrefs(result.page, result.totalPages, (p) =>
              hrefWith("/admin/nendoroids", current, { page: p === 1 ? undefined : p }),
            )}
          />
        </>
      )}
    </>
  );
}

export default function AdminNendoroidsPage({ searchParams }: PageProps<"/admin/nendoroids">) {
  return (
    <Main>
      <title>넨도로이드 한글 이름 | 서브월드</title>
      <meta name="robots" content="noindex" />
      <PageHead>
        <PageTitle>넨도로이드 한글 이름</PageTitle>
        <PageMeta>쇼핑몰 상품명에서 자동으로 찾지 못한 한글 이름을 직접 적습니다. 직접 적은 값은 자동 매칭이 덮어쓰지 않습니다.</PageMeta>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <AdminContent searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
