"use client";

import { useEffect, useState, useSyncExternalStore } from "react";
import styled from "styled-components";
import { removePushAction, savePushAction } from "@/app/push/actions";
import { useAllRecords, type RecordMap } from "@/lib/records-store";
import { Spinner } from "./ui";

/** 마지막으로 서버에 맞춘 항목. 있으면 이 브라우저는 알림을 켠 것이다. */
const SYNCED_KEY = "subworld:push-items";
const CHANGED = "subworld:push-changed";

function supported(): boolean {
  return "serviceWorker" in navigator && "PushManager" in window && "Notification" in window;
}

function watched(records: RecordMap): { key: string; wish: boolean }[] {
  return Object.values(records)
    .filter((r) => !r.deleted && (r.status === "WISH" || r.status === "PREORDER"))
    .map((r) => ({ key: r.item.key, wish: r.status === "WISH" }))
    .sort((a, b) => a.key.localeCompare(b.key));
}

function readSynced(): string | null {
  try {
    return window.localStorage.getItem(SYNCED_KEY);
  } catch {
    return null;
  }
}

function writeSynced(value: string | null) {
  try {
    if (value === null) window.localStorage.removeItem(SYNCED_KEY);
    else window.localStorage.setItem(SYNCED_KEY, value);
  } catch {}
  window.dispatchEvent(new Event(CHANGED));
}

function subscribeSynced(listener: () => void) {
  window.addEventListener(CHANGED, listener);
  window.addEventListener("storage", listener);
  return () => {
    window.removeEventListener(CHANGED, listener);
    window.removeEventListener("storage", listener);
  };
}

function keysOf(subscription: PushSubscription) {
  const { endpoint, keys } = subscription.toJSON();
  return { endpoint: endpoint ?? "", p256dh: keys?.p256dh ?? "", auth: keys?.auth ?? "" };
}

async function currentSubscription(): Promise<PushSubscription | null> {
  if (!supported()) return null;
  const registration = await navigator.serviceWorker.getRegistration("/");
  return (await registration?.pushManager.getSubscription()) ?? null;
}

/** 알림을 켠 브라우저에서만 일한다: 찜과 예약이 바뀌면 기다릴 목록을 서버와 맞춘다. */
export function PushSync() {
  const items = JSON.stringify(watched(useAllRecords()));
  useEffect(() => {
    const synced = readSynced();
    if (synced === null || synced === items) return;
    // 카드를 연달아 누르는 동안에는 기다린다.
    const timer = window.setTimeout(async () => {
      try {
        const subscription = await currentSubscription();
        // 브라우저 설정에서 알림을 껐다.
        if (!subscription) return writeSynced(null);
        if (await savePushAction(keysOf(subscription), JSON.parse(items))) writeSynced(items);
      } catch (error) {
        console.error("알림 목록 맞추기 실패", error);
      }
    }, 3000);
    return () => window.clearTimeout(timer);
  }, [items]);
  return null;
}

const Box = styled.div`
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px 20px;
  margin-top: 24px;
  padding: 14px 16px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--shelf);

  p {
    color: var(--ink-soft);
    font-size: 0.875rem;
  }

  p[role="alert"] {
    flex-basis: 100%;
    color: var(--sign);
  }

  button {
    height: 40px;
    padding: 0 18px;
    border: 2px solid var(--ink);
    border-radius: 8px;
    background: var(--ink);
    color: #fff;
    font-weight: 700;
    cursor: pointer;
  }

  button[data-on="true"] {
    background: none;
    color: var(--ink);
  }

  button:disabled {
    opacity: 0.6;
    cursor: default;
  }
`;

type Support = "loading" | "ok" | "ios" | "none";

function supportNow(): Support {
  if (supported()) return "ok";
  // 아이패드는 맥이라고 알려 주지만 손가락 터치를 받는다.
  const ios = /iPhone|iPad/.test(navigator.userAgent) || (/Macintosh/.test(navigator.userAgent) && navigator.maxTouchPoints > 1);
  return ios ? "ios" : "none";
}

const never = () => () => {};

/** "내 컬렉션"의 알림 켜고 끄기. */
export default function PushToggle({ publicKey }: { publicKey: string }) {
  const support = useSyncExternalStore<Support>(never, supportNow, () => "loading");
  const on = useSyncExternalStore(subscribeSynced, () => readSynced() !== null, () => false);
  const items = watched(useAllRecords());
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");

  async function turnOn() {
    setPending(true);
    setError("");
    try {
      const permission = await Notification.requestPermission();
      if (permission !== "granted") {
        setError(
          permission === "denied"
            ? "브라우저에서 알림이 막혀 있습니다. 주소창 왼쪽의 사이트 설정에서 알림을 허용해 주세요."
            : "알림을 허용해야 받을 수 있습니다.",
        );
        return;
      }
      await navigator.serviceWorker.register("/sw.js", { scope: "/" });
      const registration = await navigator.serviceWorker.ready;
      const subscription = await registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: publicKey });
      if (!(await savePushAction(keysOf(subscription), items))) {
        await subscription.unsubscribe();
        throw new Error("저장 실패");
      }
      writeSynced(JSON.stringify(items));
      await registration.showNotification("알림을 켰습니다", {
        body: "찜한 상품에 소식이 생기면 여기로 알려 드립니다.",
        icon: "/icon-192.png",
        tag: "news",
      });
    } catch (e) {
      console.error("알림 켜기 실패", e);
      setError("알림을 켜지 못했습니다. 잠시 뒤 다시 시도해 주세요.");
    } finally {
      setPending(false);
    }
  }

  async function turnOff() {
    setPending(true);
    setError("");
    try {
      const subscription = await currentSubscription();
      if (subscription) {
        const { endpoint } = subscription;
        await subscription.unsubscribe();
        await removePushAction(endpoint);
      }
      writeSynced(null);
    } catch (e) {
      console.error("알림 끄기 실패", e);
      setError("알림을 끄지 못했습니다. 잠시 뒤 다시 시도해 주세요.");
    } finally {
      setPending(false);
    }
  }

  if (support === "loading" || support === "none") return null;
  return (
    <Box>
      <div>
        <strong>찜 알림</strong>
        <p>
          {support === "ios"
            ? "아이폰에서는 공유 버튼 → 홈 화면에 추가한 뒤, 홈 화면의 서브월드에서 켤 수 있습니다."
            : "가격이 내리거나, 살 수 있게 되거나, 이번 달에 나오면 하루 한 번 알려 드립니다."}
        </p>
      </div>
      {support === "ok" && (
        <button type="button" data-on={on} disabled={pending} onClick={on ? turnOff : turnOn}>
          {pending && <Spinner aria-hidden />} {on ? "끄기" : "알림 켜기"}
        </button>
      )}
      {error && <p role="alert">{error}</p>}
    </Box>
  );
}
