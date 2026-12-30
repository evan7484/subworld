"use client";

import { useEffect, useRef, useState } from "react";
import { lookupFigures, lookupNendoroids } from "@/app/collection/actions";
import { formatCount } from "@/lib/format";
import { recordsFromRows, recordsFromText, rowsOf, spellings, type Parsed } from "@/lib/move-records";
import type { RecordItem } from "@/lib/record-items";
import { deleteLocalRecords, getAllRecords, saveLocalRecords, type LocalRecord, type RecordFields } from "@/lib/records-store";
import { RECORD_LABEL, RECORD_STATUSES } from "@/lib/types";
import { readSheet, writeSheet } from "@/lib/xlsx";
import { Spinner } from "./ui";

interface Ready {
  records: { item: RecordItem; fields: RecordFields }[];
  /** 이미 적어 둔 것이라 건드리지 않는 수 */
  already: number;
  missing: string[];
  unsupported: number;
}

const AT_ONCE = 100;

async function inChunks(ids: string[], lookup: (part: string[]) => Promise<RecordItem[]>): Promise<Map<string, RecordItem>> {
  const found = new Map<string, RecordItem>();
  for (let i = 0; i < ids.length; i += AT_ONCE) {
    for (const item of await lookup(ids.slice(i, i + AT_ONCE))) found.set(item.key.slice(2), item);
  }
  return found;
}

/** 도감에서 찾고, 이미 있는 기록을 뺀다. */
async function prepare({ found, unsupported }: Parsed): Promise<Ready> {
  const numbers = [...new Set(found.filter((r) => r.kind === "nendoroid").flatMap((r) => spellings(r.id)))];
  const figureIds = found.filter((r) => r.kind === "figure").map((r) => r.id);
  const [nendoroids, figures] = await Promise.all([inChunks(numbers, lookupNendoroids), inChunks(figureIds, lookupFigures)]);
  const existing = getAllRecords();
  const ready: Ready = { records: [], already: 0, missing: [], unsupported };
  for (const { kind, id, fields } of found) {
    const item = kind === "figure" ? figures.get(id) : spellings(id).map((s) => nendoroids.get(s)).find(Boolean);
    if (!item) ready.missing.push(kind === "figure" ? `피규어 ${id}` : id.toUpperCase());
    else if (existing[item.key] && !existing[item.key].deleted) ready.already++;
    else ready.records.push({ item, fields });
  }
  return ready;
}

