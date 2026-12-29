import type { Metadata } from "next";
import Prose from "@/components/Prose";
import { Main, PageHead, PageTitle } from "@/components/ui";
import { CONTACT } from "@/lib/contact";

export const metadata: Metadata = {
  title: "저작권과 삭제 요청",
};

export default function TakedownPage() {
  return (
    <Main>
      <PageHead>
        <PageTitle>저작권과 삭제 요청</PageTitle>
      </PageHead>
      <Prose>
        <p>
          상품 이름, 가격, 사진의 권리는 각 쇼핑몰과 제조사에 있습니다. 사진은 복사해 두지 않고 원본 주소에서 불러오며,
          상품마다 판매처로 연결합니다. 서브월드는 이 회사들과 제휴한 서비스가 아닙니다.
        </p>
        <h2>쇼핑몰·제조사·권리자라면</h2>
        <p>
          정보를 내리거나 수집을 멈추길 원하시면 <a href={CONTACT.href}>{CONTACT.label}</a>로 알려 주세요. 확인하는 대로
          내리고 다시 수집하지 않습니다.
        </p>
        <ul>
          <li>회사 이름과 담당자</li>
          <li>내릴 범위: 쇼핑몰 전체 또는 상품 주소</li>
        </ul>
        <p>
          수집 프로그램의 이름은 <code>SubworldBot</code>이고 robots.txt를 따릅니다.
        </p>
      </Prose>
    </Main>
  );
}
