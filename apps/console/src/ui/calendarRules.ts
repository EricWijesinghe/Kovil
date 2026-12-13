/** Cells of a Monday-first month grid: null pads the days before the 1st and after the last. */
export function monthCells(year: number, month: number): (string | null)[] {
  const first = new Date(Date.UTC(year, month, 1));
  const days = new Date(Date.UTC(year, month + 1, 0)).getUTCDate();
  const lead = (first.getUTCDay() + 6) % 7;
  const cells: (string | null)[] = Array.from({ length: lead }, () => null);
  for (let d = 1; d <= days; d += 1) cells.push(isoDay(year, month, d));
  while (cells.length % 7 !== 0) cells.push(null);
  return cells;
}

export const isoDay = (year: number, month: number, day: number): string =>
  `${year}-${String(month + 1).padStart(2, "0")}-${String(day).padStart(2, "0")}`;

/** ISO days compare as strings; a day before `min` cannot be picked (fee increases: 30 days out). */
export const isSelectable = (day: string, min: string): boolean => day >= min;

/** {year, month} of an ISO day, month zero-based. */
export const monthOf = (day: string): { year: number; month: number } => ({
  year: Number(day.slice(0, 4)),
  month: Number(day.slice(5, 7)) - 1,
});

export const shiftMonth = (ym: { year: number; month: number }, delta: number): { year: number; month: number } => {
  const index = ym.year * 12 + ym.month + delta;
  return { year: Math.floor(index / 12), month: index % 12 };
};
