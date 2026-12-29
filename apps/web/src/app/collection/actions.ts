"use server";

import { fetchNendoroidBatch } from "@/lib/api";
import { nendoroidRecordItem, parseRecordKey, type RecordItem } from "@/lib/record-items";

export const lookupNendoroids = async (numbers: string[]): Promise<RecordItem[]> => {
  if (!Array.isArray(numbers)) return [];
  const valid = numbers.filter((n) => typeof n === "string" && parseRecordKey(`n:${n}`) !== null).slice(0, 300);
  return (await fetchNendoroidBatch(valid)).map(nendoroidRecordItem);
};
