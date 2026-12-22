import type { Metadata } from "next";
import { Black_Han_Sans, IBM_Plex_Sans_KR } from "next/font/google";
import GlobalStyle from "@/components/GlobalStyle";
import SiteFooter from "@/components/SiteFooter";
import SiteHeader from "@/components/SiteHeader";
import StyledComponentsRegistry from "@/lib/registry";

const hanSans = Black_Han_Sans({ weight: "400", subsets: ["latin"], variable: "--font-hansans", display: "swap" });
const plex = IBM_Plex_Sans_KR({
  weight: ["400", "500", "700"],
  subsets: ["latin"],
  variable: "--font-plex",
  display: "swap",
});

export const metadata: Metadata = {
  title: { default: "서브컬쳐 월드", template: "%s | 서브컬쳐 월드" },
  description: "애니 굿즈, 피규어, CD, LP를 작품별·종류별로 모아 보고 판매하는 쇼핑몰로 바로 이동하세요.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="ko" className={`${hanSans.variable} ${plex.variable}`}>
      <body>
        <StyledComponentsRegistry>
          <GlobalStyle />
          <SiteHeader />
          {children}
          <SiteFooter />
        </StyledComponentsRegistry>
      </body>
    </html>
  );
}
