export const PRODUCT_TYPES = ["FIGURE", "GOODS", "GACHA", "CD", "LP", "BLURAY", "BOOK", "ETC"] as const;
export type ProductType = (typeof PRODUCT_TYPES)[number];

/** 종류별 색. 카드의 종류 표시와 색인 탭이 같은 색을 쓴다. */
export const TYPE_COLOR: Record<ProductType, string> = {
  FIGURE: "#6B3FE8",
  GOODS: "#E4215F",
  GACHA: "#B3361B",
  CD: "#0B8A96",
  LP: "#171A3A",
  BLURAY: "#2458E6",
  BOOK: "#B85F00",
  ETC: "#5B5F85",
};

export const TYPE_LABEL: Record<ProductType, string> = {
  FIGURE: "피규어",
  GOODS: "굿즈",
  GACHA: "가챠",
  CD: "CD",
  LP: "LP",
  BLURAY: "블루레이·DVD",
  BOOK: "도서",
  ETC: "기타",
};

export function typeSlug(type: ProductType): string {
  return type.toLowerCase();
}

export function typeFromSlug(slug: string | undefined): ProductType | undefined {
  const upper = slug?.toUpperCase();
  return PRODUCT_TYPES.find((t) => t === upper);
}

export const SORTS = [
  { value: "latest", label: "새로 들어온 순" },
  { value: "price_asc", label: "낮은 가격순" },
  { value: "price_desc", label: "높은 가격순" },
] as const;
export type SortValue = (typeof SORTS)[number]["value"];

/** 상품 목록의 정렬. 피규어 도감은 조회수를 세지 않아 인기순이 없다. */
export const PRODUCT_SORTS = [SORTS[0], { value: "popular", label: "인기순" }, SORTS[1], SORTS[2]] as const;
export type ProductSort = (typeof PRODUCT_SORTS)[number]["value"];

export function productSortFrom(value: string | undefined): ProductSort {
  return PRODUCT_SORTS.find((s) => s.value === value)?.value ?? "latest";
}

/** 검색 화면에서만 쓰는 기본 정렬. */
export const RELEVANCE = { value: "relevance", label: "관련순" } as const;

export interface RelatedSearch {
  /** 결과가 없어 고친 검색어. 이 값으로 찾으면 결과가 있다 */
  corrected: string | null;
  works: WorkSummary[];
  /** 이어서 찾아볼 만한 검색어 */
  terms: string[];
}

