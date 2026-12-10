import { afterEach, beforeAll, describe, expect, it } from "vitest";
import { act } from "react";
import { cleanup, renderUi } from "../settings/__tests__/framework/harness";
import { ChatHistory } from "./ChatHistory";
import type { ChatMessage } from "./chatEscalationApi";

beforeAll(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
});
afterEach(cleanup);

const TRANSLATED: ChatMessage = {
  id: "m1",
  threadId: "t1",
  senderId: 20,
  body: "It is restocked on Dec 12.",
  originalBody: "12월 12일 재입고 예정이에요.",
  photos: [],
  createdAt: "2026-12-08T01:00:00Z",
  fromAdmin: false,
};

describe("ChatHistory", () => {
  it("shows the translation first and the original after the toggle", () => {
    const host = renderUi(<ChatHistory messages={[TRANSLATED]} />);
    expect(host.textContent).toContain("It is restocked on Dec 12.");
    expect(host.textContent).not.toContain("12월 12일");

    const toggle = host.querySelector("input[type=checkbox]") as HTMLInputElement;
    act(() => {
      toggle.click();
    });

    expect(host.textContent).toContain("12월 12일 재입고 예정이에요.");
  });

  it("shows the untranslated body when no original was kept", () => {
    const host = renderUi(<ChatHistory messages={[{ ...TRANSLATED, originalBody: null, body: "Same text" }]} />);
    const toggle = host.querySelector("input[type=checkbox]") as HTMLInputElement;
    act(() => {
      toggle.click();
    });
    expect(host.textContent).toContain("Same text");
  });
});
