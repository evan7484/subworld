"use server";

import { notFound, redirect } from "next/navigation";
import { editWorkGenre, getAdminViewer } from "@/lib/admin";
import { genreFrom } from "@/lib/types";

/** 장르 버튼 하나를 누르면 바로 저장한다. 값이 "NONE"이면 지운다. */
export async function editGenreAction(form: FormData) {
  if (!(await getAdminViewer())) notFound();
  const id = Number(form.get("id"));
  const value = String(form.get("genre") ?? "");
  const back = String(form.get("back") ?? "");
  const genre = genreFrom(value);
  const ok =
    Number.isInteger(id) && id > 0 && (genre !== undefined || value === "NONE") && (await editWorkGenre(id, genre ?? null));
  const params = new URLSearchParams(back.startsWith("?") ? back.slice(1) : "");
  params.set(ok ? "saved" : "failed", String(id));
  params.delete(ok ? "failed" : "saved");
  redirect(`/admin/works?${params}`);
}
