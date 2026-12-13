/** The audit row stores the reason as JSON text in `after`; plain text is shown as-is. */
export const reasonOf = (after: unknown): string => {
  if (typeof after !== "string" || after === "") return "—";
  try {
    const value: unknown = JSON.parse(after);
    return typeof value === "string" ? value : after;
  } catch {
    return after;
  }
};
