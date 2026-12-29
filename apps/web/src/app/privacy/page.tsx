import type { Metadata } from "next";
import { AnalyticsToggle } from "@/components/Analytics";
import Prose from "@/components/Prose";
import { Main, PageHead, PageMeta, PageTitle } from "@/components/ui";
import { CONTACT } from "@/lib/contact";

export const metadata: Metadata = {
  title: "개인정보처리방침",
};

export default function PrivacyPage() {
  return (
    <Main>
      <PageHead>
        <PageTitle>개인정보처리방침</PageTitle>
        <PageMeta>2026년 12월 29일부터 적용</PageMeta>
      </PageHead>
      <Prose>
        <h2>모으는 정보와 이유</h2>
        <p>로그인하지 않으면 계정 정보를 모으지 않습니다. 이때 컬렉션 기록은 이용자의 브라우저에만 저장됩니다.</p>
        <p>로그인하면 여러 기기에서 기록을 이어 쓸 수 있도록 아래 정보를 저장합니다.</p>
        <ul>
          <li>카카오 또는 구글의 회원 식별번호, 별명(구글은 계정에 적힌 이름), 가입한 때</li>
          <li>직접 적은 컬렉션 기록: 보유·찜·예약 상태, 수량, 구매가, 구매일, 메모</li>
        </ul>
        <p>이메일, 전화번호, 생년월일은 받지 않습니다. 만 14세 미만은 로그인 기능을 쓸 수 없습니다.</p>

        <p>
          버그 제보, 건의, 상품 신고를 보내면 적은 내용과 보던 화면의 주소를 저장합니다. 버그 제보에는 브라우저 종류와 버전도
          들어갑니다. 누가 보냈는지는 저장하지 않고, 짧은 시간에 여러 번 보내는 것을 막으려고 IP 주소를 알아볼 수 없는 값으로
          바꿔 잠시 셉니다.
        </p>

        <p>
          찜 알림을 켜면 브라우저의 알림 주소와 찜·예약한 상품 목록을 저장합니다. 계정과 잇지 않고, 알림을 끄면 바로
          지웁니다. 알림은 브라우저를 만든 회사(구글, 애플, 모질라, 마이크로소프트)의 서버를 거쳐 전달되며, 내용은 암호화되어
          그 회사가 볼 수 없습니다.
        </p>

        <h2>보관 기간과 파기</h2>
        <p>
          탈퇴할 때까지 보관합니다. 내 컬렉션 화면에서 탈퇴하면 계정과 기록을 바로 지웁니다. 장애에 대비한 백업 파일은
          만든 지 30일이 지나면 지웁니다.
        </p>

        <h2>제3자 제공</h2>
        <p>이용자의 정보를 다른 곳에 제공하거나 광고에 쓰지 않습니다.</p>

        <h2>처리 위탁과 국외 이전</h2>
        <p>
          서비스를 운영하려고 아래 회사의 서버를 씁니다. 정보는 사이트를 이용할 때 암호화된 통신으로 전송되고, 위의 보관
          기간 동안 보관됩니다.
        </p>
        <table>
          <thead>
            <tr>
              <th>회사</th>
              <th>맡기는 일과 정보</th>
              <th>나라</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>
                <a href="https://neon.com/privacy-policy">Neon</a>
              </td>
              <td>계정 정보와 컬렉션 기록 보관</td>
              <td>싱가포르</td>
            </tr>
            <tr>
              <td>
                <a href="https://cloud.google.com/terms/cloud-privacy-notice">Google Cloud</a>
              </td>
              <td>계정 정보와 컬렉션 기록 처리, 접속 기록</td>
              <td>싱가포르</td>
            </tr>
            <tr>
              <td>
                <a href="https://vercel.com/legal/privacy-policy">Vercel</a>
              </td>
              <td>화면 제공과 로그인 처리, 접속 기록(IP 주소 등)</td>
              <td>싱가포르, 미국</td>
            </tr>
          </tbody>
        </table>
        <p>
          국외 이전을 원하지 않으면 로그인하지 않거나 탈퇴하면 됩니다. 로그인하지 않아도 상품을 찾고 이 브라우저에
          기록할 수 있습니다.
        </p>

        <h2>쿠키, 외부 사진, 공유 링크</h2>
        <ul>
          <li>로그인을 유지하는 쿠키를 30일 동안 씁니다. 브라우저 설정에서 지우거나 막으면 로그인이 풀립니다.</li>
          <li>
            상품 사진은 각 쇼핑몰과 제조사의 서버에서 바로 불러옵니다. 이때 그 서버에 IP 주소와 서브월드에서 왔다는
            정보가 전달됩니다.
          </li>
          <li>
            진열장 공유 링크에는 고른 상품과 직접 적은 이름이 주소에 그대로 담깁니다. 링크를 받은 사람은 누구나 볼 수 있고,
            서버에는 따로 저장하지 않습니다.
          </li>
        </ul>

        <h2>방문 통계와 오류 기록</h2>
        <p>
          어떤 화면을 많이 쓰는지 알기 위해 구글 애널리틱스(Google LLC, 미국)를 쓸 수 있습니다. 본 화면의 주소, 들어온 경로,
          기기와 브라우저 종류, 대략의 지역이 쿠키의 임의 번호와 함께 전달되고 14개월까지 보관됩니다. 검색어와 진열장 이름은
          보내지 않고, 광고에는 쓰지 않습니다.
        </p>
        <p>
          오류를 고치기 위해 Sentry(Functional Software, Inc., 미국)에 오류 내용, 화면 주소, 브라우저 종류를 보낼 수 있습니다.
          쿠키, 검색어, 계정 정보는 보내지 않으며 90일 안에 지워집니다.
        </p>
        <AnalyticsToggle />

        <h2>안전 조치</h2>
        <p>통신을 암호화하고, 로그인한 본인만 자기 기록을 볼 수 있게 합니다. 데이터베이스는 운영자만 접근합니다.</p>

        <h2>이용자의 권리와 문의</h2>
        <p>
          내 컬렉션 화면에서 기록을 언제든 보고, 고치고, 지울 수 있습니다. 그 밖의 열람, 정정, 삭제, 처리 정지 요청과
          문의는 개인정보 보호책임자인 서브월드 운영자에게 <a href={CONTACT.href}>{CONTACT.label}</a>로 보내 주세요.
          {CONTACT.open && " 누구나 볼 수 있는 곳이니 개인정보는 적지 마세요."}
        </p>
        <p>
          침해 상담은 <a href="https://privacy.kisa.or.kr">개인정보침해 신고센터</a>(국번 없이 118)에서도 받을 수
          있습니다.
        </p>
      </Prose>
    </Main>
  );
}
