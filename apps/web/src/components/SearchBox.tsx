"use client";

import Link from "next/link";
import { useId, useRef, useState } from "react";
import styled from "styled-components";
import { buildIndex, suggest, type NameRow, type Suggestion } from "@/lib/suggest";

type Index = ReturnType<typeof buildIndex>;

const List = styled.div`
  position: absolute;
  z-index: 20;
  top: calc(100% + 8px);
  left: 0;
  width: max(100%, 320px);
  max-height: min(440px, 55svh);
  overflow-y: auto;
  padding: 6px;
  border: 1px solid var(--line);
  border-radius: 12px;
  background: var(--shelf);
  box-shadow: 0 10px 32px rgba(23, 26, 58, 0.28);
  color: var(--ink);

  a {
    display: flex;
    align-items: baseline;
    justify-content: space-between;
    gap: 12px;
    padding: 9px 10px;
    border-radius: 8px;
    font-size: 0.9375rem;
  }

  a:hover,
  a[aria-selected="true"] {
    background: var(--paper);
  }

  a > span {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  small {
    flex: none;
    max-width: 45%;
    overflow: hidden;
    color: var(--ink-soft);
    font-size: 0.8125rem;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  /* 로고 아래까지 넓혀 이름이 덜 잘리게 한다 */
  @media (max-width: 640px) {
    left: -44px;
    width: calc(100% + 44px);
  }
`;

let loading: Promise<Index> | null = null;

/** 처음 검색창을 누를 때 한 번만 받는다. 실패하면 다음에 누를 때 다시 받는다. */
function load(): Promise<Index> {
  loading ??= fetch("/suggest")
    .then((res) => (res.ok ? (res.json() as Promise<NameRow[]>) : Promise.reject(new Error(String(res.status)))))
    .then(buildIndex)
    .catch((error) => {
      loading = null;
      throw error;
    });
  return loading;
}

/** 헤더 검색창의 입력칸과 추천 목록. 목록은 가장 가까운 position: relative 상자(검색 폼) 아래에 붙는다. */
export default function SearchBox() {
  const [index, setIndex] = useState<Index | null>(null);
  const [value, setValue] = useState("");
  const [open, setOpen] = useState(false);
  const [active, setActive] = useState(-1);
  const input = useRef<HTMLInputElement>(null);
  const list = useRef<HTMLDivElement>(null);
  const id = useId();

  const items: Suggestion[] = open && index ? suggest(index, value) : [];
  const shown = items.length > 0;

  function prepare() {
    setOpen(true);
    if (!index) load().then(setIndex, () => {});
  }

  function close() {
    setOpen(false);
    setActive(-1);
  }

  function onKeyDown(event: React.KeyboardEvent<HTMLInputElement>) {
    // 한글을 조합하는 중의 Enter와 화살표는 글자를 끝내는 데 쓰인다.
    if (event.nativeEvent.isComposing) return;
    if (event.key === "Escape" && shown) {
      event.preventDefault();
      close();
    } else if ((event.key === "ArrowDown" || event.key === "ArrowUp") && shown) {
      event.preventDefault();
      // -1은 입력칸 자체다. 끝에서 더 가면 입력칸으로 돌아온다.
      const count = items.length + 1;
      const next = ((active + 1 + (event.key === "ArrowDown" ? 1 : -1) + count) % count) - 1;
      setActive(next);
      list.current?.children[next]?.scrollIntoView({ block: "nearest" });
    } else if (event.key === "Enter" && shown && active >= 0) {
      event.preventDefault();
      (list.current?.children[active] as HTMLElement | undefined)?.click();
    } else if (event.key === "Enter") {
      close();
    }
  }

  return (
    <>
      <input
        ref={input}
        type="search"
        name="q"
        placeholder="작품명, 상품명"
        aria-label="검색어"
        required
        autoComplete="off"
        role="combobox"
        aria-autocomplete="list"
        aria-expanded={shown}
        aria-controls={id}
        aria-activedescendant={active >= 0 ? `${id}-${active}` : undefined}
        value={value}
        onChange={(event) => {
          setValue(event.target.value);
          setActive(-1);
          prepare();
        }}
        onFocus={prepare}
        onBlur={close}
        onKeyDown={onKeyDown}
      />
      {shown && (
        // 누르는 순간 입력칸이 초점을 잃으면 목록이 먼저 닫힌다.
        <List ref={list} id={id} role="listbox" aria-label="추천 검색어" onMouseDown={(event) => event.preventDefault()}>
          {items.map((item, i) => (
            <Link
              key={item.href}
              id={`${id}-${i}`}
              role="option"
              aria-selected={i === active}
              tabIndex={-1}
              prefetch={false}
              href={item.href}
              onClick={() => {
                setValue(item.work ? item.label : "");
                close();
                input.current?.blur();
              }}
            >
              <span>{item.label}</span>
              <small>{item.work ?? "작품"}</small>
            </Link>
          ))}
        </List>
      )}
    </>
  );
}
