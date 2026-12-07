import { describe, expect, it } from "vitest";
import { t } from "./messages";

describe("t", () => {
  it("returns the Korean string for ko", () => {
    expect(t("ko", "w.skip")).toBe("본문으로 건너뛰기");
  });

  it("falls back to English for locales without bundled messages", () => {
    expect(t("vi", "w.skip")).toBe("Skip to content");
  });

  it("interpolates named args and keeps unknown placeholders", () => {
    expect(t("en", "w.post.publishedOn", { date: "2026-12-01" })).toBe("Published 2026-12-01");
    expect(t("en", "w.post.publishedOn")).toBe("Published {date}");
  });

  it("returns the key itself when missing", () => {
    expect(t("en", "w.does.not.exist")).toBe("w.does.not.exist");
  });
});
