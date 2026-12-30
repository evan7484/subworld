"use client";

import styled from "styled-components";
import { formatCount, formatDate } from "@/lib/format";
import type { UserStats } from "@/lib/users";

const Numbers = styled.dl`
  display: flex;
  flex-wrap: wrap;
  gap: 12px 32px;
  margin: 0 0 28px;

  dt {
    color: var(--ink-soft);
    font-size: 0.8125rem;
  }

  dd {
    margin: 0;
    font-size: 1.375rem;
    font-weight: 700;
    font-variant-numeric: tabular-nums;
  }
`;

const List = styled.ul`
  max-width: 720px;

  li {
    display: grid;
    grid-template-columns: minmax(0, 1fr) max-content;
    gap: 2px 16px;
    padding: 12px 0;
    border-bottom: 1px solid var(--line);
  }

  strong {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  span {
    text-align: right;
    font-variant-numeric: tabular-nums;
  }

  small {
    color: var(--ink-soft);
    font-size: 0.8125rem;
  }

  small:last-child {
    text-align: right;
  }
`;

const PROVIDER: Record<string, string> = { kakao: "카카오", google: "구글" };

/** 관리자가 보는 사용자 수와 가입한 사람 목록. */
export default function UserTable({ stats }: { stats: UserStats }) {
  const numbers: [string, number][] = [
    ["가입한 사람", stats.total],
    ["최근 7일 가입", stats.joinedThisWeek],
    ["최근 30일 기록함", stats.activeThisMonth],
    ["카카오", stats.kakao],
    ["구글", stats.google],
    ["알림 켠 브라우저", stats.pushBrowsers],
  ];
  return (
    <>
      <Numbers>
        {numbers.map(([label, value]) => (
          <div key={label}>
            <dt>{label}</dt>
            <dd>{formatCount(value)}</dd>
          </div>
        ))}
      </Numbers>
      <List>
        {stats.users.items.map((user) => (
          <li key={user.id}>
            <strong>{user.nickname ?? "이름 없음"}</strong>
            <span>기록 {formatCount(user.records)}개</span>
            <small>
              {PROVIDER[user.provider] ?? user.provider} · {formatDate(user.createdAt)} 가입
            </small>
            <small>{user.lastRecordAt && `${formatDate(user.lastRecordAt)} 마지막 기록`}</small>
          </li>
        ))}
      </List>
    </>
  );
}
