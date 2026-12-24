import { NextResponse } from "next/server";
import { absoluteUrl, SESSION_COOKIE } from "@/lib/auth";

/** 폼 POST로만 받는다: 링크를 누르게 해서 로그아웃시키는 것을 막는다. */
export async function POST() {
  const response = NextResponse.redirect(absoluteUrl("/nendoroids"), 303);
  response.cookies.delete(SESSION_COOKIE);
  return response;
}
