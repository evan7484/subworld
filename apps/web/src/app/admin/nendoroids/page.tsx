import { notFound } from "next/navigation";
import { Suspense } from "react";
import { GenderEditList, KoreanEditList, NendoroidSearch } from "@/components/NendoroidViews";
import Pagination from "@/components/Pagination";
import { Chip, ChipList, Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { getAdmin } from "@/lib/admin";
import { fetchNendoroids } from "@/lib/api";
import { first, formatCount, hrefWith, nendoroidNumberLabel, pageFrom } from "@/lib/format";
import { pageHrefs } from "@/lib/paging";
import { editGenderAction, editKoreanAction } from "./actions";

async function AdminContent({ searchParams }: Pick<PageProps<"/admin/nendoroids">, "searchParams">) {
  const query = await searchParams;
  // 관리자가 아니면 화면이 있다는 것도 알리지 않는다.
  if (!(await getAdmin())) notFound();

  const q = first(query.q)?.trim() ?? "";
  const page = pageFrom(first(query.page));
  // fill=gender: 성별이 없는 것을 적는 화면. fill=review: 추정한 성별을 확인하는 화면. 없으면 한글 이름을 적는 화면.
  const fill = first(query.fill);
  const review = fill === "review";
  const gender = fill === "gender" || review;
  // 검색어가 있으면 이미 적은 것도 고칠 수 있게 전부 보여준다.
  const result = await fetchNendoroids({
    q,
    missingKo: !gender && q === "",
    missingGender: gender && !review && q === "",
    guessedGender: review && q === "",
    sort: "number_desc",
    page,
    size: 30,
  });
  const current = { fill: review ? "review" : gender ? "gender" : undefined, q: q || undefined };
  const back = hrefWith("", current, { page: page === 1 ? undefined : page });
  const saved = first(query.saved);
  const failed = first(query.failed);
  const what = gender ? "성별" : "한글 이름";

  return (
    <>
      <ChipList aria-label="적을 항목" style={{ margin: "0 0 16px" }}>
        <li>
          <Chip href="/admin/nendoroids" $active={!gender} aria-current={!gender ? "true" : undefined}>
            한글 이름
          </Chip>
        </li>
        <li>
          <Chip
            href="/admin/nendoroids?fill=gender"
            $active={gender && !review}
            aria-current={gender && !review ? "true" : undefined}
          >
            성별 없음
          </Chip>
        </li>
        <li>
          <Chip href="/admin/nendoroids?fill=review" $active={review} aria-current={review ? "true" : undefined}>
            추정 성별 검토
          </Chip>
        </li>
      </ChipList>
      <NendoroidSearch q={q} action="/admin/nendoroids" hidden={current.fill ? { fill: current.fill } : undefined} />
      <PageMeta style={{ margin: "16px 0" }} role="status">
        {saved && `${nendoroidNumberLabel(saved)} 저장했습니다. `}
        {failed && `${nendoroidNumberLabel(failed)} 저장하지 못했습니다.${gender ? "" : " 한글 이름은 비울 수 없습니다."} `}
        {q
          ? `“${q}” ${formatCount(result.totalItems)}종`
          : review
            ? `성별을 추정으로 채운 넨도로이드 ${formatCount(result.totalItems)}종`
            : `${what}이 없는 넨도로이드 ${formatCount(result.totalItems)}종`}
      </PageMeta>
      {result.totalItems === 0 ? (
        <Notice>
          {q ? "맞는 넨도로이드가 없습니다." : review ? "검토할 추정 성별이 없습니다." : `${what}이 빠진 넨도로이드가 없습니다.`}
        </Notice>
      ) : (
        <>
          {gender ? (
            <GenderEditList items={result.items} back={back} save={editGenderAction} />
          ) : (
            <KoreanEditList items={result.items} back={back} save={editKoreanAction} />
          )}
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
      <title>넨도로이드 정보 보정 | 서브월드</title>
      <meta name="robots" content="noindex" />
      <PageHead>
        <PageTitle>넨도로이드 정보 보정</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={480} />}>
          <AdminContent searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
