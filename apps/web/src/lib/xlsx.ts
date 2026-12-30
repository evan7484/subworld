/** 엑셀(.xlsx) 파일의 첫 시트를 읽고 쓴다. 값만 다루므로 라이브러리 없이 한다. 브라우저에서만 쓴다. */

const MAX_BYTES = 10 * 1024 * 1024;

type Entry = { method: number; start: number; size: number };

/** xlsx는 XML 파일들을 묶은 zip이다. 끝에 있는 목록을 읽는다. */
function entriesOf(view: DataView): Map<string, Entry> {
  let end = view.byteLength - 22;
  while (end >= 0 && view.getUint32(end, true) !== 0x06054b50) end--;
  if (end < 0) throw new Error("zip이 아님");
  const entries = new Map<string, Entry>();
  let at = view.getUint32(end + 16, true);
  for (let i = view.getUint16(end + 10, true); i > 0 && view.getUint32(at, true) === 0x02014b50; i--) {
    const nameLength = view.getUint16(at + 28, true);
    const name = new TextDecoder().decode(new Uint8Array(view.buffer, at + 46, nameLength));
    const local = view.getUint32(at + 42, true);
    entries.set(name, {
      method: view.getUint16(at + 10, true),
      size: view.getUint32(at + 20, true),
      start: local + 30 + view.getUint16(local + 26, true) + view.getUint16(local + 28, true),
    });
    at += 46 + nameLength + view.getUint16(at + 30, true) + view.getUint16(at + 32, true);
  }
  return entries;
}

async function xmlOf(buffer: ArrayBuffer, entry: Entry): Promise<Document> {
  const bytes = new Uint8Array(buffer, entry.start, entry.size);
  const text =
    entry.method === 0
      ? new TextDecoder().decode(bytes)
      : await new Response(new Blob([bytes]).stream().pipeThrough(new DecompressionStream("deflate-raw"))).text();
  return new DOMParser().parseFromString(text, "application/xml");
}

const tags = (parent: Document | Element, name: string) => [...parent.getElementsByTagNameNS("*", name)];

/** 글자마다 꾸밈이 다르면 여러 조각으로 나뉘어 있다. 일본어 엑셀이 붙이는 읽는 법(rPh)은 뺀다. */
const textOf = (parent: Element) =>
  tags(parent, "t")
    .filter((t) => (t.parentNode as Element).localName !== "rPh")
    .map((t) => t.textContent)
    .join("");

/** "AB12" → 27 */
function columnOf(ref: string): number {
  let n = 0;
  for (const c of /^[A-Z]+/.exec(ref)?.[0] ?? "") n = n * 26 + c.charCodeAt(0) - 64;
  return n - 1;
}

/** @returns 줄마다 칸의 글. 빈칸은 "". 엑셀 파일이 아니면 던진다 */
export async function readSheet(file: Blob): Promise<string[][]> {
  if (file.size > MAX_BYTES) throw new Error("파일이 너무 큼");
  const buffer = await file.arrayBuffer();
  const entries = entriesOf(new DataView(buffer));
  const name = [...entries.keys()].filter((n) => /^xl\/worksheets\/[^/]+\.xml$/.test(n)).sort((a, b) => a.length - b.length || a.localeCompare(b))[0];
  if (!name) throw new Error("시트가 없음");
  const strings = entries.get("xl/sharedStrings.xml");
  const shared = strings ? tags(await xmlOf(buffer, strings), "si").map(textOf) : [];
  return tags(await xmlOf(buffer, entries.get(name)!), "row").map((row) => {
    const cells: string[] = [];
    for (const cell of tags(row, "c")) {
      const ref = cell.getAttribute("r");
      const column = ref ? columnOf(ref) : cells.length;
      if (column < 0 || column > 100) continue;
      const value = tags(cell, "v")[0]?.textContent ?? "";
      const type = cell.getAttribute("t");
      while (cells.length < column) cells.push("");
      cells[column] = (type === "s" ? (shared[Number(value)] ?? "") : type === "inlineStr" ? textOf(cell) : value).trim();
    }
    return cells;
  });
}

const CRC = Uint32Array.from({ length: 256 }, (_, n) => {
  for (let i = 0; i < 8; i++) n = n & 1 ? (n >>> 1) ^ 0xedb88320 : n >>> 1;
  return n;
});

