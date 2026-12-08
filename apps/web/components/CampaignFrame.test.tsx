// @vitest-environment jsdom
import { afterEach, describe, expect, it, vi } from "vitest";
import { cleanup, render } from "@testing-library/react";
import { CampaignFrame } from "./CampaignFrame";

// ADR-035 / ADR-036: creatives run with no scripts, so the postMessage allowlist is empty.
// These tests fail if a bridge (message listener) or extra sandbox capability is added.
const EXPECTED_SANDBOX_TOKENS = [
  "allow-popups",
  "allow-popups-to-escape-sandbox",
  "allow-top-navigation-by-user-activation",
];

describe("CampaignFrame sandbox and message policy", () => {
  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it("sets exactly the allowed sandbox tokens (no scripts, no same-origin)", () => {
    const { container } = render(
      <CampaignFrame title="ad" height={250} src="https://ads-usercontent.example.test/v1/ads/frames/1" />,
    );
    const frame = container.querySelector("iframe");
    expect(frame?.getAttribute("sandbox")?.split(" ").sort()).toEqual([...EXPECTED_SANDBOX_TOKENS].sort());
  });

  it("registers no window message listener (empty postMessage allowlist)", () => {
    const add = vi.spyOn(window, "addEventListener");
    render(<CampaignFrame title="ad" height={250} srcDoc="<p>ad</p>" />);
    const messageListeners = add.mock.calls.filter(([type]) => type === "message");
    expect(messageListeners).toHaveLength(0);
  });
});
