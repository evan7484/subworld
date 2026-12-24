import { NextResponse, type NextRequest } from "next/server";
import { absoluteUrl, authorizeUrl, findProvider, newState, safeNext, seal, STATE_COOKIE } from "@/lib/auth";

/** 제공자의 동의 화면으로 보낸다. state는 쿠키에도 넣어 두고 돌아왔을 때 대조한다 (CSRF 방지). */
export async function GET(request: NextRequest, ctx: RouteContext<"/auth/login/[provider]">) {
  const provider = findProvider((await ctx.params).provider);
  if (!provider) return NextResponse.redirect(absoluteUrl("/login?error=provider"));

  const state = newState();
  const response = NextResponse.redirect(authorizeUrl(provider, state));
  response.cookies.set({
    name: STATE_COOKIE,
    value: seal({ state, next: safeNext(request.nextUrl.searchParams.get("next")) }),
    httpOnly: true,
    sameSite: "lax",
    secure: absoluteUrl("").startsWith("https://"),
    path: "/auth",
    maxAge: 600,
  });
  return response;
}