export function sortFrom(value: string | undefined): SortValue {
  return SORTS.find((s) => s.value === value)?.value ?? "latest";
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export const WORK_GENRES = ["ANIME", "GAME", "VTUBER", "COMIC", "TOKUSATSU", "MOVIE", "ETC"] as const;
export type WorkGenre = (typeof WORK_GENRES)[number];

export const GENRE_LABEL: Record<WorkGenre, string> = {
  ANIME: "애니메이션",
  GAME: "게임",
  VTUBER: "버튜버",
  COMIC: "만화·소설",
  TOKUSATSU: "특촬",
  MOVIE: "영화·해외",
  ETC: "기타",
};

export function genreFrom(value: string | undefined): WorkGenre | undefined {
  return WORK_GENRES.find((g) => g === value?.toUpperCase());
}

/** 피규어의 대분류. 상품명으로 가릴 수 없는 피규어에는 없다. */
export const FIGURE_CLASSES = ["SCALE", "PRIZE", "POP_UP_PARADE", "MINI", "ACTION", "NENDOROID"] as const;
export type FigureClass = (typeof FIGURE_CLASSES)[number];

export const FIGURE_CLASS_LABEL: Record<FigureClass, string> = {
  SCALE: "스케일",
  PRIZE: "경품",
  POP_UP_PARADE: "팝업 퍼레이드",
  MINI: "미니·트레이딩",
  ACTION: "액션·로봇",
  NENDOROID: "넨도로이드",
};

export function figureClassFrom(value: string | undefined): FigureClass | undefined {
  return FIGURE_CLASSES.find((c) => c === value?.toUpperCase());
}

export interface FilterOption {
  value: string;
  label: string;
  count: number;
}

/** 상품 목록 필터의 선택지: 지금 조건(작품·종류)에 상품이 있는 제조사와 쇼핑몰. */
export interface Facets {
  makers: FilterOption[];
  sources: FilterOption[];
}

export interface WorkSummary {
  id: number;
  title: string;
  imageUrl: string | null;
  productCount: number;
  /** 장르 대분류. 아직 정하지 않았으면 null */
  genre: WorkGenre | null;
  /** 작품명으로 추정한 값이고 관리자가 아직 확인하지 않았는지 */
  genreGuessed: boolean;
}

export interface TypeCount {
  type: ProductType;
  label: string;
  count: number;
}

export interface WorkDetail extends WorkSummary {
  /** 대표 사진을 관리자가 골랐는지 */
  imageManual: boolean;
  types: TypeCount[];
}

export interface ProductItem {
  id: number;
  title: string;
  type: ProductType;
  typeLabel: string;
  subCategory: string | null;
  price: number | null;
  /** 가격이 마지막으로 바뀌기 직전의 가격 */
  previousPrice: number | null;
  priceChangedAt: string | null;
  /** 상품명에서 읽은 발매 예정 월 ("2027-07") */
  releaseMonth: string | null;
  preorder: boolean;
  imageUrl: string | null;
  productUrl: string;
  source: { id: string; name: string };
  work: { id: number; title: string } | null;
  firstSeenAt: string;
  lastSeenAt: string;
  /** 넨도로이드 도감의 번호. 상품명에서 번호를 찾았을 때만 있다 */
  nendoroidNumber: string | null;
  /** 넨도로이드 상품인지 (번호 없는 넨도로이드 돌·부품 포함) */
  nendoroid: boolean;
  /** 이 상품이 속한 피규어 묶음. 피규어가 아니거나 넨도로이드면 null */
  figureId: number | null;
  /** 제조사. 알 수 없으면 null */
  maker: string | null;
  figureClass: FigureClass | null;
  /** 마지막으로 확인했을 때 품절이었는지. 알 수 없으면 false */
  soldOut: boolean;
}

/** 피규어 한 종. 여러 쇼핑몰의 같은 피규어 상품을 하나로 묶은 것. */
export type FigureKind = "FIGURE" | "NENDOROID_DOLL";

export interface FigureItem {
  id: number;
  /** 넨도로이드 돌은 번호가 없어 넨도 도감 대신 여기에 따로 구분해 둔다 */
  kind: FigureKind;
  name: string;
  imageUrl: string | null;
  work: { id: number; title: string } | null;
  /** 지금 파는 곳 중 최저가. 모두 품절이면 품절되기 전의 최저가 */
  minPrice: number | null;
  soldOut: boolean;
  /** 묶인 상품 수. 0이면 지금 파는 곳이 없다 */
  offerCount: number;
  shopCount: number;
}

export interface FigureDetail {
  figure: FigureItem;
  /** 판매처별 상품, 싼 순 */
  offers: ProductItem[];
}

export interface ProductDetail {
  product: ProductItem;
  /** 가격이 바뀐 시점들, 오래된 순 */
  prices: { price: number; at: string }[];
  /** 조회수. 한 사람이 하루에 여러 번 봐도 한 번으로 센다 */
  views: number;
}

export interface ReleaseMonth {
  month: string;
  count: number;
}

export interface NendoroidItem {
  /** 상자에 적힌 번호 ("407", "167b", "1118-dx") */
  number: string;
  /** 한글 이름이 있으면 한글, 없으면 일본어 */
  name: string;
  nameKo: string | null;
  nameJa: string;
  series: string | null;
  work: { id: number; title: string } | null;
  imageUrl: string | null;
  /** 일본 정가(엔) */
  priceYen: number | null;
  releaseMonth: string | null;
  /** 이번 달 이후의 발매(재판 포함) 예정 월 "2027-03" */
  upcomingMonth: string | null;
  /** 캐릭터 성별. 관리자가 아직 적지 않았으면 null */
  gender: NendoroidGender | null;
  /** 성별이 이름으로 추정한 값이고 관리자가 아직 확인하지 않았는지 */
  genderGuessed: boolean;
  /** 한글 이름이나 작품명이 번역한 값이고 관리자가 아직 확인하지 않았는지 */
  koGuessed: boolean;
}

export const NENDOROID_GENDERS = ["MALE", "FEMALE", "OTHER"] as const;
export type NendoroidGender = (typeof NENDOROID_GENDERS)[number];

/** OTHER는 성별이 없거나(로봇·동물), 알 수 없거나, 남녀가 함께 든 세트다. */
export const GENDER_LABEL: Record<NendoroidGender, string> = { MALE: "남자", FEMALE: "여자", OTHER: "기타" };

export function genderFrom(value: string | undefined): NendoroidGender | undefined {
  return NENDOROID_GENDERS.find((g) => g === value?.toUpperCase());
}

export interface NendoroidOffer {
  productId: number;
  title: string;
  price: number | null;
  productUrl: string;
  source: { id: string; name: string };
  preorder: boolean;
  soldOut: boolean;
}

export interface NendoroidDetail {
  nendoroid: NendoroidItem;
  seriesJa: string | null;
  seriesKo: string | null;
  koManual: boolean;
  rerelease: string | null;
  sculptor: string | null;
  officialUrl: string;
  offers: NendoroidOffer[];
}

export const RECORD_STATUSES = ["OWNED", "WISH", "PREORDER"] as const;
export type RecordStatus = (typeof RECORD_STATUSES)[number];

export const RECORD_LABEL: Record<RecordStatus, string> = { OWNED: "보유", WISH: "찜", PREORDER: "예약" };

export const RECORD_COLOR: Record<RecordStatus, string> = { OWNED: "#0B8A96", WISH: "#E4215F", PREORDER: "#6B3FE8" };

export function recordStatusFrom(value: string | undefined): RecordStatus | undefined {
  const upper = value?.toUpperCase();
  return RECORD_STATUSES.find((s) => s === upper);
}

/** 예약한 것에 더 적는 내용. 받은 뒤에도 남겨 둔다. */
export interface Reservation {
  /** 구매처 */
  shop: string | null;
  /** 발매 예정 월 "2027-03" */
  releaseMonth: string | null;
  /** 발매월을 직접 적었는지. 그러면 쇼핑몰의 발매월로 바꾸지 않는다. */
  releaseByHand: boolean;
  /** 미리 낸 돈의 합계(원) */
  deposit: number | null;
}

export interface NendoroidRecord {
  nendoroid: NendoroidItem;
  status: RecordStatus;
  quantity: number;
  /** 개당 구매가(원) */
  pricePaid: number | null;
  /** "2026-12-01" */
  purchasedOn: string | null;
  memo: string | null;
  reservation: Reservation | null;
  updatedAt: string;
}

export interface CollectionStats {
  ownedKinds: number;
  ownedQuantity: number;
  totalSpent: number;
  catalogSize: number;
  series: { series: string; owned: number; total: number }[];
}

/** 계정에 백업한 피규어 기록. 파는 곳이 없어져도 이름과 사진은 남는다. */
export interface FigureBackupRecord {
  figureId: number;
  title: string;
  imageUrl: string | null;
  series: string | null;
  status: RecordStatus;
  quantity: number;
  pricePaid: number | null;
  purchasedOn: string | null;
  memo: string | null;
  reservation: Reservation | null;
  updatedAt: string;
}

/** 상품 목록의 넨도로이드 필터. only: 넨도로이드만, exclude: 넨도로이드 빼고 */
export const NENDO_FILTERS = [
  { value: "all", label: "전체" },
  { value: "only", label: "넨도로이드만" },
  { value: "exclude", label: "넨도로이드 제외" },
] as const;
export type NendoFilter = (typeof NENDO_FILTERS)[number]["value"];

export function nendoFilterFrom(value: string | undefined): NendoFilter {
  return NENDO_FILTERS.find((f) => f.value === value)?.value ?? "all";
}
