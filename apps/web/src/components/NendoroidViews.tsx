"use client";

import Form from "next/form";
import Link from "next/link";
import { useMemo, useRef, useState } from "react";
import { useFormStatus } from "react-dom";
import CollectCard from "./CollectCard";
import { Spinner } from "./ui";
import styled from "styled-components";
import { formatCount, formatPrice, nendoroidNumberLabel } from "@/lib/format";
import { RECORD_KIND_LABEL, type RecordItem, type RecordKind } from "@/lib/record-items";
import { deleteLocalRecord, saveLocalRecord, useAllRecords, useRecord, useSyncState, type LocalRecord } from "@/lib/records-store";
import {
  type CollectionStats,
  GENDER_LABEL,
  GENRE_LABEL,
  NENDOROID_GENDERS,
  type NendoroidItem,
  type NendoroidOffer,
  RECORD_COLOR,
  RECORD_LABEL,
  RECORD_STATUSES,
  type RecordStatus,
  WORK_GENRES,
  type WorkSummary,
} from "@/lib/types";

export const NendoroidGrid = styled.ul`
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 28px 16px;

  @media (max-width: 480px) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 24px 12px;
  }
`;

const SearchForm = styled(Form)`
  display: flex;
  max-width: 420px;

  input {
    flex: 1;
    min-width: 0;
    height: 42px;
    padding: 0 12px;
    border: 2px solid var(--ink);
    border-right: 0;
    border-radius: 8px 0 0 8px;
    background: var(--shelf);
    color: var(--ink);
  }

  button {
    height: 42px;
    padding: 0 16px;
    border: 2px solid var(--ink);
    border-radius: 0 8px 8px 0;
    background: var(--ink);
    color: #fff;
    font-weight: 700;
    cursor: pointer;
  }
`;

export function NendoroidSearch({
  q,
  action = "/nendoroids",
  placeholder = "번호, 캐릭터, 작품명",
  label = "넨도로이드 검색어",
  hidden,
}: {
  q: string;
  action?: string;
  placeholder?: string;
  label?: string;
  /** 검색해도 유지할 쿼리 (필터 등) */
  hidden?: Record<string, string>;
}) {
  return (
    <SearchForm action={action} role="search">
      {Object.entries(hidden ?? {}).map(([name, value]) => (
        <input key={name} type="hidden" name={name} value={value} />
      ))}
      <input type="search" name="q" defaultValue={q} placeholder={placeholder} aria-label={label} />
      <button type="submit">찾기</button>
    </SearchForm>
  );
}

const Wrap = styled.div`
  display: grid;
  grid-template-columns: minmax(0, 380px) minmax(0, 1fr);
  gap: 32px;
  padding-top: 48px;

  @media (max-width: 760px) {
    grid-template-columns: minmax(0, 1fr);
    gap: 20px;
    padding-top: 24px;
  }
`;

const Photo = styled.div`
  display: grid;
  place-items: center;
  align-self: start;
  min-height: 240px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--shelf);
  color: var(--ink-soft);

  img {
    display: block;
    width: 100%;
  }
`;

const NumberLine = styled.p`
  color: var(--ink-soft);
  font-weight: 700;
  font-variant-numeric: tabular-nums;
`;

const Title = styled.h1`
  margin-top: 2px;
  font-size: clamp(1.5rem, 3.5vw, 2rem);
  font-weight: 700;
  line-height: 1.3;
`;

const SubTitle = styled.p`
  margin-top: 4px;
  color: var(--ink-soft);
`;

const Facts = styled.dl`
  display: grid;
  grid-template-columns: max-content 1fr;
  gap: 6px 16px;
  margin-top: 20px;
  font-size: 0.9375rem;

  dt {
    color: var(--ink-soft);
  }

  dd {
    margin: 0;
  }

  a {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
`;

