"use server";

import { notFound, redirect } from "next/navigation";
import { editWorkImage, getAdmin } from "@/lib/admin";

const idFrom = (value: FormDataEntryValue | null) => {
  const n = Number(value);
  return Number.isInteger(n) && n > 0 ? n : null;
};

/** 이 상품의 사진을 작품 대표 사진으로 쓰거나(mode=use), 자동 선택으로 되돌린다(mode=auto). */
export async function editWorkImageAction(form: FormData) {
  if (!(await getAdmin())) notFound();
  const workId = idFrom(form.get("workId"));
  const productId = idFrom(form.get("productId"));
  if (workId === null || productId === null) notFound();
  if (!(await editWorkImage(workId, form.get("mode") === "auto" ? null : productId))) {
    throw new Error("대표 사진을 저장하지 못했습니다");
  }
  redirect(`/products/${productId}`);
}
