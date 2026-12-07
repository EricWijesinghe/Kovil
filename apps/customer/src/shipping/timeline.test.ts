import { describe, expect, it } from "vitest";
import { buildTimeline } from "./timeline";

const states = (status: Parameters<typeof buildTimeline>[0]) => buildTimeline(status).steps.map((s) => s.state);

describe("buildTimeline", () => {
  it("marks steps before the current status as done", () => {
    expect(states("IN_TRANSIT")).toEqual(["done", "current", "todo", "todo"]);
  });
  it("marks every earlier step done on delivery", () => {
    expect(states("DELIVERED")).toEqual(["done", "done", "done", "current"]);
  });
  it("flags exception without a delivery step", () => {
    const result = buildTimeline("EXCEPTION");
    expect(result.exception).toBe(true);
    expect(result.steps[0]?.state).toBe("current");
  });
});
