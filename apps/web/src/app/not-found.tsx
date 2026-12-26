import Link from "next/link";
import { Main, Notice, PageHead, PageTitle } from "@/components/ui";

export default function NotFound() {
  return (
    <Main>
      <PageHead>
        <PageTitle>찾는 페이지가 없습니다</PageTitle>
      </PageHead>
      <Notice style={{ marginTop: 24 }}>
        <Link href="/works">작품 목록으로</Link>
      </Notice>
    </Main>
  );
}
