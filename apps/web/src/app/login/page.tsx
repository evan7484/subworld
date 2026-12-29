import type { Metadata } from "next";
import { Suspense } from "react";
import { LoginCard, LoginMain, ProviderButtons, ProviderPlaceholder } from "@/components/LoginCard";
import { enabledProviders, safeNext } from "@/lib/auth";
import { first } from "@/lib/format";

export const metadata: Metadata = {
  title: "로그인",
  robots: { index: false },
};

const ERRORS: Record<string, string> = {
  cancelled: "로그인을 취소했습니다.",
  state: "로그인 요청이 만료됐습니다. 다시 시도해 주세요.",
  failed: "로그인하지 못했습니다. 잠시 뒤 다시 시도해 주세요.",
  delete: "탈퇴하지 못했습니다. 잠시 뒤 다시 시도해 주세요.",
  provider: "지원하지 않는 로그인 방법입니다.",
};

async function Providers({ searchParams }: Pick<PageProps<"/login">, "searchParams">) {
  const query = await searchParams;
  return (
    <ProviderButtons
      providers={enabledProviders()}
      next={safeNext(first(query.next))}
      error={ERRORS[first(query.error) ?? ""]}
    />
  );
}

export default function LoginPage({ searchParams }: PageProps<"/login">) {
  return (
    <LoginMain>
      <LoginCard>
        <Suspense fallback={<ProviderPlaceholder />}>
          <Providers searchParams={searchParams} />
        </Suspense>
      </LoginCard>
    </LoginMain>
  );
}
