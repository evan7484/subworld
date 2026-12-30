import { callInternal } from "./collection";
import type { Page } from "./types";

export interface UserStats {
  total: number;
  /** 최근 7일에 가입한 사람 */
  joinedThisWeek: number;
  /** 최근 30일에 기록을 고친 사람 */
  activeThisMonth: number;
  kakao: number;
  google: number;
  /** 알림을 켠 브라우저. 계정과 잇지 않아 사람 수와 다르다 */
  pushBrowsers: number;
  users: Page<{
    id: number;
    nickname: string | null;
    provider: string;
    createdAt: string;
    records: number;
    lastRecordAt: string | null;
  }>;
}

/** getAdminViewer()로 확인한 뒤에만 부른다. */
export async function fetchUserStats(page = 1): Promise<UserStats> {
  const res = await callInternal(`/admin/users?page=${page}`);
  if (!res.ok) throw new Error(`사용자 현황 실패 ${res.status}`);
  return (await res.json()) as UserStats;
}
