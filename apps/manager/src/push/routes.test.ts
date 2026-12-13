import { describe, expect, it } from "vitest";
import { routeFromPush } from "./routes";

describe("routeFromPush", () => {
  it("opens allowed queues and detail ids", () => {
    expect(routeFromPush({ route: "/chats" })).toBe("/chats");
    expect(routeFromPush({ route: "/claims/0b7e-41" })).toBe("/claims/0b7e-41");
  });

  it("falls back to the dashboard for anything else", () => {
    expect(routeFromPush(null)).toBe("/");
    expect(routeFromPush({ route: 5 })).toBe("/");
    expect(routeFromPush({ route: "https://evil.example" })).toBe("/");
    expect(routeFromPush({ route: "/settings" })).toBe("/");
    expect(routeFromPush({ route: "/chats/a/b" })).toBe("/");
  });

  it("drops a malformed id but keeps the queue", () => {
    expect(routeFromPush({ route: "/orders/<script>" })).toBe("/orders");
  });
});
