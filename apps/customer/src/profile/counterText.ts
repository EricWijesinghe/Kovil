/** Profile counter cell value: the number, or an em dash when that count failed to load. */
export function counterText(value: number | null): string {
  return value === null ? "—" : value.toLocaleString("en-US");
}
