import Link from "next/link";
import { Suspense } from "react";
import { BackupBox, MyCollection } from "@/components/NendoroidViews";
import { Main, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { fetchNendoroidSeries, fetchNendoroids } from "@/lib/api";
import { enabledProviders, getSession } from "@/lib/auth";

/** 수집률의 분모(전체 수, 작품별 수)만 서버에서 받는다. 기록 자체는 브라우저에 있다. */
async function Collection() {
  const [catalog, series] = await Promise.all([fetchNendoroids({ size: 1 }), fetchNendoroidSeries()]);
  return (
    <MyCollection
      catalogSize={catalog.totalItems}
      seriesTotals={Object.fromEntries(series.map((s) => [s.series, s.total]))}
    />
  );
}

async function Backup() {
  const session = await getSession();
  if (session) {
    return (
      <BackupBox>
        <strong>{session.nickname ? `${session.nickname} 님 계정에 백업 중` : "계정에 백업 중"}</strong>
        기록을 고칠 때마다 계정에도 저장됩니다. 다른 기기에서 로그인하면 같은 기록을 받아 옵니다.
      </BackupBox>
    );
  }
  return (
    <BackupBox>
      <strong>기록은 이 브라우저에만 저장됩니다</strong>
      브라우저 데이터를 지우거나 기기를 바꾸면 사라집니다.
      {enabledProviders().length > 0 && (
        <>
          {" "}
          백업해 두고 싶을 때만 로그인하세요.
          <br />
          <Link href="/login?next=/nendoroids/mine">로그인해서 백업하기</Link>
        </>
      )}
    </BackupBox>
  );
}

export default function MinePage() {
  return (
    <Main>
      <title>내 넨도 | 서브월드</title>
      <PageHead>
        <PageTitle>내 넨도</PageTitle>
        <PageMeta>보유·찜·예약으로 기록한 넨도로이드와 수집 통계입니다. 로그인하지 않아도 쓸 수 있습니다.</PageMeta>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={320} />}>
          <Collection />
        </Suspense>
        <Suspense fallback={null}>
          <Backup />
        </Suspense>
      </Section>
    </Main>
  );
}
