import type { SizeRow } from "../api/types";

/** True when the seller entered at least one cm measurement. Size labels alone do not count. */
export function hasMeasurements(rows: readonly SizeRow[]): boolean {
  return rows.some((r) => r.chestCm !== undefined || r.waistCm !== undefined || r.lengthCm !== undefined);
}
