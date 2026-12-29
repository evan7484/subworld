import type { MetadataRoute } from "next";

/** 아이폰은 홈 화면에 추가한 사이트만 알림을 받을 수 있다. */
export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "서브월드",
    short_name: "서브월드",
    start_url: "/",
    display: "standalone",
    background_color: "#F1F3FA",
    theme_color: "#171A3A",
    icons: [{ src: "/icon-192.png", sizes: "192x192", type: "image/png" }],
  };
}
