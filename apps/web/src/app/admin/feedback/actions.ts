"use server";

import { revalidatePath } from "next/cache";
import { notFound, redirect } from "next/navigation";
import { getAdminViewer } from "@/lib/admin";
import { deleteFeedback, setFeedbackDone } from "@/lib/feedback";

export async function handleFeedbackAction(form: FormData) {
  if (!(await getAdminViewer())) notFound();
  const id = Number(form.get("id"));
  const what = form.get("do");
  const back = String(form.get("back") ?? "");
  let ok = false;
  if (Number.isInteger(id) && id > 0) {
    if (what === "delete") ok = await deleteFeedback(id);
    else if (what === "done" || what === "reopen") ok = await setFeedbackDone(id, what === "done");
  }
  const params = new URLSearchParams(back.startsWith("?") ? back.slice(1) : "");
  params.delete("failed");
  if (!ok) params.set("failed", "1");
  // 같은 주소로 돌아가면 브라우저가 들고 있던 목록을 그대로 보여주므로 버리게 한다.
  revalidatePath("/admin/feedback");
  redirect(params.size > 0 ? `/admin/feedback?${params}` : "/admin/feedback");
}
