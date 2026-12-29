"use client";

import Link from "next/link";
import styled, { keyframes } from "styled-components";

export const Main = styled.main`
  width: min(100%, var(--page-width));
  margin: 0 auto;
  padding: 0 var(--gutter) 96px;
`;

export const Section = styled.section`
  margin-top: 64px;
  /* 붙어 있는 헤더에 가리지 않게 */
  scroll-margin-top: 112px;
`;

export const SectionHead = styled.div`
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 2px solid var(--ink);
`;

export const SectionTitle = styled.h2`
  font-family: var(--font-display);
  font-weight: 400;
  font-size: 1.75rem;
  line-height: 1.2;
`;

export const MoreLink = styled(Link)`
  flex: none;
  font-size: 0.9375rem;
  font-weight: 500;
  color: var(--sign);
  text-decoration: underline;
  text-underline-offset: 4px;

  &:hover {
    text-decoration-thickness: 2px;
  }
`;

export const PageHead = styled.header`
  padding: 48px 0 8px;

  @media (max-width: 640px) {
    padding-top: 28px;
  }
`;

export const PageTitle = styled.h1`
  font-family: var(--font-display);
  font-weight: 400;
  font-size: clamp(2rem, 5vw, 3rem);
  line-height: 1.15;
`;

export const PageMeta = styled.p`
  margin-top: 8px;
  color: var(--ink-soft);
`;

export const ProductGrid = styled.ul`
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 32px 20px;

  @media (max-width: 480px) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 28px 12px;
  }
`;

/** 첫 화면의 상품 줄. 휴대폰에서는 길게 쌓지 않고 옆으로 민다. */
export const ProductShelf = styled(ProductGrid)`
  @media (max-width: 640px) {
    grid-auto-columns: 44%;
    grid-auto-flow: column;
    grid-template-columns: none;
    margin: -4px calc(-1 * var(--gutter)) 0;
    padding: 4px var(--gutter);
    overflow-x: auto;
    scroll-padding: 0 var(--gutter);
    scroll-snap-type: x proximity;
    scrollbar-width: none;

    > li {
      scroll-snap-align: start;
    }
  }
`;

export const WorkGrid = styled.ul`
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 24px 16px;

  @media (max-width: 480px) {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
`;

export const Notice = styled.div`
  padding: 40px 24px;
  border: 2px dashed var(--line);
  border-radius: 12px;
  color: var(--ink-soft);
  text-align: center;

  strong {
    display: block;
    margin-bottom: 4px;
    color: var(--ink);
    font-size: 1.125rem;
  }

  a {
    color: var(--sign);
    text-decoration: underline;
    text-underline-offset: 4px;
  }
`;

export const Toolbar = styled.div`
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px 24px;
  margin: 24px 0;
`;

export const SortList = styled.ul`
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
  font-size: 0.9375rem;
`;

export const SortLink = styled(Link)<{ $active: boolean }>`
  padding: 4px 0;
  color: ${(p) => (p.$active ? "var(--ink)" : "var(--ink-soft)")};
  font-weight: ${(p) => (p.$active ? 700 : 400)};
  border-bottom: 2px solid ${(p) => (p.$active ? "var(--ink)" : "transparent")};

  &:hover {
    color: var(--ink);
  }
`;

export const ChipList = styled.ul`
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
`;

/** 휴대폰에서는 여러 줄로 쌓지 않고 옆으로 넘기는 한 줄. */
export const ChipRow = styled(ChipList)`
  @media (max-width: 640px) {
    flex-wrap: nowrap;
    margin-inline: calc(-1 * var(--gutter));
    padding-inline: var(--gutter);
    overflow-x: auto;
    scrollbar-width: none;

    li {
      flex: none;
    }
  }
`;

export const Chip = styled(Link)<{ $active: boolean }>`
  display: block;
  padding: 5px 14px;
  border: 2px solid ${(p) => (p.$active ? "var(--ink)" : "var(--line)")};
  border-radius: 999px;
  background: ${(p) => (p.$active ? "var(--ink)" : "transparent")};
  color: ${(p) => (p.$active ? "#fff" : "var(--ink)")};
  font-size: 0.9375rem;
  font-weight: ${(p) => (p.$active ? 700 : 400)};

  &:hover {
    border-color: var(--ink);
  }
`;

const shimmer = keyframes`
  from { background-position: 200% 0; }
  to { background-position: -200% 0; }
`;

const spin = keyframes`
  to { transform: rotate(360deg); }
`;

const appear = keyframes`
  to { opacity: 1; }
`;

/** 작은 회전 표시. 글자 크기를 따라가므로 버튼이나 문장 안에도 넣을 수 있다. */
export const Spinner = styled.span`
  display: inline-block;
  flex: none;
  width: 1.25em;
  height: 1.25em;
  border: 0.18em solid rgba(138, 43, 226, 0.2);
  border-top-color: #ff1d8e;
  border-right-color: #19d3f3;
  border-radius: 50%;
  vertical-align: -0.25em;
  animation: ${spin} 0.8s linear infinite;
`;

const SkeletonBox = styled.div<{ $height?: number }>`
  display: grid;
  place-items: center;
  height: ${(p) => p.$height ?? 320}px;
  border-radius: 12px;
  background: linear-gradient(90deg, #e6e9f5 0%, #f3f4fb 50%, #e6e9f5 100%) 0 0 / 200% 100%;
  animation: ${shimmer} 1.6s linear infinite;

  @media (prefers-reduced-motion: reduce) {
    animation: none;
  }
`;

const SkeletonLabel = styled.span`
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--ink-soft);
  font-size: 0.9375rem;
  /* 금방 뜨는 내용에는 보이지 않게, 잠깐 기다렸다가 나타난다 */
  opacity: 0;
  animation: ${appear} 0.2s ease-out 0.4s forwards;

  /* 전역 스타일이 움직임을 끄면 애니메이션이 돌지 않으므로 바로 보여준다 */
  @media (prefers-reduced-motion: reduce) {
    opacity: 1;
  }
`;

/** 내용이 올 자리. 넉넉한 높이면 가운데에 회전 표시와 문구를 넣는다. */
export function Skeleton({ $height, style }: { $height?: number; style?: React.CSSProperties }) {
  const tall = ($height ?? 320) >= 120;
  return (
    <SkeletonBox $height={$height} style={style} role="status" aria-label="불러오는 중">
      {tall && (
        <SkeletonLabel aria-hidden>
          <Spinner style={{ fontSize: "1.25rem" }} />
          불러오는 중
        </SkeletonLabel>
      )}
    </SkeletonBox>
  );
}
