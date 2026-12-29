/** 공개 사이트 주소. 제보는 공개 서버에 쌓이므로 로컬 관리자 화면에서는 여기로 보낸다. */
export const SITE_URL = "https://subworld.vercel.app";

/** 처리방침과 삭제 요청에 공개하는 연락처. 메일을 정하기 전에는 GitHub 이슈로 받는다. */
const email = process.env.NEXT_PUBLIC_CONTACT_EMAIL;

export const CONTACT = email
  ? { href: `mailto:${email}`, label: email, open: false }
  : { href: "https://github.com/evan7484/subworld/issues/new/choose", label: "GitHub 이슈", open: true };
