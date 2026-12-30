import { sendDiscord } from "./notify";

const PROJECT = "https://console.neon.tech/api/v2/projects/nameless-base-33194905";
/** 무료 요금제의 한도 (neon.com/docs/introduction/plans). 저장 용량의 한도는 Neon이 알려 준다. */
const FREE_COMPUTE_HOURS = 100;
const FREE_EGRESS_BYTES = 5 * 1024 ** 3;
const WARN_AT = 70;

type Project = { compute_time_seconds: number; data_transfer_bytes: number; branch_logical_size_limit_bytes: number };
type Branch = { logical_size?: number };

async function neon<T>(path: string): Promise<T> {
  const res = await fetch(PROJECT + path, {
    headers: { Authorization: `Bearer ${process.env.NEON_USAGE_KEY}`, Accept: "application/json" },
    signal: AbortSignal.timeout(20_000),
  });
  if (!res.ok) throw new Error(`Neon ${res.status}`);
  return (await res.json()) as T;
}

const size = (bytes: number) => (bytes >= 1024 ** 3 ? `${(bytes / 1024 ** 3).toFixed(1)}GB` : `${Math.round(bytes / 1024 ** 2)}MB`);

/** 월요일마다, 그리고 한도의 70%를 넘은 동안에는 매일 디스코드로 알린다. 확인하지 못해도 알린다. */
export async function reportNeonUsage(always: boolean): Promise<boolean> {
  if (!process.env.NEON_USAGE_KEY) return false;
  let rows: { name: string; used: string; limit: string; percent: number }[];
  try {
    const [{ project }, { branches }] = await Promise.all([neon<{ project: Project }>(""), neon<{ branches: Branch[] }>("/branches")]);
    const stored = branches.reduce((sum, b) => sum + (b.logical_size ?? 0), 0);
    const hours = project.compute_time_seconds / 3600;
    const row = (name: string, value: number, max: number, text: (n: number) => string) => {
      const percent = (value / max) * 100;
      // 필드가 바뀌거나 빠지면 조용히 0%로 보이지 않게 한다.
      if (!Number.isFinite(percent)) throw new Error(`Neon ${name}`);
      return { name, used: text(value), limit: text(max), percent };
    };
    rows = [
      row("저장 용량", stored, project.branch_logical_size_limit_bytes, size),
      row("켜져 있던 시간", hours, FREE_COMPUTE_HOURS, (n) => `${Number(n.toFixed(1))}시간`),
      row("보낸 데이터", project.data_transfer_bytes, FREE_EGRESS_BYTES, size),
    ];
  } catch (error) {
    console.error("Neon 사용량 확인 실패", error);
    return sendDiscord("⚠️ Neon 사용량을 확인하지 못했습니다. Neon 화면에서 직접 확인해 주세요.");
  }
  const high = rows.some((r) => r.percent >= WARN_AT);
  const monday = new Intl.DateTimeFormat("en-US", { timeZone: "Asia/Seoul", weekday: "short" }).format(new Date()) === "Mon";
  if (!high && !monday && !always) return false;
  const lines = rows.map((r) => `${r.percent >= WARN_AT ? "🔴" : "🟢"} ${r.name}: ${r.used} / ${r.limit} (${Math.round(r.percent)}%)`);
  return sendDiscord([high ? `**Neon 무료 한도의 ${WARN_AT}%를 넘었습니다**` : "**Neon 사용량**", ...lines].join("\n"));
}
