"use client";

import Form from "next/form";
import Link from "next/link";
import { useId, useRef } from "react";
import styled from "styled-components";
import { formatCount, formatPrice, hrefWith } from "@/lib/format";
import { filterQuery, hasFilters, type ProductFilters as Filters } from "@/lib/filters";
import { FIGURE_CLASSES, FIGURE_CLASS_LABEL, GENRE_LABEL, WORK_GENRES, type FilterOption } from "@/lib/types";

/** 조건 칸의 공통 모양. 넓은 화면의 판과 휴대폰의 시트가 함께 쓴다. */
const Fields = styled(Form)`

  label,
  fieldset {
    display: grid;
    gap: 4px;
    min-width: 0;
    margin: 0;
    padding: 0;
    border: 0;
    color: var(--ink-soft);
    font-size: 0.8125rem;
  }

  legend {
    padding: 0;
    margin-bottom: 4px;
  }

  select,
  input {
    height: 40px;
    padding: 0 10px;
    border: 2px solid var(--line);
    border-radius: 8px;
    background: #fff;
    color: var(--ink);
    font: inherit;
    font-size: 0.9375rem;
  }

  select {
    max-width: 200px;
  }

  input {
    width: 112px;
  }

  select:focus-visible,
  input:focus-visible {
    border-color: var(--ink);
    outline: 0;
  }

  /* 걸려 있는 조건은 테두리로 드러낸다. */
  select[data-on="true"],
  input[data-on="true"] {
    border-color: var(--ink);
    font-weight: 700;
  }
`;

const Panel = styled(Fields)`
  display: flex;
  flex-wrap: wrap;
  align-items: end;
  gap: 12px 16px;
  margin-top: 16px;
  padding: 16px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--shelf);

  @media (max-width: 640px) {
    display: none;
  }
`;

/** 휴대폰: 필터 버튼과 지금 걸린 조건. */
const Bar = styled.div`
  display: none;

  @media (max-width: 640px) {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-top: 16px;
  }
`;

const OpenButton = styled.button`
  display: flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 16px;
  border: 2px solid var(--ink);
  border-radius: 8px;
  background: var(--shelf);
  font-weight: 700;
  cursor: pointer;
`;

const Applied = styled(Link)`
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  height: 40px;
  padding: 0 12px;
  border-radius: 8px;
  background: var(--ink);
  color: #fff;
  font-size: 0.9375rem;

  span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  svg {
    flex: none;
  }
`;

/** 휴대폰에서 아래에서 올라오는 조건 시트. */
const Sheet = styled.dialog`
  width: 100%;
  max-width: none;
  max-height: 88dvh;
  margin: auto 0 0;
  padding: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  border: 0;
  border-radius: 16px 16px 0 0;
  background: var(--shelf);
  color: var(--ink);

  &::backdrop {
    background: rgba(23, 26, 58, 0.55);
  }

  &[open] {
    transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1);

    @starting-style {
      transform: translateY(100%);
    }
  }

  /* 열어 둔 채 화면을 넓히면 같은 조건이 두 벌 보이지 않게 한다 */
  @media (min-width: 641px) {
    display: none;
  }
`;

const SheetHead = styled.div`
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 8px 4px 20px;

  h2 {
    font-size: 1.125rem;
    font-weight: 700;
  }

  button {
    display: grid;
    place-items: center;
    width: 44px;
    height: 44px;
    border: 0;
    background: none;
    cursor: pointer;
  }
`;

const SheetForm = styled(Fields)`
  display: grid;
  gap: 16px;
  padding: 4px 20px 0;

  select,
  input:not([type="hidden"]) {
    width: 100%;
    max-width: none;
    height: 48px;
    /* 16px보다 작으면 아이폰이 입력할 때 화면을 확대한다 */
    font-size: 1rem;
  }
`;

const SheetActions = styled.div`
  position: sticky;
  bottom: 0;
  display: flex;
  align-items: center;
  gap: 16px;
  margin: 4px -20px 0;
  padding: 12px 20px calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--line);
  background: var(--shelf);

  a {
    flex: none;
    color: var(--ink-soft);
    text-decoration: underline;
    text-underline-offset: 4px;
  }

  button {
    flex: 1;
    height: 48px;
    border: 0;
    border-radius: 8px;
    background: var(--ink);
    color: #fff;
    font-weight: 700;
    cursor: pointer;
  }
`;

