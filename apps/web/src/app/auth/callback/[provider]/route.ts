import { NextResponse, type NextRequest } from "next/server";
import { absoluteUrl, exchangeCode, findProvider, sessionCookie, STATE_COOKIE, unseal } from "@/lib/auth";
import { upsertUser } from "@/lib/collection";

export async function GET(request: NextRequest, ctx: RouteContext<"/auth/callback/[provider]">) {
  const provider = findProvider((await ctx.params).provider);
  const params = request.nextUrl.searchParams;
  const saved = unseal<{ state: string; next: string }>(request.cookies.get(STATE_COOKIE)?.value);
  const code = params.get("code");

  const fail = (reason: string) => {
    const response = NextResponse.redirect(absoluteUrl(`/login?error=${reason}`));
    response.cookies.delete({ name: STATE_COOKIE, path: "/auth" });
    return response;
  };

  if (!provider) return fail("provider");
  // 사용자가 동의 화면에서 취소하면 code 없이 error만 온다.
  if (!code) return fail("cancelled");
  if (!saved || saved.state !== params.get("state")) return fail("state");

  try {
    const profile = await exchangeCode(provider, code);
    const user = await upsertUser(provider.id, profile.providerId, profile.nickname);
    const response = NextResponse.redirect(absoluteUrl(saved.next));
    response.cookies.set(
      sessionCookie({
        userId: user.id,
        nickname: user.nickname,
        kakaoId: provider.id === "kakao" ? profile.providerId : null,
      }),
    );
    response.cookies.delete({ name: STATE_COOKIE, path: "/auth" });
    return response;
  } catch (error) {
    console.error(`[auth] ${provider.id} 로그인 실패`, error);
    return fail("failed");
  }
}
