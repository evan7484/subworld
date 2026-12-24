"use client";

import Link from "next/link";
import styled from "styled-components";

export const Main = styled.main`
  width: min(100%, var(--page-width));
  margin: 0 auto;
  padding: 0 var(--gutter) 96px;
`;

export const Section = styled.section`
  margin-top: 64px;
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

export const Skeleton = styled.div<{ $height?: number }>`
  height: ${(p) => p.$height ?? 320}px;
  border-radius: 12px;
  background: linear-gradient(90deg, #e6e9f5 0%, #eef0f9 50%, #e6e9f5 100%);
`;
