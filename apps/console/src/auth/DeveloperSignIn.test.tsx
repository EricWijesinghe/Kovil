import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act } from "react";
import { createRoot, type Root } from "react-dom/client";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "../api/client";
import { getAccessToken } from "./staffToken";
import { LoginPage } from "./LoginPage";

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

const SETUP_VALUE = "setup-fixture-value";

describe("developer first sign-in", () => {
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
    type(input("Staff email"), "owner@kovil.example");
    await click(button("Send code"));
    type(input("Email code"), "123456");
  };

  it("sends the Turnstile token with the staff challenge", async () => {
    await render();
    type(input("Staff email"), "staff@kovil.example");
    await click(button("Continue"));
    expect(mocks.challenge).toHaveBeenCalledWith("staff@kovil.example", "ts-token");
  });

  it("blocks the staff challenge and the code request when the site key is missing", async () => {
    mocks.siteKey.mockResolvedValue(null);
    await render();
    type(input("Staff email"), "staff@kovil.example");
    expect(button("Continue").disabled).toBe(true);
    act(() => host.querySelector("form")?.requestSubmit());
    await click(button("First sign-in: set up your authenticator"));
    act(() => host.querySelector("form")?.requestSubmit());
    expect(host.querySelector('[role="alert"]')?.textContent).toContain("Bot check is not configured");
    expect(mocks.challenge).not.toHaveBeenCalled();
    expect(mocks.requestCode).not.toHaveBeenCalled();
  });

  it("requests then verifies the code without the setup header when the field is empty", async () => {
    await toCodeEntry();
    expect(mocks.requestCode).toHaveBeenCalledWith("owner@kovil.example", "ts-token");
    await click(button("Verify"));
    expect(mocks.verifyCode).toHaveBeenCalledWith("owner@kovil.example", "123456", "");
  });

  it("passes the setup code once, then clears it from state, DOM and storage", async () => {
    const writes = [vi.spyOn(localStorage, "setItem"), vi.spyOn(sessionStorage, "setItem")];
    await toCodeEntry();
    await click(button("Developer setup code"));
    expect(input("Developer setup code").type).toBe("password");
    expect(input("Developer setup code").autocomplete).toBe("off");
    type(input("Developer setup code"), SETUP_VALUE);
    mocks.verifyCode.mockRejectedValueOnce(new ApiError(401, "OTP_INVALID", "echo " + SETUP_VALUE));
    await click(button("Verify"));
    expect(mocks.verifyCode.mock.calls[0]?.[2] === SETUP_VALUE).toBe(true);
    expect(input("Developer setup code").value).toBe("");
    expect(document.documentElement.outerHTML.includes(SETUP_VALUE)).toBe(false);
    expect(window.location.href.includes(SETUP_VALUE)).toBe(false);
    expect(writes.some((w) => w.mock.calls.some((c) => c.join(" ").includes(SETUP_VALUE)))).toBe(false);
    writes.forEach((w) => w.mockRestore());
  });

  it("enrolls TOTP with the enrollment token kept out of the staff session", async () => {
    await toCodeEntry();
    await click(button("Verify"));
    expect(mocks.totpSetup).toHaveBeenCalledWith("enroll-jwt");
    expect(getAccessToken()).toBeNull();
    expect(host.textContent).toContain("MANUALKEY");
    type(input("6-digit code"), "654321");
    await click(button("Verify"));
    expect(mocks.totpConfirm).toHaveBeenCalledWith("enroll-jwt", "654321");
    expect(host.textContent).toContain("rc-1");
    expect(button("Continue").disabled).toBe(true);
    act(() => (host.querySelector('input[type="checkbox"]') as HTMLInputElement).click());
    await click(button("Continue"));
    expect(host.textContent).toContain("Authenticator added");
    expect(host.textContent).not.toContain("rc-1");
    expect(mocks.logout).toHaveBeenCalledWith("enroll-jwt");
    expect(getAccessToken()).toBeNull();
  });

  it("shows the grant message and returns to the email step on 403 AUTH_FORBIDDEN", async () => {
    mocks.verifyCode.mockRejectedValueOnce(new ApiError(403, "AUTH_FORBIDDEN", "DEVELOPER granted."));
    await toCodeEntry();
    await click(button("Verify"));
    expect(host.textContent).toContain("Developer role granted. Sign in again with your authenticator.");
    expect(button("Continue")).toBeDefined();
  });

  it("ends a full customer session instead of adopting it", async () => {
    mocks.verifyCode.mockResolvedValueOnce({ kind: "session", token: "cust-jwt" });
    await toCodeEntry();
    await click(button("Verify"));
    expect(mocks.logout).toHaveBeenCalledWith("cust-jwt");
    expect(getAccessToken()).toBeNull();
    expect(host.querySelector('[role="alert"]')?.textContent).toContain("Email code does not open the console");
  });
});
