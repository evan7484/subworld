"use client";

import { usePathname, useSearchParams } from "next/navigation";
import Script from "next/script";
import { useEffect, useSyncExternalStore } from "react";
import { cleanUrl } from "@/lib/clean-url";

const GA_ID = process.env.NEXT_PUBLIC_GA_ID;
const OFF_KEY = "subworld:analytics-off";
const CHANGED = "subworld:analytics-changed";

declare global {
  interface Window {
    dataLayer?: unknown[];
    gtag?: (...args: unknown[]) => void;
  }
}

function subscribe(listener: () => void) {
  window.addEventListener(CHANGED, listener);
  return () => window.removeEventListener(CHANGED, listener);
}

function isOff(): boolean {
  // 브라우저가 "추적하지 말라"고 알려 오면 따른다.
  if ((navigator as { globalPrivacyControl?: boolean }).globalPrivacyControl) return true;
  try {
    return window.localStorage.getItem(OFF_KEY) !== null;
  } catch {
    return true;
  }
}

/** 서버에서는 모르므로 꺼진 것으로 본다. */
const useOff = () => useSyncExternalStore(subscribe, isOff, () => true);

function setOff(off: boolean) {
  try {
    if (off) window.localStorage.setItem(OFF_KEY, "1");
    else window.localStorage.removeItem(OFF_KEY);
  } catch {}
  window.dispatchEvent(new Event(CHANGED));
}

/**
 * GA4 방문 통계. NEXT_PUBLIC_GA_ID가 있을 때만 켜진다. 광고용 수집은 끄고, 사람이 적은 값은 주소에서 떼어 보낸다.
 * 화면 이동은 여기서 직접 보내므로, GA 설정의 "브라우저 기록 이벤트에 기반한 페이지 변경"은 꺼야 두 번 세지 않는다.
 */
export default function Analytics() {
  const off = useOff();
  const pathname = usePathname();
  const query = useSearchParams().toString();
  const page = cleanUrl(query ? `${pathname}?${query}` : pathname);
  // 관리자 화면은 손님이 아니다.
  const skip = !GA_ID || off || pathname.startsWith("/admin");

  useEffect(() => {
    if (skip) return;
    if (!window.gtag) {
      window.dataLayer = window.dataLayer ?? [];
      // gtag.js는 배열이 아니라 arguments 객체여야 알아듣는다.
      window.gtag = function () {
        // eslint-disable-next-line prefer-rest-params
        window.dataLayer!.push(arguments);
      };
      window.gtag("js", new Date());
      window.gtag("consent", "default", { ad_storage: "denied", ad_user_data: "denied", ad_personalization: "denied", analytics_storage: "granted" });
      window.gtag("config", GA_ID, { send_page_view: false, allow_google_signals: false, allow_ad_personalization_signals: false });
    }
    const location = window.location.origin + page;
    window.gtag("set", { page_location: location, page_referrer: cleanUrl(document.referrer) });
    window.gtag("event", "page_view", { page_location: location });
  }, [skip, page]);

  return skip ? null : <Script src={`https://www.googletagmanager.com/gtag/js?id=${GA_ID}`} strategy="lazyOnload" />;
}

/** 처리방침 화면의 통계 끄기. */
export function AnalyticsToggle() {
  const off = useOff();
  if (!GA_ID) return null;
  return (
    <button
      type="button"
      onClick={() => setOff(!off)}
      style={{ height: 40, padding: "0 16px", border: "2px solid var(--ink)", borderRadius: 8, background: "none", fontWeight: 700, cursor: "pointer" }}
    >
      {off ? "방문 통계 켜기" : "이 브라우저의 방문 통계 끄기"}
    </button>
  );
}
