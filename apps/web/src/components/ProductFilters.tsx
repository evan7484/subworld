"use client";

import Form from "next/form";
import Link from "next/link";
import styled from "styled-components";
import { formatCount } from "@/lib/format";
import { filterQuery, hasFilters, type ProductFilters as Filters } from "@/lib/filters";
import { FIGURE_CLASSES, FIGURE_CLASS_LABEL, GENRE_LABEL, WORK_GENRES, type FilterOption } from "@/lib/types";

const Panel = styled(Form)`
  display: flex;
  flex-wrap: wrap;
  align-items: end;
  gap: 12px 16px;
  margin-top: 16px;
  padding: 16px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--shelf);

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

  @media (max-width: 640px) {
    label {
      flex: 1 1 40%;
    }

    select {
      max-width: none;
      width: 100%;
    }

    input {
      width: 100%;
    }
  }
`;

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
 * 선택 상자는 고르는 즉시 적용되고, 가격은 "적용"을 눌러야 한다.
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
  const submitOnChange = (event: React.ChangeEvent<HTMLSelectElement>) => event.currentTarget.form?.requestSubmit();
  // 선택지에 없는 값이 주소로 들어와도 무엇이 걸렸는지 보이게 한다.
  const withCurrent = (options: FilterOption[], value: string | undefined) =>
    value && !options.some((o) => o.value === value) ? [{ value, label: value, count: 0 }, ...options] : options;

  return (
    <Panel action={action} aria-label="상품 조건">
      {Object.entries(keep).map(([name, value]) =>
        value ? <input key={name} type="hidden" name={name} value={value} /> : null,
      )}
      {show.genre && (
        <label>
          장르
          <select name="genre" defaultValue={current.genre ?? ""} data-on={!!current.genre} onChange={submitOnChange}>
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
          <select name="cls" defaultValue={current.cls ?? ""} data-on={!!current.cls} onChange={submitOnChange}>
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
          <select name="maker" defaultValue={current.maker ?? ""} data-on={!!current.maker} onChange={submitOnChange}>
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
          <select name="shop" defaultValue={current.shop ?? ""} data-on={!!current.shop} onChange={submitOnChange}>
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
      <Actions>
        <button type="submit">적용</button>
        {hasFilters(filters) && <Link href={clearHref}>조건 지우기</Link>}
      </Actions>
    </Panel>
  );
}
