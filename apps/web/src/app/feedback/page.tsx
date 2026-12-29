import { FeedbackForm } from "@/components/FeedbackForms";
import { Main, PageHead, PageMeta, PageTitle, Section } from "@/components/ui";

export default function FeedbackPage() {
  return (
    <Main>
      <title>버그 제보·건의 | 서브월드</title>
      <PageHead>
        <PageTitle>버그 제보·건의</PageTitle>
        <PageMeta>상품 정보가 틀렸다면 그 상품 화면의 “상품 정보가 이상해요”로 알려 주세요.</PageMeta>
      </PageHead>
      <Section style={{ marginTop: 24 }}>
        <FeedbackForm />
      </Section>
    </Main>
  );
}