function Cross({ size }: { size: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 12 12" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden>
      <path d="m2 2 8 8M10 2l-8 8" />
    </svg>
  );
}

const PriceRange = styled.div`
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--ink-soft);
`;

const Actions = styled.div`
  display: flex;
  align-items: center;
  gap: 12px;

  button {
    height: 40px;
    padding: 0 18px;
    border: 2px solid var(--ink);
    border-radius: 8px;
    background: var(--ink);
    color: #fff;
    font: inherit;
    font-weight: 700;
    cursor: pointer;
  }

  a {
    color: var(--ink-soft);
    font-size: 0.9375rem;
    text-decoration: underline;
    text-underline-offset: 4px;
  }

  a:hover {
    color: var(--ink);
  }
`;

/**
 * 상품 목록의 조건: 장르, 피규어 분류, 제조사, 쇼핑몰, 가격대.
 * 넓은 화면에서는 선택 상자를 고르는 즉시 적용하고, 가격은 "적용"을 눌러야 한다.
 * 휴대폰에서는 "필터"로 여는 시트에서 한꺼번에 고르고 "적용"을 누른다.
 *
 * @param keep 조건을 바꿔도 유지할 쿼리 (검색어, 종류, 정렬 등). 쪽 번호는 넣지 않는다
 * @param show 이 화면에서 뜻이 있는 조건만 켠다 (작품 화면에는 장르가 필요 없다)
 */
