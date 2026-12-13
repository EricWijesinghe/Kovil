import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act } from "react";
import { createRoot, type Root } from "react-dom/client";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "../api/client";
import { getAccessToken } from "./staffToken";
import { LoginPage } from "./LoginPage";
import { translate } from "../i18n";

const mocks = vi.hoisted(() => ({
  siteKey: vi.fn(async (): Promise<string | null> => "0xSITE"),
  challenge: vi.fn(async (_email: string, _ts: string) => ({ challengeId: "c1", passkey: null, totpAllowed: true })),
  requestCode: vi.fn(async (_email: string, _ts: string) => undefined),
  verifyCode: vi.fn(async (_email: string, _code: string, _setup: string): Promise<{ kind: "enrollment" | "session"; token: string }> => ({ kind: "enrollment", token: "enroll-jwt" })),
  totpSetup: vi.fn(async (_token: string) => ({ secret: "MANUALKEY", otpauthUri: "otpauth://totp/KOVIL:o?secret=MANUALKEY" })),
  totpConfirm: vi.fn(async (_token: string, _code: string) => ({ codes: ["rc-1", "rc-2"] })),
  logout: vi.fn(async (_token: string) => undefined),
}));

vi.mock("../api/instance", () => ({
  api: { challenge: mocks.challenge, me: vi.fn() },
  emailCodeApi: {
    turnstileSiteKey: mocks.siteKey,
    requestCode: mocks.requestCode,
    verifyCode: mocks.verifyCode,
    totpSetup: mocks.totpSetup,
    totpConfirm: mocks.totpConfirm,
    logout: mocks.logout,
  },
}));

// The Cloudflare widget answers at once with a test token.
vi.stubGlobal("turnstile", {
  render: (_el: HTMLElement, opts: { callback: (t: string) => void }) => {
    setTimeout(() => opts.callback("ts-token"));
    return "w1";
  },
  remove: () => undefined,
});

(globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;

describe("staff first-time 2FA enrollment", () => {
  let host: HTMLDivElement;
  let root: Root;

  beforeEach(() => {
    Object.values(mocks).forEach((m) => m.mockClear());
    mocks.siteKey.mockResolvedValue("0xSITE");
    host = document.createElement("div");
    document.body.appendChild(host);
    root = createRoot(host);
  });

  afterEach(() => {
    act(() => root.unmount());
    host.remove();
  });

  const TICKS = 5;
  const settle = () =>
    act(async () => {
      for (let i = 0; i < TICKS; i += 1) await new Promise((r) => setTimeout(r, 0));
    });
  const render = async () => {
    act(() => root.render(<QueryClientProvider client={new QueryClient()}><LoginPage /></QueryClientProvider>));
    await settle();
  };
  const button = (text: string) => [...host.querySelectorAll("button")].find((b) => b.textContent === text) as HTMLButtonElement;
  const input = (label: string) =>
    [...host.querySelectorAll("label")].find((l) => l.querySelector("span")?.textContent === label)?.querySelector("input") as HTMLInputElement;
  const type = (el: HTMLInputElement, value: string) =>
    act(() => {
      Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, "value")?.set?.call(el, value);
      el.dispatchEvent(new Event("input", { bubbles: true }));
    });
  const click = async (el: HTMLElement) => {
    act(() => el.click());
    await settle();
  };
  const toCodeEntry = async () => {
    await render();
    await click(button("First sign-in: set up your authenticator"));
    type(input("Staff email"), "finance@kovil.example");
    await click(button("Send code"));
    type(input("Email code"), "123456");
  };

  it("explains the first-time path on the code step", async () => {
    await render();
    await click(button("First sign-in: set up your authenticator"));
    expect(host.textContent).toContain("first time after being granted console access");
  });

  it("enrolls a newly granted staff member and sends them back to sign in with the authenticator", async () => {
    await toCodeEntry();
    await click(button("Verify"));
    expect(mocks.verifyCode).toHaveBeenCalledWith("finance@kovil.example", "123456", "");
    expect(mocks.totpSetup).toHaveBeenCalledWith("enroll-jwt");
    expect(getAccessToken()).toBeNull();
    expect(host.querySelector("img")?.getAttribute("alt")).toBe("QR code for your authenticator app");
    type(input("6-digit code"), "654321");
    await click(button("Verify"));
    expect(host.textContent).toContain("rc-2");
    act(() => (host.querySelector('input[type="checkbox"]') as HTMLInputElement).click());
    await click(button("Continue"));
    expect(host.querySelector('[role="status"]')?.textContent).toBe("Authenticator added. Sign in with your email and authenticator code.");
    expect(host.textContent).not.toContain("rc-2");
    expect(input("Staff email")).toBeDefined();
    expect(mocks.logout).toHaveBeenCalledWith("enroll-jwt");
    expect(getAccessToken()).toBeNull();
  });

  it("shows one generic message when the account has no first-time setup", async () => {
    mocks.verifyCode.mockRejectedValueOnce(new ApiError(401, "INVALID_CREDENTIALS", "Invalid credentials"));
    await toCodeEntry();
    await click(button("Verify"));
    expect(host.querySelector('[role="alert"]')?.textContent).toContain("First-time setup is not available for this account");
    expect(mocks.totpSetup).not.toHaveBeenCalled();
    expect(getAccessToken()).toBeNull();
  });

  it("has Korean copy for every new key", () => {
    for (const key of ["staffEnroll.link", "staffEnroll.intro", "staffEnroll.enrolled", "staffEnroll.unavailable"]) {
      const ko = translate("ko", key);
      expect(ko).not.toBe(key);
      expect(ko).not.toBe(translate("en", key));
    }
  });
});
