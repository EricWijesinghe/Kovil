import type { AsyncState } from "./useAsyncData";

export type ListView = "loading" | "error" | "empty" | "ready";

/** Picks the one list state to render. A ready list with no rows is "empty", not "ready". */
export function listView<T>(state: AsyncState<T[]>): ListView {
  if (state.status !== "ready") return state.status;
  return state.data.length === 0 ? "empty" : "ready";
}
