// @vitest-environment jsdom
import { afterEach, describe, expect, it } from "vitest";
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { CONSENT_KEY, parseConsent } from "@/lib/consent";
import { ConsentBanner } from "./ConsentBanner";

describe("ConsentBanner", () => {
  afterEach(() => {
    cleanup();
    window.localStorage.clear();
  });

  it("stores the reject decision and hides itself", () => {
    render(<ConsentBanner locale="en" />);
    fireEvent.click(screen.getByRole("button", { name: "Reject" }));
    expect(parseConsent(window.localStorage.getItem(CONSENT_KEY))?.analytics).toBe(false);
    expect(screen.queryByRole("region")).toBeNull();
  });

  it("does not render when a decision already exists", () => {
    window.localStorage.setItem(CONSENT_KEY, JSON.stringify({ analytics: true, decidedAt: "2026-12-07T00:00:00Z" }));
    render(<ConsentBanner locale="en" />);
    expect(screen.queryByRole("region")).toBeNull();
  });
});
