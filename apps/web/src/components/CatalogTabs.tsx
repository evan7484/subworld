import { Chip, ChipList } from "./ui";

const TABS = [
  { id: "figure", label: "피규어", href: "/figures" },
  { id: "nendoroid", label: "넨도로이드", href: "/nendoroids" },
  { id: "doll", label: "넨도로이드 돌", href: "/figures?kind=doll" },
] as const;

/** 피규어·넨도로이드·넨도로이드 돌 도감을 오가는 탭. */
export default function CatalogTabs({ active }: { active: (typeof TABS)[number]["id"] }) {
  return (
    <nav aria-label="도감 종류">
      <ChipList style={{ margin: "0 0 16px" }}>
        {TABS.map((tab) => (
          <li key={tab.id}>
            <Chip href={tab.href} $active={tab.id === active} aria-current={tab.id === active ? "page" : undefined}>
              {tab.label}
            </Chip>
          </li>
        ))}
      </ChipList>
    </nav>
  );
}