export default function ProductFilters({
  action,
  keep,
  clearHref,
  filters,
  makers,
  shops,
  show,
}: {
  action: string;
  keep: Record<string, string | undefined>;
  clearHref: string;
  filters: Filters;
  makers: FilterOption[];
  shops: FilterOption[];
  show: { genre: boolean; figureClass: boolean };
}) {
  const current = filterQuery(filters);
  const sheet = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  // 선택지에 없는 값이 주소로 들어와도 무엇이 걸렸는지 보이게 한다.
  const withCurrent = (options: FilterOption[], value: string | undefined) =>
    value && !options.some((o) => o.value === value) ? [{ value, label: value, count: 0 }, ...options] : options;

  const labelOf = (options: FilterOption[], value: string) => options.find((o) => o.value === value)?.label ?? value;
  const applied: { text: string; drop: string[] }[] = [];
  if (filters.genre) applied.push({ text: GENRE_LABEL[filters.genre], drop: ["genre"] });
  if (show.figureClass && filters.figureClass) applied.push({ text: FIGURE_CLASS_LABEL[filters.figureClass], drop: ["cls"] });
  if (filters.maker) applied.push({ text: labelOf(makers, filters.maker), drop: ["maker"] });
  if (filters.shop) applied.push({ text: labelOf(shops, filters.shop), drop: ["shop"] });
  if (filters.minPrice !== undefined || filters.maxPrice !== undefined) {
    const from = filters.minPrice !== undefined ? formatPrice(filters.minPrice) : "";
    const to = filters.maxPrice !== undefined ? formatPrice(filters.maxPrice) : "";
    applied.push({ text: from && to ? `${from} ~ ${to}` : from ? `${from} 이상` : `${to} 이하`, drop: ["min", "max"] });
  }
  const without = (names: string[]) =>
    hrefWith(action, { ...keep, ...current }, Object.fromEntries(names.map((name) => [name, undefined])));
  // 입력칸은 처음 값만 읽으므로, 조건이 바뀌면 새로 그려 맞춘다.
  const formKey = JSON.stringify([keep, current]);

  const fields = (onChange?: React.ChangeEventHandler<HTMLSelectElement>) => (
    <>
      {Object.entries(keep).map(([name, value]) =>
        value ? <input key={name} type="hidden" name={name} value={value} /> : null,
      )}
      {show.genre && (
        <label>
          장르
          <select name="genre" defaultValue={current.genre ?? ""} data-on={!!current.genre} onChange={onChange}>
            <option value="">전체</option>
            {WORK_GENRES.map((g) => (
              <option key={g} value={g.toLowerCase()}>
                {GENRE_LABEL[g]}
              </option>
            ))}
          </select>
        </label>
      )}
      {show.figureClass && (
        <label>
          피규어 분류
          <select name="cls" defaultValue={current.cls ?? ""} data-on={!!current.cls} onChange={onChange}>
            <option value="">전체</option>
            {FIGURE_CLASSES.map((c) => (
              <option key={c} value={c.toLowerCase()}>
                {FIGURE_CLASS_LABEL[c]}
              </option>
            ))}
          </select>
        </label>
      )}
      {(makers.length > 0 || current.maker) && (
        <label>
          제조사
          <select name="maker" defaultValue={current.maker ?? ""} data-on={!!current.maker} onChange={onChange}>
            <option value="">전체</option>
            {withCurrent(makers, current.maker).map((m) => (
              <option key={m.value} value={m.value}>
                {m.label} ({formatCount(m.count)})
              </option>
            ))}
          </select>
        </label>
      )}
      {(shops.length > 1 || current.shop) && (
        <label>
          쇼핑몰
          <select name="shop" defaultValue={current.shop ?? ""} data-on={!!current.shop} onChange={onChange}>
            <option value="">전체</option>
            {withCurrent(shops, current.shop).map((s) => (
              <option key={s.value} value={s.value}>
                {s.label} ({formatCount(s.count)})
              </option>
            ))}
          </select>
        </label>
      )}
      <fieldset>
        <legend>가격 (원)</legend>
        <PriceRange>
          <input
            name="min"
            inputMode="numeric"
            pattern="[0-9,]*"
            defaultValue={current.min ?? ""}
            data-on={!!current.min}
            placeholder="최소"
            aria-label="최소 가격"
          />
          ~
          <input
            name="max"
            inputMode="numeric"
            pattern="[0-9,]*"
            defaultValue={current.max ?? ""}
            data-on={!!current.max}
            placeholder="최대"
            aria-label="최대 가격"
          />
        </PriceRange>
      </fieldset>
    </>
  );

  return (
    <>
      <Panel key={formKey} action={action} aria-label="상품 조건">
        {fields((event) => event.currentTarget.form?.requestSubmit())}
        <Actions>
          <button type="submit">적용</button>
          {hasFilters(filters) && <Link href={clearHref}>조건 지우기</Link>}
        </Actions>
      </Panel>
      <Bar>
        <OpenButton type="button" aria-haspopup="dialog" onClick={() => sheet.current?.showModal()}>
          <svg width="16" height="16" viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden>
            <path d="M1.5 4h13M4 8h8M6.5 12h3" />
          </svg>
          필터
        </OpenButton>
        {applied.map((a) => (
          <Applied key={a.drop[0]} href={without(a.drop)} aria-label={`${a.text} 조건 빼기`}>
            <span>{a.text}</span>
            <Cross size={10} />
          </Applied>
        ))}
      </Bar>
      <Sheet
        ref={sheet}
        aria-labelledby={titleId}
        // 시트 바깥(배경)을 누르면 닫는다. 안쪽을 누르면 target이 자식이다.
        onClick={(event) => event.target === event.currentTarget && event.currentTarget.close()}
        // 적용하지 않고 닫으면 고르던 값을 되돌린다.
        onClose={(event) => event.currentTarget.querySelector("form")?.reset()}
      >
        <SheetHead>
          <h2 id={titleId}>필터</h2>
          <button type="button" aria-label="닫기" onClick={() => sheet.current?.close()}>
            <Cross size={16} />
          </button>
        </SheetHead>
        <SheetForm key={formKey} action={action} onSubmit={() => sheet.current?.close()}>
          {fields()}
          <SheetActions>
            {hasFilters(filters) && (
              <Link href={clearHref} onClick={() => sheet.current?.close()}>
                조건 지우기
              </Link>
            )}
            <button type="submit">적용</button>
          </SheetActions>
        </SheetForm>
      </Sheet>
    </>
  );
}
