import { redirect } from "next/navigation";

/** 예전 주소. 기록이 피규어까지 넓어지면서 /collection 으로 옮겼다. */
export default function MinePage() {
  redirect("/collection");
}
