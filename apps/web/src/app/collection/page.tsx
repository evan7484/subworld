import Link from "next/link";
import { Suspense } from "react";
import DeleteAccount from "@/components/DeleteAccount";
import { BackupBox, BackupStatus, MyCollection } from "@/components/NendoroidViews";
import { Main, PageHead, PageTitle, Section, Skeleton } from "@/components/ui";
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
        <BackupStatus />
        <DeleteAccount />
      </BackupBox>
    );
  }
  return (
    <BackupBox>
      <strong>기록은 이 브라우저에만 저장됩니다</strong>
      {enabledProviders().length > 0 && <Link href="/login?next=/collection">로그인해서 백업하기</Link>}
    </BackupBox>
  );
}

export default function CollectionPage() {
  return (
    <Main>
      <title>내 컬렉션 | 서브월드</title>
      <PageHead>
        <PageTitle>내 컬렉션</PageTitle>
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
