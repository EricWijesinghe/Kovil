import type { DeliveryNote } from "../api/commerce";

/** Chip codes are the wire contract; the server renders each to Korean for the courier. */
export const MEMO_CHIPS = ["LEAVE_AT_DOOR", "LEAVE_WITH_SECURITY", "TEXT_INSTEAD_OF_CALL", "CALL_BEFORE_DELIVERY"] as const;
export type MemoChip = (typeof MEMO_CHIPS)[number];

/** Digits, letters, * or #, up to 20. Mirrors DeliveryMemo.ENTRANCE on the server. */
export const ENTRANCE_PATTERN = /^[0-9A-Za-z*#]{0,20}$/;

/** Undefined when the buyer chose nothing, so the request omits the note entirely. */
export function toDeliveryNote(codes: readonly MemoChip[], entrance: string): DeliveryNote | undefined {
  const code = entrance.trim();
  if (codes.length === 0 && code === "") return undefined;
  return { memoCodes: [...codes], entranceCode: code === "" ? null : code };
}
