"use server";

import { notFound, redirect } from "next/navigation";
import { editNendoroidKorean, getAdmin } from "@/lib/admin";

export async function editKoreanAction(form: FormData) {
  if (!(await getAdmin())) notFound();
  const number = String(form.get("number") ?? "");
  const nameKo = String(form.get("nameKo") ?? "").trim();
  const seriesKo = String(form.get("seriesKo") ?? "").trim();
  const back = String(form.get("back") ?? "");
  const ok =
    /^[0-9a-z-]{1,10}$/.test(number) &&
    nameKo.length > 0 &&
    nameKo.length <= 200 &&
    seriesKo.length <= 200 &&
    (await editNendoroidKorean(number, { nameKo, seriesKo }));
  const params = new URLSearchParams(back.startsWith("?") ? back.slice(1) : "");
  params.set(ok ? "saved" : "failed", number);
  params.delete(ok ? "failed" : "saved");
  redirect(`/admin/nendoroids?${params}`);
}
