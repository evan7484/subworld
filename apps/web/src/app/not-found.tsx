import Link from "next/link";
import { Main, Notice, PageHead, PageTitle } from "@/components/ui";

export default function NotFound() {
  return (
    <Main>
      <PageHead>
        <PageTitle>찾는 페이지가 없습니다</PageTitle>
      </PageHead>
      <Notice style={{ marginTop: 24 }}>
        주소가 바뀌었거나 더 이상 수집되지 않는 작품일 수 있습니다. <Link href="/works">작품 목록</Link>에서 다시
        찾아보세요.
      </Notice>
    </Main>
  );
}