export function NendoroidHeader({
  numberLabel,
  kicker,
  name,
  nameJa,
  imageUrl,
  facts,
  children,
}: {
  /** 이름 위의 작은 글씨에 들어가는 번호 ("No.2996"). kicker를 주면 쓰이지 않는다 */
  numberLabel?: string;
  /** 이름 위의 작은 글씨를 통째로 바꾼다 ("피규어") */
  kicker?: string;
  name: string;
  /** 한글 이름이 있을 때만: 일본어 원래 이름 */
  nameJa: string | null;
  imageUrl: string | null;
  facts: { term: string; value: React.ReactNode }[];
  children?: React.ReactNode;
}) {
  const [failed, setFailed] = useState(false);
  return (
    <Wrap>
      <Photo>
        {imageUrl && !failed ? (
          <img src={imageUrl} alt="" referrerPolicy="no-referrer" onError={() => setFailed(true)} />
        ) : (
          "이미지 없음"
        )}
      </Photo>
      <div>
        <NumberLine>{kicker ?? `넨도로이드 ${numberLabel}`}</NumberLine>
        <Title lang={nameJa || kicker ? undefined : "ja"}>{name}</Title>
        {nameJa && <SubTitle lang="ja">{nameJa}</SubTitle>}
        <Facts>
          {facts.map((fact) => (
            <div key={fact.term} style={{ display: "contents" }}>
              <dt>{fact.term}</dt>
              <dd>{fact.value}</dd>
            </div>
          ))}
        </Facts>
        {children}
      </div>
    </Wrap>
  );
}

const OfferTable = styled.table`
  width: 100%;
  border-collapse: collapse;
  font-variant-numeric: tabular-nums;

  th,
  td {
    padding: 10px 4px;
    border-bottom: 1px solid var(--line);
    text-align: left;
    vertical-align: top;
  }

  th {
    color: var(--ink-soft);
    font-size: 0.8125rem;
    font-weight: 500;
  }

  td:last-child,
  th:last-child {
    text-align: right;
    white-space: nowrap;
  }

  a {
    text-decoration: underline;
    text-underline-offset: 3px;
  }

  small {
    display: block;
    color: var(--ink-soft);
  }
`;

export function OfferList({ offers }: { offers: NendoroidOffer[] }) {
  return (
    <OfferTable>
      <thead>
        <tr>
          <th scope="col">판매처</th>
          <th scope="col">상품</th>
          <th scope="col">가격</th>
        </tr>
      </thead>
      <tbody>
        {offers.map((offer) => (
          <tr key={offer.productId}>
            <td>{offer.source.name}</td>
            <td>
              <a href={offer.productUrl} target="_blank" rel="noopener noreferrer nofollow">
                {offer.title} ↗
              </a>
              <small>
                {offer.preorder ? "예약 · " : ""}
                <Link href={`/products/${offer.productId}`}>가격 변동</Link>
              </small>
            </td>
            <td>
              <strong>{formatPrice(offer.price)}</strong>
            </td>
          </tr>
        ))}
      </tbody>
    </OfferTable>
  );
}

const RecordBox = styled.form`
  display: grid;
  gap: 16px;
  max-width: 560px;
  padding: 20px;
  border: 2px solid var(--ink);
  border-radius: 12px;
  background: var(--shelf);

  fieldset {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin: 0;
    padding: 0;
    border: 0;
  }

  legend,
  label > span {
    display: block;
    margin-bottom: 4px;
    color: var(--ink-soft);
    font-size: 0.8125rem;
    font-weight: 500;
  }

  input[type="number"],
  input[type="date"],
  input[type="text"],
  textarea {
    width: 100%;
    padding: 8px 10px;
    border: 1px solid var(--line);
    border-radius: 8px;
    background: #fff;
    color: var(--ink);
    font: inherit;
  }

  textarea {
    min-height: 72px;
    resize: vertical;
  }
`;

const StatusChoice = styled.label<{ $color: string }>`
  cursor: pointer;

  input {
    position: absolute;
    opacity: 0;
  }

  b {
    display: block;
    padding: 8px 18px;
    border: 2px solid var(--line);
    border-radius: 8px;
    font-weight: 700;
  }

  input:checked + b {
    border-color: ${(p) => p.$color};
    background: ${(p) => p.$color};
    color: #fff;
  }

  input:focus-visible + b {
    outline: 2px solid var(--ink);
    outline-offset: 2px;
  }
`;

const Row = styled.div`
  display: grid;
  grid-template-columns: 90px 1fr 1fr;
  gap: 12px;

  @media (max-width: 480px) {
    grid-template-columns: 1fr 1fr;
  }
`;