/** 다른 사이트나 직접 만든 표에 적어 둔 기록을 한꺼번에 가져온다. 파일은 브라우저에서 읽고, 서버에는 번호만 물어본다. */
export function ImportRecords() {
  const box = useRef<HTMLDetailsElement>(null);
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState("");
  const [ready, setReady] = useState<Ready | null>(null);
  const [saved, setSaved] = useState<string[]>([]);

  // "/collection#import" 링크로 들어오면 펼쳐서 보여준다.
  useEffect(() => {
    if (window.location.hash !== "#import" || !box.current) return;
    box.current.open = true;
    box.current.scrollIntoView({ block: "center" });
  }, []);

  async function read(parse: () => Promise<Parsed | null>, none: string) {
    setPending(true);
    setMessage("");
    setReady(null);
    setSaved([]);
    try {
      const parsed = await parse();
      if (!parsed) return setMessage("번호가 적힌 칸을 찾지 못했습니다. 첫 줄에 “번호”라고 적힌 칸이 있어야 합니다.");
      if (parsed.found.length === 0 && parsed.unsupported === 0) return setMessage(none);
      setReady(await prepare(parsed));
    } catch (error) {
      console.error("옮겨 오기 실패", error);
      setMessage("읽지 못했습니다. 엑셀(.xlsx) 파일이 맞는지 확인하고 다시 시도해 주세요.");
    } finally {
      setPending(false);
    }
  }

  function save() {
    if (!ready) return;
    saveLocalRecords(ready.records);
    window.gtag?.("event", "import_records", { count: ready.records.length });
    setSaved(ready.records.map((r) => r.item.key));
    setMessage(`${formatCount(ready.records.length)}종을 옮겼습니다.`);
    setReady(null);
  }

  function undo() {
    deleteLocalRecords(saved);
    setMessage("옮긴 기록을 되돌렸습니다.");
    setSaved([]);
  }

  const counts = RECORD_STATUSES.map((s) => [s, ready?.records.filter((r) => r.fields.status === s).length ?? 0] as const).filter(([, n]) => n > 0);

  return (
    <details ref={box} id="import">
      <summary>다른 곳에서 옮겨 오기</summary>
      <form onSubmit={(event) => event.preventDefault()}>
        <label>
          엑셀 파일 (.xlsx)
          <input
            type="file"
            accept=".xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            disabled={pending}
            onChange={(event) => {
              const file = event.target.files?.[0];
              // 같은 파일을 다시 골라도 읽게 한다.
              event.target.value = "";
              if (file) void read(async () => recordsFromRows(await readSheet(file)), "파일에 기록이 없습니다.");
            }}
          />
        </label>
        <p>gsinfoproject는 설정 → 엑셀 다운로드에서 받습니다. 직접 만든 표는 첫 줄에 “번호”라고 적힌 칸이 있으면 됩니다.</p>
        <label>
          gsinfoproject의 위시·예약 (엑셀에 들어 있지 않습니다)
          <textarea
            placeholder="목록에서 위시나 예약만 골라 리스트로 보고, 전체를 복사해 붙여 넣으세요"
            disabled={pending}
            value=""
            onChange={(event) => {
              const text = event.target.value;
              // 붙여 넣은 것만 읽는다. 손으로 적는 칸이 아니다.
              if (text.length < 5) return;
              void read(async () => recordsFromText(text), "WISH나 PRE 표시가 붙은 상품이 없습니다. 격자가 아니라 리스트로 보고 복사해 주세요.");
            }}
          />
        </label>
        <p>화면에 보이는 것만 복사됩니다. PC에서 화면을 축소(Ctrl −)하면 한 번에 많이 옮길 수 있습니다.</p>
        {pending && (
          <p>
            <Spinner aria-hidden /> 도감에서 찾는 중
          </p>
        )}
        {ready && (
          <div role="group" aria-label="옮길 기록" style={{ display: "grid", gap: 8 }}>
            <strong>{counts.length > 0 ? counts.map(([s, n]) => `${RECORD_LABEL[s]} ${formatCount(n)}종`).join(" · ") : "새로 옮길 것이 없습니다"}</strong>
            {ready.already > 0 && <p>이미 적어 둔 {formatCount(ready.already)}종은 그대로 둡니다.</p>}
            {ready.missing.length > 0 && (
              <p>
                도감에 없는 번호 {formatCount(ready.missing.length)}개: {ready.missing.slice(0, 30).join(", ")}
                {ready.missing.length > 30 && " …"}
              </p>
            )}
            {ready.unsupported > 0 && <p>넨도로이드 돌·모어·서프라이즈 등 {formatCount(ready.unsupported)}개는 옮길 수 없습니다.</p>}
            {ready.records.length > 0 && (
              <button type="button" onClick={save}>
                내 컬렉션에 저장
              </button>
            )}
          </div>
        )}
        <p role="status">{message}</p>
        {saved.length > 0 && (
          <button type="button" data-plain onClick={undo}>
            되돌리기
          </button>
        )}
      </form>
    </details>
  );
}

/** 기록 전부를 엑셀로 준다. 위의 옮겨 오기로 다시 넣을 수 있다. */
export function ExportRecords({ records }: { records: LocalRecord[] }) {
  function download() {
    const url = URL.createObjectURL(writeSheet(rowsOf(records)));
    const link = document.createElement("a");
    link.href = url;
    link.download = `서브월드 컬렉션 ${new Date().toLocaleDateString("sv-SE")}.xlsx`;
    link.click();
    window.setTimeout(() => URL.revokeObjectURL(url), 10_000);
  }

  return (
    <details>
      <summary>엑셀로 내려받기</summary>
      <form onSubmit={(event) => event.preventDefault()}>
        <p>구매가와 메모까지 모두 담깁니다. 이 파일은 “다른 곳에서 옮겨 오기”로 다시 넣을 수 있습니다.</p>
        <button type="button" onClick={download} disabled={records.length === 0}>
          {records.length > 0 ? `${formatCount(records.length)}종 내려받기` : "아직 기록이 없습니다"}
        </button>
      </form>
    </details>
  );
}
