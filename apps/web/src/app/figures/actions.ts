"use server";

import { notFound, redirect } from "next/navigation";
import { getAdmin, moveProductToFigure } from "@/lib/admin";

/** 관리자: 잘못 묶인 상품을 떼어내거나 다른 피규어로 옮긴다. */
export async function moveOfferAction(form: FormData) {
  if (!(await getAdmin())) notFound();
  const productId = Number(form.get("productId"));
  const from = Number(form.get("from"));
  const targetText = String(form.get("figureId") ?? "").trim();
  const target = targetText === "" ? null : Number(targetText);
  const valid =
    Number.isInteger(productId) && productId > 0 && (target === null || (Number.isInteger(target) && target > 0));
  const moved = valid ? await moveProductToFigure(productId, target) : null;
  redirect(moved !== null ? `/figures/${moved}?moved=1` : `/figures/${from}?failed=1`);
}
