"use client";

import { useEffect } from "react";
import { countViewAction } from "@/app/products/[id]/actions";

/** 상품 화면을 실제로 연 것만 센다. 서버에서 세면 미리 불러온 화면과 검색 로봇까지 들어간다. */
export default function CountView({ productId }: { productId: number }) {
  useEffect(() => {
    // 바로 나간 것은 세지 않는다.
    const timer = window.setTimeout(() => void countViewAction(productId).catch(() => {}), 2000);
    return () => window.clearTimeout(timer);
  }, [productId]);
  return null;
}
