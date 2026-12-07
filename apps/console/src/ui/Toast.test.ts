import { describe, expect, it } from "vitest";
import { TOAST_LIMIT, toastReducer, type ToastItem } from "./Toast";

const item = (id: number): ToastItem => ({ id, message: `m${id}`, tone: "neutral" });

describe("toastReducer", () => {
  it("appends a pushed toast", () => {
    expect(toastReducer([], { type: "push", item: item(1) })).toEqual([item(1)]);
  });

  it("keeps only the newest TOAST_LIMIT toasts", () => {
    let state: ToastItem[] = [];
    for (let id = 1; id <= TOAST_LIMIT + 2; id++) state = toastReducer(state, { type: "push", item: item(id) });
    expect(state.map((t) => t.id)).toEqual([3, 4, 5]);
  });

  it("removes a dismissed toast by id and leaves the rest", () => {
    const state = [item(1), item(2)];
    expect(toastReducer(state, { type: "dismiss", id: 1 })).toEqual([item(2)]);
  });

  it("does not mutate its input", () => {
    const state = [item(1)];
    toastReducer(state, { type: "push", item: item(2) });
    expect(state).toEqual([item(1)]);
  });
});
