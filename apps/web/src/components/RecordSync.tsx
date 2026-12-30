"use client";

import { useEffect, useRef, useState } from "react";
import { syncRecordsAction, type RecordChange } from "@/app/nendoroids/actions";
import { applyServerRecords, getAllRecords, setSyncState, useAllRecords } from "@/lib/records-store";

const DONE_KEY = "subworld:records-synced-for";

/**
 * 로그인한 동안만 그려진다. 브라우저의 기록을 계정에 올리고 계정의 기록을 받아 온다.
 * 처음 한 번, 그리고 기록이 바뀔 때마다(잠깐 모았다가) 돈다.
 */
export default function RecordSync({ userId }: { userId: number }) {
  const records = useAllRecords();
  const running = useRef(false);
  // 백업하는 사이에 또 바뀐 기록이 있으면 한 번 더 돌게 한다.
  const [round, setRound] = useState(0);
  const dirtyCount = Object.values(records).filter((r) => r.dirty).length;

  useEffect(() => {
    let firstRun = true;
    try {
      firstRun = window.sessionStorage.getItem(DONE_KEY) !== String(userId);
    } catch {}
    if (!firstRun && dirtyCount === 0) return;

    const timer = window.setTimeout(
      async () => {
        if (running.current) return;
        running.current = true;
        setSyncState("syncing");
        try {
          const pushed: Record<string, string> = {};
          const changes: RecordChange[] = [];
          for (const [key, r] of Object.entries(getAllRecords())) {
            if (!r.dirty) continue;
            pushed[key] = r.updatedAt;
            changes.push(
              r.deleted
                ? { key, deleted: true }
                : {
                    key,
                    status: r.status,
                    quantity: r.quantity,
                    pricePaid: r.pricePaid,
                    purchasedOn: r.purchasedOn,
                    memo: r.memo,
                    reservation: r.reservation ?? null,
                    title: r.item.name,
                    imageUrl: r.item.imageUrl,
                    series: r.item.series,
                  },
            );
          }
          const server = await syncRecordsAction(changes);
          if (server) {
            applyServerRecords(server, pushed);
            try {
              window.sessionStorage.setItem(DONE_KEY, String(userId));
            } catch {}
            setRound((n) => n + 1);
          }
          setSyncState(server ? "done" : "idle");
        } catch (error) {
          // 실패해도 기록은 브라우저에 남아 있고, 다음 변경이나 다음 방문 때 다시 올린다.
          console.error("기록 백업 실패", error);
          setSyncState("error");
        } finally {
          running.current = false;
        }
      },
      firstRun ? 0 : 1500,
    );
    return () => window.clearTimeout(timer);
  }, [userId, dirtyCount, round]);

  return null;
}
