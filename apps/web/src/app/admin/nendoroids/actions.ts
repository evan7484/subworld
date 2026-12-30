"use server";

import { notFound, redirect } from "next/navigation";
import { editNendoroidGender, editNendoroidKorean, getAdminViewer } from "@/lib/admin";
import { genderFrom } from "@/lib/types";

const NUMBER = /^[0-9a-z-]{1,10}$/;

/** 저장한 뒤 원래 보던 곳(보정 목록이나 넨도로이드 화면)으로 돌아간다. */
function goBack(form: FormData, result: Record<string, string>): never {
  const back = String(form.get("back") ?? "");
  if (/^\/nendoroids\/[0-9a-z-]{1,10}$/.test(back)) redirect(back);
  const params = new URLSearchParams(back.startsWith("?") ? back.slice(1) : "");
  for (const [key, value] of Object.entries(result)) params.set(key, value);
  redirect(`/admin/nendoroids?${params}`);
}

async function saveKorean(number: string, nameKo: string, seriesKo: string): Promise<boolean> {
  return (
    NUMBER.test(number) &&
    nameKo.length > 0 &&
    nameKo.length <= 200 &&
    seriesKo.length <= 200 &&
    (await editNendoroidKorean(number, { nameKo, seriesKo }))
  );
}

export async function editKoreanAction(form: FormData) {
  if (!(await getAdminViewer())) notFound();
  const number = String(form.get("number") ?? "");
  const ok = await saveKorean(number, String(form.get("nameKo") ?? "").trim(), String(form.get("seriesKo") ?? "").trim());
  goBack(form, { [ok ? "saved" : "failed"]: number });
}

/** 한 쪽을 통째로 저장한다. 같은 자리의 number, nameKo, seriesKo가 한 줄이다. */
export async function editKoreanPageAction(form: FormData) {
  if (!(await getAdminViewer())) notFound();
  const [numbers, names, series] = ["number", "nameKo", "seriesKo"].map((name) => form.getAll(name).map((v) => String(v).trim()));
  let saved = 0;
  let failed = "";
  for (const [i, number] of numbers.slice(0, 60).entries()) {
    if (await saveKorean(number, names[i] ?? "", series[i] ?? "")) saved++;
    else failed ||= number;
  }
  goBack(form, { savedCount: String(saved), ...(failed && { failed }) });
}

/** 성별 버튼 하나를 누르면 바로 저장한다. 값이 "NONE"이면 지운다. */
export async function editGenderAction(form: FormData) {
  if (!(await getAdminViewer())) notFound();
  const number = String(form.get("number") ?? "");
  const value = String(form.get("gender") ?? "");
  const gender = genderFrom(value);
  const ok =
    NUMBER.test(number) &&
    (gender !== undefined || value === "NONE") &&
    (await editNendoroidGender(number, gender ?? null));
  goBack(form, { [ok ? "saved" : "failed"]: number });
}
