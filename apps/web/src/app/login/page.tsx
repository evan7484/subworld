import Link from "next/link";
import { Suspense } from "react";
import { ProviderButtons } from "@/components/NendoroidViews";
import { Main, Notice, PageHead, PageMeta, PageTitle, Section, Skeleton } from "@/components/ui";
import { enabledProviders, safeNext } from "@/lib/auth";
import { first } from "@/lib/format";

const ERRORS: Record<string, string> = {
  cancelled: "로그인을 취소했습니다.",
  state: "로그인 요청이 만료됐습니다. 다시 시도해 주세요.",
  failed: "로그인하지 못했습니다. 잠시 뒤 다시 시도해 주세요.",
  delete: "탈퇴하지 못했습니다. 잠시 뒤 다시 시도해 주세요.",
  provider: "지원하지 않는 로그인 방법입니다.",
};

async function LoginContent({ searchParams }: Pick<PageProps<"/login">, "searchParams">) {
  const query = await searchParams;
  const providers = enabledProviders();
  const error = ERRORS[first(query.error) ?? ""];

  if (providers.length === 0) {
    return (
      <Notice>
        <strong>로그인이 아직 설정되지 않았습니다</strong>
      </Notice>
    );
  }
  return (
    <>
      {error && (
        <p role="alert" style={{ marginBottom: 16, color: "var(--sign)", fontWeight: 500 }}>
          {error}
        </p>
      )}
      <ProviderButtons providers={providers} next={safeNext(first(query.next))} />
    </>
  );
}

export default function LoginPage({ searchParams }: PageProps<"/login">) {
  return (
    <Main>
      <title>로그인 | 서브월드</title>
      <PageHead>
        <PageTitle>로그인</PageTitle>
        <PageMeta>
          별명만 받고 이메일은 받지 않습니다. <Link href="/privacy">개인정보처리방침</Link>
        </PageMeta>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <Suspense fallback={<Skeleton $height={120} />}>
          <LoginContent searchParams={searchParams} />
        </Suspense>
      </Section>
    </Main>
  );
}