function crc32(bytes: Uint8Array): number {
  let crc = -1;
  for (const byte of bytes) crc = CRC[(crc ^ byte) & 255] ^ (crc >>> 8);
  return ~crc >>> 0;
}

/** 압축하지 않은 zip */
function zip(files: Record<string, string>): Blob {
  const parts: BlobPart[] = [];
  const directory: BlobPart[] = [];
  let offset = 0;
  let directorySize = 0;
  for (const [path, text] of Object.entries(files)) {
    const name = new TextEncoder().encode(path);
    const data = new TextEncoder().encode(text);
    // 두 머리말에 똑같이 들어가는 칸: 버전, 표시, 압축 방식, 시각, 날짜, CRC, 크기, 이름 길이
    const common = new DataView(new ArrayBuffer(26));
    common.setUint16(0, 20, true);
    common.setUint16(8, 0x21, true);
    common.setUint32(10, crc32(data), true);
    common.setUint32(14, data.length, true);
    common.setUint32(18, data.length, true);
    common.setUint16(22, name.length, true);
    const local = new Uint8Array([0x50, 0x4b, 3, 4]);
    parts.push(local, common.buffer, name, data);
    const tail = new DataView(new ArrayBuffer(14));
    tail.setUint32(10, offset, true);
    directory.push(new Uint8Array([0x50, 0x4b, 1, 2, 20, 0]), common.buffer, tail.buffer, name);
    offset += 30 + name.length + data.length;
    directorySize += 46 + name.length;
  }
  const count = Object.keys(files).length;
  const end = new DataView(new ArrayBuffer(22));
  end.setUint32(0, 0x06054b50, true);
  end.setUint16(8, count, true);
  end.setUint16(10, count, true);
  end.setUint32(12, directorySize, true);
  end.setUint32(16, offset, true);
  return new Blob([...parts, ...directory, end.buffer], { type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" });
}

function escapeXml(text: string): string {
  // XML에 넣을 수 없는 제어 문자는 뺀다.
  const clean = text.replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f\ufffe\uffff]/g, "");
  return clean.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}

function columnName(index: number): string {
  return index < 26 ? String.fromCharCode(65 + index) : columnName(Math.floor(index / 26) - 1) + columnName(index % 26);
}

const HEAD = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n';
const MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
const OFFICE = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
const PACKAGE = "http://schemas.openxmlformats.org/package/2006";
const CONTENT = "application/vnd.openxmlformats-officedocument.spreadsheetml";

/** 글은 글로만 적는다. "="로 시작하는 메모도 수식이 되지 않는다. */
export function writeSheet(rows: (string | number | null)[][]): Blob {
  const body = rows
    .map((row, y) => {
      const cells = row.map((value, x) => {
        const ref = `${columnName(x)}${y + 1}`;
        if (value === null || value === "") return "";
        if (typeof value === "number") return `<c r="${ref}"><v>${value}</v></c>`;
        return `<c r="${ref}" t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>`;
      });
      return `<row r="${y + 1}">${cells.join("")}</row>`;
    })
    .join("");
  return zip({
    "[Content_Types].xml": `${HEAD}<Types xmlns="${PACKAGE}/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="${CONTENT}.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="${CONTENT}.worksheet+xml"/></Types>`,
    "_rels/.rels": `${HEAD}<Relationships xmlns="${PACKAGE}/relationships"><Relationship Id="rId1" Type="${OFFICE}/officeDocument" Target="xl/workbook.xml"/></Relationships>`,
    "xl/workbook.xml": `${HEAD}<workbook xmlns="${MAIN}" xmlns:r="${OFFICE}"><sheets><sheet name="컬렉션" sheetId="1" r:id="rId1"/></sheets></workbook>`,
    "xl/_rels/workbook.xml.rels": `${HEAD}<Relationships xmlns="${PACKAGE}/relationships"><Relationship Id="rId1" Type="${OFFICE}/worksheet" Target="worksheets/sheet1.xml"/></Relationships>`,
    "xl/worksheets/sheet1.xml": `${HEAD}<worksheet xmlns="${MAIN}"><sheetData>${body}</sheetData></worksheet>`,
  });
}
