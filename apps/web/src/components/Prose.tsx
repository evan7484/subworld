"use client";

import styled from "styled-components";

/** 처리방침처럼 길게 읽는 글. */
const Prose = styled.div`
  max-width: 70ch;
  margin-top: 24px;
  line-height: 1.75;

  h2 {
    margin: 36px 0 8px;
    font-size: 1.125rem;
    font-weight: 700;
  }

  p + p {
    margin-top: 10px;
  }

  ul {
    margin: 8px 0;
    padding-left: 20px;
    list-style: disc;
  }

  a {
    text-decoration: underline;
    text-underline-offset: 3px;
  }

  table {
    width: 100%;
    margin: 12px 0;
    border-collapse: collapse;
    font-size: 0.9375rem;
  }

  th:last-child {
    min-width: 5em;
  }

  th,
  td {
    padding: 8px 12px 8px 0;
    border-bottom: 1px solid var(--line);
    text-align: left;
    vertical-align: top;
  }
`;

export default Prose;
