import { describe, expect, it } from "vitest";
import { advance, canJumpTo, isLastStep } from "./registrationNav";
import { emptyRegDraft, parseTags } from "./regDraft";
import type { RegStep } from "./registrationSteps";

const noop = () => null;
const steps: RegStep[] = [
  { id: "a", labelKey: "a", Component: noop, validate: (d) => (d.title ? [] : ["titleRequired"]) },
  { id: "b", labelKey: "b", Component: noop, validate: () => [] },
  { id: "c", labelKey: "c", Component: noop, validate: () => [] },
];

describe("advance", () => {
  it("blocks with the step's error keys when validation fails", () => {
    expect(advance(steps, 0, emptyRegDraft)).toEqual({ ok: false, errors: ["titleRequired"] });
  });

  it("moves to the next index when the step validates", () => {
    expect(advance(steps, 0, { ...emptyRegDraft, title: "Jacket" })).toEqual({ ok: true, next: 1 });
  });

  it("clamps at the last step instead of running past the registry", () => {
    expect(advance(steps, 2, emptyRegDraft)).toEqual({ ok: true, next: 2 });
  });
});

describe("progress nav", () => {
  it("lets the seller jump back and to the current step, never ahead", () => {
    expect(canJumpTo(0, 1, 3)).toBe(true);
    expect(canJumpTo(1, 1, 3)).toBe(true);
    expect(canJumpTo(2, 1, 3)).toBe(false);
    expect(canJumpTo(-1, 1, 3)).toBe(false);
  });

  it("knows the last step", () => {
    expect(isLastStep(2, 3)).toBe(true);
    expect(isLastStep(1, 3)).toBe(false);
  });
});

describe("parseTags", () => {
  it("splits typed tags on commas and drops blanks", () => {
    expect(parseTags(" wool, ,boxy,")).toEqual(["wool", "boxy"]);
  });
});
