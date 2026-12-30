import type { Metadata } from "next";
import Link from "next/link";
import { connection } from "next/server";
import { Suspense } from "react";
import DeleteAccount from "@/components/DeleteAccount";
import { BackupBox, BackupStatus, MyCollection } from "@/components/NendoroidViews";
import PushToggle from "@/components/PushToggle";
import { Main, PageHead, PageTitle, Section, Skeleton } from "@/components/ui";
import { fetchNendoroidSeries, fetchNendoroids } from "@/lib/api";
import { enabledProviders, getSession } from "@/lib/auth";
import { NENDOROID_GENDERS, type NendoroidGender } from "@/lib/types";

export const metadata: Metadata = {
  title: "내 컬렉션",
  robots: { index: false },
};

/** 수집률의 분모(전체 수, 작품별 수)만 서버에서 받는다. 기록 자체는 브라우저에 있다. */
async function Collection() {
  const [catalog, series, ...genders] = await Promise.all([
    fetchNendoroids({ size: 1 }),
    fetchNendoroidSeries(),
    ...NENDOROID_GENDERS.map((gender) => fetchNendoroids({ gender, size: 1 })),
  ]);
  return (
    <MyCollection
      catalogSize={catalog.totalItems}
      genderTotals={Object.fromEntries(NENDOROID_GENDERS.map((g, i) => [g, genders[i].totalItems])) as Record<NendoroidGender, number>}
      seriesTotals={Object.fromEntries(series.map((s) => [s.series, s.total]))}
    />
  );
}

/** 키를 요청 때 읽는다: 그래야 빌드 때의 환경변수로 굳지 않는다. */
async function Push() {
  await connection();
  const publicKey = process.env.VAPID_PUBLIC_KEY;
  return publicKey ? <PushToggle publicKey={publicKey} /> : null;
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
      <PageHead>
        <PageTitle>내 컬렉션</PageTitle>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={320} />}>
          <Collection />
        </Suspense>
        <Suspense fallback={null}>
          <Push />
        </Suspense>
        <Suspense fallback={null}>
          <Backup />
        </Suspense>
      </Section>
    </Main>
  );
}