const Buttons = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 10px;

  button {
    padding: 10px 18px;
    border: 2px solid var(--ink);
    border-radius: 8px;
    background: var(--ink);
    color: #fff;
    font: inherit;
    font-weight: 700;
    cursor: pointer;
  }

  button[data-quiet] {
    background: transparent;
    color: var(--ink);
  }
`;

const RecordMessage = styled.p<{ $tone: "ok" | "bad" }>`
  color: ${(p) => (p.$tone === "bad" ? "var(--sign)" : "var(--ink)")};
  font-weight: 500;
`;

const RecordHint = styled.p`
  max-width: 560px;
  margin-top: 12px;
  color: var(--ink-soft);
  font-size: 0.875rem;

  a {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
`;

export const BackupBox = styled.div`
  max-width: 640px;
  margin-top: 24px;
  padding: 16px 20px;
  border: 2px dashed var(--line);
  border-radius: 12px;
  color: var(--ink-soft);
  font-size: 0.9375rem;

  strong {
    display: block;
    color: var(--ink);
  }

  a {
    display: inline-block;
    margin-top: 10px;
    padding: 8px 16px;
    border-radius: 8px;
    background: var(--ink);
    color: #fff;
    font-weight: 700;
  }
`;

function intOrNull(value: FormDataEntryValue | null): number | null {
  const text = String(value ?? "").replace(/[,\s]/g, "");
  if (text === "") return null;
  const n = Number(text);
  return Number.isInteger(n) ? n : NaN;
}

/**
 * 보유·찜·예약과 수량·구매가·구매일·메모를 적는 폼.
 * 로그인 없이 이 브라우저에 저장한다. 로그인해 있으면 RecordSync가 계정에도 올린다.
 */
export function RecordPanel({ item }: { item: RecordItem }) {
  const record = useRecord(item.key);
  const [message, setMessage] = useState<{ text: string; tone: "ok" | "bad" } | null>(null);

  function save(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const status = RECORD_STATUSES.find((s) => s === form.get("status"));
    const quantity = intOrNull(form.get("quantity")) ?? 1;
    const pricePaid = intOrNull(form.get("pricePaid"));
    const purchasedOn = String(form.get("purchasedOn") ?? "");
    const memo = String(form.get("memo") ?? "").trim();
    const valid =
      status !== undefined &&
      quantity >= 1 &&
      quantity <= 99 &&
      (pricePaid === null || (pricePaid >= 0 && pricePaid <= 100_000_000)) &&
      (purchasedOn === "" || /^\d{4}-\d{2}-\d{2}$/.test(purchasedOn)) &&
      memo.length <= 500;
    if (!valid) {
      setMessage({ text: "저장하지 못했습니다. 수량은 1~99, 구매가는 0 이상으로 적어 주세요.", tone: "bad" });
      return;
    }
    saveLocalRecord(item, { status, quantity, pricePaid, purchasedOn: purchasedOn || null, memo: memo || null });
    setMessage({ text: "기록을 저장했습니다.", tone: "ok" });
  }

  function remove() {
    deleteLocalRecord(item.key);
    setMessage({ text: "기록을 지웠습니다.", tone: "ok" });
  }

  return (
    <>
      {/* 저장된 기록은 브라우저에서 읽으므로, 읽어 온 뒤 입력값을 다시 채우도록 key를 바꾼다. */}
      <RecordBox key={record?.updatedAt ?? "empty"} onSubmit={save}>
        <fieldset>
          <legend>상태</legend>
          {RECORD_STATUSES.map((status) => (
            <StatusChoice key={status} $color={RECORD_COLOR[status]}>
              <input type="radio" name="status" value={status} defaultChecked={(record?.status ?? "OWNED") === status} />
              <b>{RECORD_LABEL[status]}</b>
            </StatusChoice>
          ))}
        </fieldset>
        <Row>
          <label>
            <span>수량</span>
            <input type="number" name="quantity" min={1} max={99} defaultValue={record?.quantity ?? 1} />
          </label>
          <label>
            <span>개당 구매가 (원)</span>
            <input type="number" name="pricePaid" min={0} max={100000000} step={100} defaultValue={record?.pricePaid ?? ""} placeholder="예: 62000" />
          </label>
          <label>
            <span>구매일</span>
            <input type="date" name="purchasedOn" defaultValue={record?.purchasedOn ?? ""} />
          </label>
        </Row>
        <label>
          <span>메모</span>
          <textarea name="memo" maxLength={500} defaultValue={record?.memo ?? ""} placeholder="어디서 샀는지, 상태, 보관 위치 등" />
        </label>
        <Buttons>
          <button type="submit">{record ? "기록 고치기" : "기록 저장"}</button>
          {record && (
            <button type="button" onClick={remove} data-quiet>
              기록 삭제
            </button>
          )}
        </Buttons>
        {message && (
          <RecordMessage role="status" $tone={message.tone}>
            {message.text}
          </RecordMessage>
        )}
      </RecordBox>
      <RecordHint>
        <Link href="/collection">내 컬렉션 보기</Link>
      </RecordHint>
    </>
  );
}

const Tiles = styled.dl`
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;

  div {
    padding: 14px 16px;
    border: 1px solid var(--line);
    border-radius: 10px;
    background: var(--shelf);
  }

  dt {
    color: var(--ink-soft);
    font-size: 0.8125rem;
  }

  dd {
    margin: 2px 0 0;
    font-size: 1.5rem;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
  }

  small {
    margin-left: 6px;
    color: var(--ink-soft);
    font-size: 0.8125rem;
    font-weight: 400;
  }
`;

const Progress = styled.ul`
  display: grid;
  gap: 10px;
  max-width: 640px;
  margin-top: 24px;

  li {
    display: grid;
    grid-template-columns: minmax(0, 1fr) max-content;
    gap: 4px 12px;
    font-size: 0.9375rem;
  }

  span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  em {
    color: var(--ink-soft);
    font-style: normal;
    font-variant-numeric: tabular-nums;
  }

  i {
    grid-column: 1 / -1;
    height: 8px;
    overflow: hidden;
    border-radius: 4px;
    background: var(--line);
  }

  b {
    display: block;
    height: 100%;
    border-radius: 4px;
    background: ${RECORD_COLOR.OWNED};
  }
`;

export function StatsPanel({
  stats,
  nendoroidOwned,
}: {
  stats: CollectionStats;
  /** 보유한 넨도로이드 종 수. 수집률은 도감이 있는 넨도로이드로만 낸다 */
  nendoroidOwned: number;
}) {
  const percent = stats.catalogSize > 0 ? (nendoroidOwned / stats.catalogSize) * 100 : 0;
  return (
    <>
      <Tiles>
        <div>
          <dt>보유</dt>
          <dd>
            {formatCount(stats.ownedKinds)}종
            {stats.ownedQuantity !== stats.ownedKinds && <small>{formatCount(stats.ownedQuantity)}개</small>}
          </dd>
        </div>
        <div>
          <dt>넨도로이드 수집률</dt>
          <dd>
            {percent < 10 ? percent.toFixed(1) : Math.round(percent)}%<small>/ {formatCount(stats.catalogSize)}종</small>
          </dd>
        </div>
        <div>
          <dt>쓴 돈</dt>
          <dd>{formatPrice(stats.totalSpent)}</dd>
        </div>
        <div>
          <dt>찜</dt>
          <dd>{formatCount(stats.wish)}종</dd>
        </div>
        <div>
          <dt>예약</dt>
          <dd>{formatCount(stats.preorder)}종</dd>
        </div>
      </Tiles>
      {stats.series.length > 0 && (
        <Progress aria-label="넨도로이드 작품별 수집률">
          {stats.series.map((s) => (
            <li key={s.series}>
              <span>{s.series}</span>
              <em>
                {s.owned} / {s.total}
              </em>
              <i>
                <b style={{ width: `${s.total > 0 ? Math.min(100, (s.owned / s.total) * 100) : 0}%` }} />
              </i>
            </li>
          ))}
        </Progress>
      )}
    </>
  );
}

const Providers = styled.div`
  display: grid;
  gap: 12px;
  max-width: 360px;

  a {
    display: block;
    padding: 14px 18px;
    border: 2px solid var(--ink);
    border-radius: 10px;
    background: var(--shelf);
    font-weight: 700;
    text-align: center;
  }

  a:hover {
    background: var(--ink);
    color: #fff;
  }
`;

export function ProviderButtons({ providers, next }: { providers: { id: string; name: string }[]; next: string }) {
  return (
    <Providers>
      {providers.map((p) => (
        // 라우트 핸들러로 가는 전체 이동이라 Link가 아닌 a를 쓴다.
        <a key={p.id} href={`/auth/login/${p.id}?next=${encodeURIComponent(next)}`}>
          {p.name}로 로그인
        </a>
      ))}
    </Providers>
  );
}

const Account = styled.div`
  display: flex;
  flex: none;
  align-items: center;
  gap: 4px;
  font-size: 0.9375rem;

  a,
  button {
    padding: 8px 10px;
    border: 0;
    border-radius: 6px;
    background: none;
    color: inherit;
    font: inherit;
    white-space: nowrap;
    cursor: pointer;
  }

  a:hover,
  button:hover {
    background: rgba(255, 255, 255, 0.14);
  }
`;

export function AccountMenu({
  loggedIn,
  canLogin,
  admin = false,
}: {
  loggedIn: boolean;
  canLogin: boolean;
  admin?: boolean;
}) {
  return (
    <Account>
      {admin && <Link href="/admin">관리자</Link>}
      <Link href="/collection">내 컬렉션</Link>
      {loggedIn ? (
        <form action="/auth/logout" method="post">
          <button type="submit">로그아웃</button>
        </form>
      ) : (
        canLogin && <Link href="/login">로그인</Link>
      )}
    </Account>
  );
}

/** 관리자 첫 화면의 목록. */
export const AdminMenu = styled.ul`
  display: grid;
  max-width: 560px;

  a {
    display: flex;
    justify-content: space-between;
    gap: 16px;
    padding: 14px 4px;
    border-bottom: 1px solid var(--line);
    font-weight: 700;
  }

  a:hover {
    border-color: var(--ink);
  }

  span {
    color: var(--ink-soft);
    font-weight: 400;
    font-variant-numeric: tabular-nums;
  }
`;

const EditRows = styled.ul`
  display: grid;

  li {
    padding: 12px 0;
    border-bottom: 1px solid var(--line);
  }

  form {
    display: grid;
    grid-template-columns: 56px minmax(0, 1.2fr) minmax(0, 1fr) minmax(0, 1fr) max-content;
    gap: 12px;
    align-items: center;
  }

  img,
  i {
    display: block;
    width: 56px;
    height: 56px;
    border-radius: 8px;
    background: var(--shelf);
    object-fit: cover;
    object-position: top;
  }

  p {
    min-width: 0;
    font-size: 0.875rem;
    overflow-wrap: anywhere;
  }

  small {
    display: block;
    color: var(--ink-soft);
  }

  input[type="text"] {
    width: 100%;
    min-width: 0;
    padding: 8px 10px;
    border: 1px solid var(--line);
    border-radius: 8px;
    background: #fff;
    color: var(--ink);
    font: inherit;
  }

  button {
    padding: 8px 14px;
    border: 0;
    border-radius: 8px;
    background: var(--ink);
    color: #fff;
    font: inherit;
    font-weight: 700;
    cursor: pointer;
  }

  @media (max-width: 760px) {
    form {
      grid-template-columns: 56px minmax(0, 1fr);
    }

    input[type="text"],
    button {
      grid-column: 1 / -1;
    }
  }
`;

const SaveAll = styled.form`
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;

  button {
    padding: 10px 18px;
    border: 2px solid var(--ink);
    border-radius: 8px;
    background: transparent;
    color: var(--ink);
    font: inherit;
    font-weight: 700;
    cursor: pointer;
  }

  button:disabled {
    opacity: 0.5;
    cursor: default;
  }
`;

function SaveAllButton({ count }: { count: number }) {
  const { pending } = useFormStatus();
  return (
    <button type="submit" disabled={pending}>
      {pending ? "저장 중…" : `이 쪽 ${count}종 모두 확인`}
    </button>
  );
}

/** 관리자용: 한글 이름과 작품명을 한 줄씩 고친다. */
export function KoreanEditList({
  items,
  back,
  save,
  saveAll,
}: {
  items: NendoroidItem[];
  /** 저장 뒤 돌아올 목록의 쿼리스트링이나 넨도로이드 화면의 경로 */
  back: string;
  save: (form: FormData) => Promise<void>;
  /** 넘기면 이 쪽 전체를 한 번에 저장하는 버튼이 붙는다. 칸에 고쳐 적은 값까지 함께 저장한다 */
  saveAll?: (form: FormData) => Promise<void>;
}) {
  const rows = useRef<HTMLUListElement>(null);
  const submitAll = async () => {
    const all = new FormData();
    all.set("back", back);
    for (const form of rows.current?.querySelectorAll("form") ?? []) {
      const row = new FormData(form);
      for (const name of ["number", "nameKo", "seriesKo"]) all.append(name, row.get(name) ?? "");
    }
    await saveAll?.(all);
  };

  return (
    <>
    <EditRows ref={rows}>
      {items.map((n) => (
        <li key={n.number}>
          <form action={save}>
            <input type="hidden" name="number" value={n.number} />
            <input type="hidden" name="back" value={back} />
            {n.imageUrl ? <img src={n.imageUrl} alt="" loading="lazy" referrerPolicy="no-referrer" /> : <i />}
            <p>
              <strong>{nendoroidNumberLabel(n.number)}</strong> <span lang="ja">{n.nameJa}</span>
              <small lang={n.nameKo ? undefined : "ja"}>{n.series}</small>
              {n.koGuessed && <small>번역 · 아직 확인 안 함</small>}
            </p>
            <input type="text" name="nameKo" defaultValue={n.nameKo ?? ""} maxLength={200} placeholder="한글 이름" aria-label={`${n.number} 한글 이름`} />
            <input type="text" name="seriesKo" defaultValue={n.nameKo ? (n.series ?? "") : ""} maxLength={200} placeholder="한글 작품명" aria-label={`${n.number} 한글 작품명`} />
            <button type="submit">저장</button>
          </form>
        </li>
      ))}
    </EditRows>
      {saveAll && (
        <SaveAll action={submitAll}>
          <SaveAllButton count={items.length} />
        </SaveAll>
      )}
    </>
  );
}

const GenderRows = styled.ul`
  display: grid;

  li {
    padding: 10px 0;
    border-bottom: 1px solid var(--line);
  }

  form {
    display: grid;
    grid-template-columns: 56px minmax(0, 1fr) max-content;
    gap: 12px;
    align-items: center;
  }

  img,
  i {
    display: block;
    width: 56px;
    height: 56px;
    border-radius: 8px;
    background: var(--shelf);
    object-fit: cover;
    object-position: top;
  }

  p {
    min-width: 0;
    font-size: 0.875rem;
    overflow-wrap: anywhere;
  }

  small {
    display: block;
    color: var(--ink-soft);
  }

  div {
    display: flex;
    gap: 6px;
  }

  button {
    min-width: 52px;
    padding: 8px 12px;
    border: 2px solid var(--line);
    border-radius: 8px;
    background: #fff;
    color: var(--ink);
    font: inherit;
    font-weight: 700;
    cursor: pointer;
  }

  button[aria-pressed="true"] {
    border-color: var(--ink);
    background: var(--ink);
    color: #fff;
  }

  button[value="NONE"] {
    font-weight: 400;
    color: var(--ink-soft);
  }

  @media (max-width: 640px) {
    form {
      grid-template-columns: 56px minmax(0, 1fr);
    }

    div {
      grid-column: 1 / -1;
    }
  }
`;

/** 관리자용: 성별을 버튼 한 번으로 적는 목록. */
export function GenderEditList({
  items,
  back,
  save,
}: {
  items: NendoroidItem[];
  /** 저장 뒤 돌아올 목록의 쿼리스트링 */
  back: string;
  save: (form: FormData) => Promise<void>;
}) {
  return (
    <GenderRows>
      {items.map((n) => (
        <li key={n.number}>
          <form action={save}>
            <input type="hidden" name="number" value={n.number} />
            <input type="hidden" name="back" value={back} />
            {n.imageUrl ? <img src={n.imageUrl} alt="" loading="lazy" referrerPolicy="no-referrer" /> : <i />}
            <p>
              <strong>{nendoroidNumberLabel(n.number)}</strong> <span lang={n.nameKo ? undefined : "ja"}>{n.name}</span>
              <small lang={n.nameKo ? undefined : "ja"}>{n.series}</small>
              {n.genderGuessed && <small>추정값 · 아직 확인 안 함</small>}
            </p>
            <div role="group" aria-label={`${n.number} 성별`}>
              {NENDOROID_GENDERS.map((g) => (
                <button key={g} type="submit" name="gender" value={g} aria-pressed={n.gender === g}>
                  {GENDER_LABEL[g]}
                </button>
              ))}
              {n.gender && (
                <button type="submit" name="gender" value="NONE">
                  지움
                </button>
              )}
            </div>
          </form>
        </li>
      ))}
    </GenderRows>
  );
}

/** 관리자용: 작품의 장르를 버튼 한 번으로 정하는 목록. */
export function GenreEditList({
  items,
  back,
  save,
}: {
  items: WorkSummary[];
  /** 저장 뒤 돌아올 목록의 쿼리스트링 */
  back: string;
  save: (form: FormData) => Promise<void>;
}) {
  return (
    <GenderRows>
      {items.map((w) => (
        <li key={w.id}>
          <form action={save}>
            <input type="hidden" name="id" value={w.id} />
            <input type="hidden" name="back" value={back} />
            {w.imageUrl ? <img src={w.imageUrl} alt="" loading="lazy" referrerPolicy="no-referrer" /> : <i />}
            <p>
              <Link href={`/works/${w.id}`}>
                <strong>{w.title}</strong>
              </Link>
              <small>상품 {formatCount(w.productCount)}개</small>
              {w.genreGuessed && <small>추정값 · 아직 확인 안 함</small>}
            </p>
            <div role="group" aria-label={`${w.title} 장르`} style={{ flexWrap: "wrap" }}>
              {WORK_GENRES.map((g) => (
                <button key={g} type="submit" name="genre" value={g} aria-pressed={w.genre === g}>
                  {GENRE_LABEL[g]}
                </button>
              ))}
              {w.genre && (
                <button type="submit" name="genre" value="NONE">
                  지움
                </button>
              )}
            </div>
          </form>
        </li>
      ))}
    </GenderRows>
  );
}

const FilterBar = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 40px 0 20px;

  button {
    padding: 6px 14px;
    border: 2px solid var(--line);
    border-radius: 999px;
    background: none;
    color: var(--ink);
    font: inherit;
    font-size: 0.9375rem;
    cursor: pointer;
  }

  button[aria-pressed="true"] {
    border-color: var(--ink);
    background: var(--ink);
    color: #fff;
    font-weight: 700;
  }
`;

const MoreButton = styled.button`
  display: block;
  margin: 32px auto 0;
  padding: 10px 24px;
  border: 2px solid var(--ink);
  border-radius: 8px;
  background: none;
  color: var(--ink);
  font: inherit;
  font-weight: 700;
  cursor: pointer;
`;

const EmptyBox = styled.div`
  padding: 32px 20px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--shelf);
  color: var(--ink-soft);

  strong {
    display: block;
    color: var(--ink);
  }

  a {
    text-decoration: underline;
    text-underline-offset: 3px;
  }
`;

function recordNote(record: LocalRecord): string | undefined {
  const parts = [
    record.quantity > 1 ? `${record.quantity}개` : null,
    record.pricePaid !== null ? formatPrice(record.pricePaid) : null,
    record.purchasedOn,
  ].filter(Boolean);
  return parts.length > 0 ? parts.join(" · ") : undefined;
}

const PAGE = 60;
const KINDS: RecordKind[] = ["nendoroid", "figure"];

/** 이 브라우저에 적어 둔 기록 전체(넨도로이드와 피규어): 통계와 목록. */
export function MyCollection({
  catalogSize,
  seriesTotals,
}: {
  /** 넨도로이드 도감의 전체 종 수 */
  catalogSize: number;
  /** 작품명 → 그 작품의 넨도로이드 수 */
  seriesTotals: Record<string, number>;
}) {
  const all = useAllRecords();
  const [status, setStatus] = useState<RecordStatus | null>(null);
  const [kind, setKind] = useState<RecordKind | null>(null);
  const [shown, setShown] = useState(PAGE);

  const records = useMemo(
    () =>
      Object.values(all)
        .filter((r) => !r.deleted)
        .sort((a, b) => b.updatedAt.localeCompare(a.updatedAt)),
    [all],
  );

  const { stats, nendoroidOwned } = useMemo(() => {
    const owned = records.filter((r) => r.status === "OWNED");
    const ownedNendoroids = owned.filter((r) => r.item.kind === "nendoroid");
    const bySeries = new Map<string, number>();
    for (const r of ownedNendoroids) {
      if (r.item.series) bySeries.set(r.item.series, (bySeries.get(r.item.series) ?? 0) + 1);
    }
    const stats: CollectionStats = {
      ownedKinds: owned.length,
      ownedQuantity: owned.reduce((sum, r) => sum + r.quantity, 0),
      wish: records.filter((r) => r.status === "WISH").length,
      preorder: records.filter((r) => r.status === "PREORDER").length,
      totalSpent: owned.reduce((sum, r) => sum + (r.pricePaid ?? 0) * r.quantity, 0),
      catalogSize,
      series: [...bySeries]
        .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0]))
        .slice(0, 10)
        .map(([series, count]) => ({ series, owned: count, total: Math.max(seriesTotals[series] ?? 0, count) })),
    };
    return { stats, nendoroidOwned: ownedNendoroids.length };
  }, [records, catalogSize, seriesTotals]);

  const ofKind = kind ? records.filter((r) => r.item.kind === kind) : records;
  const visible = status ? ofKind.filter((r) => r.status === status) : ofKind;
  const pick = (run: () => void) => () => {
    run();
    setShown(PAGE);
  };

  return (
    <>
      <StatsPanel stats={stats} nendoroidOwned={nendoroidOwned} />
      <FilterBar role="group" aria-label="종류로 거르기">
        <button type="button" aria-pressed={kind === null} onClick={pick(() => setKind(null))}>
          전체 {records.length}
        </button>
        {KINDS.map((k) => (
          <button key={k} type="button" aria-pressed={kind === k} onClick={pick(() => setKind(k))}>
            {RECORD_KIND_LABEL[k]} {records.filter((r) => r.item.kind === k).length}
          </button>
        ))}
      </FilterBar>
      <FilterBar role="group" aria-label="상태로 거르기" style={{ marginTop: 10 }}>
        <button type="button" aria-pressed={status === null} onClick={pick(() => setStatus(null))}>
          모든 상태
        </button>
        {RECORD_STATUSES.map((s) => (
          <button key={s} type="button" aria-pressed={status === s} onClick={pick(() => setStatus(s))}>
            {RECORD_LABEL[s]} {ofKind.filter((r) => r.status === s).length}
          </button>
        ))}
      </FilterBar>
      {visible.length === 0 ? (
        <EmptyBox>
          <strong>{records.length === 0 ? "아직 기록이 없습니다" : "조건에 맞는 기록이 없습니다"}</strong>
          <Link href="/nendoroids">넨도 도감</Link> · <Link href="/figures">피규어 도감</Link>
        </EmptyBox>
      ) : (
        <>
          <NendoroidGrid>
            {visible.slice(0, shown).map((record) => (
              <CollectCard key={record.item.key} item={record.item} note={recordNote(record)} />
            ))}
          </NendoroidGrid>
          {visible.length > shown && (
            <MoreButton type="button" onClick={() => setShown((n) => n + PAGE)}>
              더 보기 ({visible.length - shown}개 남음)
            </MoreButton>
          )}
        </>
      )}
    </>
  );
}

const StatusLine = styled.p<{ $bad?: boolean }>`
  min-height: 1.6em;
  margin-top: 8px;
  color: ${(p) => (p.$bad ? "var(--sign)" : "var(--ink)")};
  font-weight: 500;
`;

/** 계정 백업이 지금 어떤 상태인지. 로그인한 사용자의 "내 컬렉션"에만 나온다. */
export function BackupStatus() {
  const state = useSyncState();
  const pending = Object.values(useAllRecords()).filter((r) => r.dirty).length;
  return (
    <StatusLine role="status" $bad={state === "error"}>
      {state === "syncing" ? (
        <>
          <Spinner aria-hidden /> 백업하는 중…
        </>
      ) : state === "error" ? (
        "백업하지 못했습니다."
      ) : pending > 0 ? (
        <>
          <Spinner aria-hidden /> 바뀐 기록 {pending}건을 곧 백업합니다…
        </>
      ) : state === "done" ? (
        "✓ 모두 백업됐습니다."
      ) : (
        ""
      )}
    </StatusLine>
  );
}
