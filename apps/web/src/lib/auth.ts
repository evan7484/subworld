import { createHmac, randomBytes, timingSafeEqual } from "node:crypto";
import { io } from "next/cache";
import { cookies } from "next/headers";

/**
 * 소셜 로그인(카카오, 구글)과 세션. 라이브러리 없이 OAuth 인가 코드 흐름을 직접 처리한다.
 *
 * 세션은 서명한 쿠키 하나다: 사용자 ID, 별명, 카카오 회원번호만 담고, 서버에 세션 저장소를 두지 않는다.
 * 제공자에게는 식별자와 별명만 요청하고 이메일은 받지 않는다.
 */
export const SESSION_COOKIE = "sw_session";
export const STATE_COOKIE = "sw_oauth_state";
const SESSION_DAYS = 30;

export interface Session {
  userId: number;
  nickname: string | null;
  /** 카카오로 로그인했을 때의 카카오 회원번호. 관리자 확인에 쓴다. 다른 제공자면 null */
  kakaoId: string | null;
}

export interface Profile {
  providerId: string;
  nickname: string | null;
}

interface Provider {
  id: "kakao" | "google";
  name: string;
  clientId: string | undefined;
  clientSecret: string | undefined;
  authorizeUrl: string;
  tokenUrl: string;
  scope: string;
  fetchProfile(accessToken: string): Promise<Profile>;
}

async function getJson(url: string, accessToken: string): Promise<Record<string, unknown>> {
  const res = await fetch(url, { headers: { Authorization: `Bearer ${accessToken}` } });
  if (!res.ok) throw new Error(`프로필 조회 실패 ${res.status}`);
  return (await res.json()) as Record<string, unknown>;
}

const PROVIDERS: Provider[] = [
  {
    id: "kakao",
    name: "카카오",
    clientId: process.env.KAKAO_CLIENT_ID,
    clientSecret: process.env.KAKAO_CLIENT_SECRET,
    authorizeUrl: "https://kauth.kakao.com/oauth/authorize",
    tokenUrl: "https://kauth.kakao.com/oauth/token",
    scope: "profile_nickname",
    async fetchProfile(accessToken) {
      const me = await getJson("https://kapi.kakao.com/v2/user/me", accessToken);
      const account = me.kakao_account as { profile?: { nickname?: string } } | undefined;
      return { providerId: String(me.id), nickname: account?.profile?.nickname ?? null };
    },
  },
  {
    id: "google",
    name: "구글",
    clientId: process.env.GOOGLE_CLIENT_ID,
    clientSecret: process.env.GOOGLE_CLIENT_SECRET,
    authorizeUrl: "https://accounts.google.com/o/oauth2/v2/auth",
    tokenUrl: "https://oauth2.googleapis.com/token",
    scope: "openid profile",
    async fetchProfile(accessToken) {
      const me = await getJson("https://openidconnect.googleapis.com/v1/userinfo", accessToken);
      return { providerId: String(me.sub), nickname: typeof me.name === "string" ? me.name : null };
    },
  },
];

/** 키가 설정된 제공자만. 키가 하나도 없으면 로그인 기능이 꺼진다. */
export function enabledProviders(): { id: string; name: string }[] {
  return PROVIDERS.filter((p) => p.clientId).map((p) => ({ id: p.id, name: p.name }));
}

export function findProvider(id: string): Provider | undefined {
  return PROVIDERS.find((p) => p.id === id && p.clientId);
}

function baseUrl(): string {
  return (process.env.AUTH_URL ?? "http://localhost:3000").replace(/\/$/, "");
}

export function redirectUri(provider: Provider): string {
  return `${baseUrl()}/auth/callback/${provider.id}`;
}

export function absoluteUrl(path: string): string {
  return baseUrl() + path;
}

export function authorizeUrl(provider: Provider, state: string): string {
  const url = new URL(provider.authorizeUrl);
  url.searchParams.set("client_id", provider.clientId!);
  url.searchParams.set("redirect_uri", redirectUri(provider));
  url.searchParams.set("response_type", "code");
  url.searchParams.set("scope", provider.scope);
  url.searchParams.set("state", state);
  return url.toString();
}

export async function exchangeCode(provider: Provider, code: string): Promise<Profile> {
  const body = new URLSearchParams({
    grant_type: "authorization_code",
    client_id: provider.clientId!,
    redirect_uri: redirectUri(provider),
    code,
  });
  if (provider.clientSecret) body.set("client_secret", provider.clientSecret);
  const res = await fetch(provider.tokenUrl, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body,
  });
  if (!res.ok) throw new Error(`토큰 교환 실패 ${res.status}`);
  const token = (await res.json()) as { access_token?: string };
  if (!token.access_token) throw new Error("토큰 응답에 access_token 없음");
  return provider.fetchProfile(token.access_token);
}

function secret(): string {
  const value = process.env.AUTH_SECRET;
  if (!value || value.length < 32) throw new Error("AUTH_SECRET을 32자 이상으로 설정해야 합니다");
  return value;
}

function sign(payload: string): string {
  return createHmac("sha256", secret()).update(payload).digest("base64url");
}

/** "payload.signature" 형식의 값을 만든다. 로그인 상태(state)와 세션이 함께 쓴다. */
export function seal(data: object): string {
  const payload = Buffer.from(JSON.stringify(data)).toString("base64url");
  return `${payload}.${sign(payload)}`;
}

export function unseal<T>(value: string | undefined): T | null {
  if (!value) return null;
  const [payload, signature] = value.split(".");
  if (!payload || !signature) return null;
  const expected = Buffer.from(sign(payload));
  const given = Buffer.from(signature);
  if (expected.length !== given.length || !timingSafeEqual(expected, given)) return null;
  try {
    return JSON.parse(Buffer.from(payload, "base64url").toString()) as T;
  } catch {
    return null;
  }
}

export function newState(): string {
  return randomBytes(16).toString("base64url");
}

export function sessionCookie(session: Session) {
  const maxAge = SESSION_DAYS * 24 * 60 * 60;
  return {
    name: SESSION_COOKIE,
    value: seal({ ...session, exp: Math.floor(Date.now() / 1000) + maxAge }),
    httpOnly: true,
    sameSite: "lax" as const,
    secure: baseUrl().startsWith("https://"),
    path: "/",
    maxAge,
  };
}

/**
 * 로그인한 사용자. 쿠키를 읽으므로 Suspense 안에서 불러야 한다.
 * 설정이 없어도 쿠키부터 읽는다: 그래야 빌드 때의 환경변수로 결과가 굳지 않고 요청마다 판단한다.
 */
export async function getSession(): Promise<Session | null> {
  const value = (await cookies()).get(SESSION_COOKIE)?.value;
  if (!value || !process.env.AUTH_SECRET) return null;
  const data = unseal<Session & { exp: number }>(value);
  if (!data || typeof data.userId !== "number") return null;
  await io();
  if (data.exp < Date.now() / 1000) return null;
  return { userId: data.userId, nickname: data.nickname ?? null, kakaoId: data.kakaoId ?? null };
}

/** 로그인 뒤 돌아갈 경로. 바깥 사이트로 보내는 값은 버린다. */
export function safeNext(next: string | null | undefined): string {
  return next && next.startsWith("/") && !next.startsWith("//") && !next.includes("\\") ? next : "/collection";
}
