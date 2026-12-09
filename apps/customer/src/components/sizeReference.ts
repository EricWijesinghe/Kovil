import type { SizeReference, SizeRow } from "../api/types";

export const SIZE_SYSTEMS = ["us", "eu", "uk", "jp"] as const;
export type SizeSystem = (typeof SIZE_SYSTEMS)[number];

/** The buyer's country size for a chart row. Falls back to the seller's size label when no conversion exists. */
export function countrySizeLabel(row: SizeRow, references: readonly SizeReference[], system: SizeSystem): string {
  const ref = references.find((r) => r.size === row.size);
  return ref?.[system] ?? row.size;
}

/** True when the row has a converted reference, so the Korean size is shown beside the country size. */
export function hasReference(row: SizeRow, references: readonly SizeReference[]): boolean {
  return references.some((r) => r.size === row.size);
}
