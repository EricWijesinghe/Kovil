import { describe, expect, it, vi } from "vitest";
import { ApiError } from "../api/errors";
import type { Me } from "../api/staff";
import {
  endSession,
  finishSignIn,
  NOT_STAFF,
  RENEW_UNAVAILABLE,
  restoreSession,
  startSignIn,
  type SignInDeps,
} from "./signIn";

const staff: Me = { id: "u1", displayName: "정상담", role: "STAFF", mfaEnrolled: true };

const deps = (over: Partial<SignInDeps> = {}): SignInDeps => ({
  turnstileSiteKey: vi.fn(async () => "site"),
  turnstileToken: vi.fn(async () => "tok"),
  challenge: vi.fn(async () => ({ challengeId: "c1", passkey: null, totpAllowed: true })),
  totpVerify: vi.fn(async () => undefined),
  renew: vi.fn(async () => "ok" as const),
  me: vi.fn(async () => staff),
  logout: vi.fn(async () => undefined),
  ...over,
});

describe("startSignIn", () => {
  it("sends the trimmed email with a fresh Turnstile token", async () => {
    const d = deps();
    await expect(startSignIn(d, " cs@kovil.style ")).resolves.toEqual({ kind: "totp", challengeId: "c1" });
    expect(d.challenge).toHaveBeenCalledWith("cs@kovil.style", "tok");
  });

  it("sends nothing without a site key", async () => {
    const d = deps({ turnstileSiteKey: vi.fn(async () => null) });
    await expect(startSignIn(d, "a@b.c")).rejects.toMatchObject({ code: "TURNSTILE_FAILED" });
    expect(d.challenge).not.toHaveBeenCalled();
  });

  it("routes passkey-only accounts to the console", async () => {
    const d = deps({ challenge: vi.fn(async () => ({ challengeId: "c", passkey: {}, totpAllowed: false })) });
    await expect(startSignIn(d, "a@b.c")).resolves.toEqual({ kind: "passkeyOnly" });
  });
});

describe("finishSignIn", () => {
  it("returns the staff user", async () => {
    await expect(finishSignIn(deps(), "c1", " 123456 ")).resolves.toEqual(staff);
  });

  it("ends a non-staff session", async () => {
    const d = deps({ me: vi.fn(async () => ({ ...staff, role: "SELLER" as const })) });
    await expect(finishSignIn(d, "c1", "123456")).rejects.toBe(NOT_STAFF);
    expect(d.logout).toHaveBeenCalledOnce();
  });
});

describe("restoreSession", () => {
  it("is signed out when the refresh is refused", async () => {
    await expect(restoreSession(deps({ renew: vi.fn(async () => "denied" as const) }))).resolves.toBeNull();
  });

  it("asks for a retry when the server cannot be reached", async () => {
    await expect(restoreSession(deps({ renew: vi.fn(async () => "error" as const) }))).rejects.toBe(
      RENEW_UNAVAILABLE,
    );
  });

  it("restores a staff session and drops a non-staff one", async () => {
    await expect(restoreSession(deps())).resolves.toEqual(staff);
    await expect(
      restoreSession(deps({ me: vi.fn(async () => ({ ...staff, role: "CUSTOMER" as const })) })),
    ).resolves.toBeNull();
  });

  it("lets server errors through for a retry", async () => {
    const boom = new ApiError(503, "UNAVAILABLE");
    await expect(
      restoreSession(
        deps({
          me: vi.fn(async () => {
            throw boom;
          }),
        }),
      ),
    ).rejects.toBe(boom);
  });
});

describe("endSession", () => {
  const expired = new ApiError(401, "AUTH_REQUIRED");

  it("logs out directly with a live token", async () => {
    const d = deps();
    await endSession(d);
    expect(d.logout).toHaveBeenCalledOnce();
    expect(d.renew).not.toHaveBeenCalled();
  });

  it("renews and retries when the access token expired", async () => {
    const logout = vi
      .fn<() => Promise<void>>()
      .mockRejectedValueOnce(expired)
      .mockResolvedValueOnce(undefined);
    const d = deps({ logout });
    await endSession(d);
    expect(logout).toHaveBeenCalledTimes(2);
  });

  it("is done when the refresh cookie is already dead, and fails when offline", async () => {
    await expect(
      endSession(
        deps({
          logout: vi.fn(async () => {
            throw expired;
          }),
          renew: vi.fn(async () => "denied" as const),
        }),
      ),
    ).resolves.toBeUndefined();
    await expect(
      endSession(
        deps({
          logout: vi.fn(async () => {
            throw expired;
          }),
          renew: vi.fn(async () => "error" as const),
        }),
      ),
    ).rejects.toBe(RENEW_UNAVAILABLE);
  });
});
