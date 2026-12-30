import type { Metadata } from "next";
import { Black_Han_Sans, IBM_Plex_Sans_KR } from "next/font/google";
import { Suspense } from "react";
import Analytics from "@/components/Analytics";
import GlobalStyle from "@/components/GlobalStyle";
import { AccountMenu, NavAccountMenu } from "@/components/NendoroidViews";
import NavigationProgress from "@/components/NavigationProgress";
import { PushSync } from "@/components/PushToggle";
import RecordSync from "@/components/RecordSync";
import SiteFooter from "@/components/SiteFooter";
import SiteHeader from "@/components/SiteHeader";
import { getAdminViewer } from "@/lib/admin";
import { enabledProviders, getSession } from "@/lib/auth";
import { SITE_URL } from "@/lib/contact";
import StyledComponentsRegistry from "@/lib/registry";

const hanSans = Black_Han_Sans({ weight: "400", subsets: ["latin"], variable: "--font-hansans", display: "swap" });
const plex = IBM_Plex_Sans_KR({
  weight: ["400", "500", "700"],
  subsets: ["latin"],
  variable: "--font-plex",
  display: "swap",
});

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: { default: "피규어 최저가 비교, 나만의 피규어 컬렉션 만들기", template: "%s | 서브월드" },
  description: "피규어, 넨도로이드, 애니 굿즈, CD, LP를 작품별로 모아 쇼핑몰마다 다른 가격과 최저가를 비교합니다.",
  // 네이버 서치어드바이저의 소유 확인. 구글은 public/의 파일로 한다.
  verification: { other: { "naver-site-verification": "14c5bbbf92a6b0cf919b5e9d651f51ccd3efb7f6" } },
  openGraph: { siteName: "서브월드", locale: "ko_KR", type: "website" },
};

/** 기록은 로그인 없이도 쓴다. 로그인해 있을 때만 계정 백업(RecordSync)이 돈다. */
async function Account() {
  const session = await getSession();
  const admin = await getAdminViewer();
  return (
    <>
      <AccountMenu loggedIn={session !== null} canLogin={enabledProviders().length > 0} admin={admin !== null} />
      {session && <RecordSync userId={session.userId} />}
    </>
  );
}

/** 휴대폰에서 메뉴 줄 끝에 붙는 계정 메뉴. 백업(RecordSync)은 Account에서 한 번만 돈다. */
async function NavAccount() {
  const session = await getSession();
  const admin = await getAdminViewer();
  return <NavAccountMenu loggedIn={session !== null} canLogin={enabledProviders().length > 0} admin={admin !== null} />;
}

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="ko" className={`${hanSans.variable} ${plex.variable}`}>
      <body>
        <StyledComponentsRegistry>
          <GlobalStyle />
          <Suspense fallback={null}>
            <NavigationProgress />
            <Analytics />
          </Suspense>
          <SiteHeader
            account={
              <Suspense fallback={<AccountMenu loggedIn={false} canLogin={false} />}>
                <Account />
              </Suspense>
            }
            navAccount={
              <Suspense fallback={null}>
                <NavAccount />
              </Suspense>
            }
          />
          {children}
          <SiteFooter />
          <PushSync />
        </StyledComponentsRegistry>
      </body>
    </html>
  );
}
