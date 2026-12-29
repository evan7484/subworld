import { NextResponse } from "next/server";
import { absoluteUrl, getSession, SESSION_COOKIE } from "@/lib/auth";
import { deleteUser } from "@/lib/collection";

/** 회원 탈퇴. 폼 POST로만 받는다. 세션 쿠키가 SameSite=Lax라 다른 사이트에서 보낸 POST는 로그인 상태가 아니다. */
export async function POST() {
  const session = await getSession();
  if (session) {
    try {
      await deleteUser(session.userId);
    } catch (error) {
      console.error("[auth] 탈퇴 실패", error);
      return NextResponse.redirect(absoluteUrl("/login?error=delete"), 303);
    }
  }
  const response = NextResponse.redirect(absoluteUrl("/collection"), 303);
  response.cookies.delete(SESSION_COOKIE);
  return response;
}
