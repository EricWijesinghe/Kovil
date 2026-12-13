import { describe, expect, it } from "vitest";
import {
  canApply, canSetupDirectly, canWrite, errorKeyFor, isLiveConfirmed, maskSecret, needsLiveConfirm, parseValueInput, pendingFor, proposedDisplay, statusKey, statusTone,
} from "../../integrations/integrations";
import type { ChangeRequest, IntegrationField } from "../../integrations/integrationsApi";
import { SECRET_PLAINTEXT, capsFor, field } from "./fixtures";

const cr = (over: Partial<ChangeRequest>): ChangeRequest => ({
  id: "1", settingKey: "integrations.toss.mode", proposedValue: "live", status: "PENDING",
  requestedAt: "2026-12-01T00:00:00Z", applicableAt: "2026-12-02T00:00:00Z", appliedAt: null, ...over,
});

describe("maskSecret", () => {
  it("shows only the last 4 behind a mask", () => {
    expect(maskSecret({ set: true, last4: "9f3a" })).toBe("•••• 9f3a");
  });
  it("returns null when not set", () => {
    expect(maskSecret({ set: false, last4: null })).toBeNull();
  });
  it("never shows more than 4 characters even if the server sends more", () => {
    expect(maskSecret({ set: true, last4: SECRET_PLAINTEXT })).toBe("•••• 9f3a");
  });
  it("ignores a leaked value field", () => {
    const leaky = { set: true, last4: null, value: SECRET_PLAINTEXT };
    expect(maskSecret(leaky)).toBe("••••");
  });
});

describe("status", () => {
  it("maps status to tone and copy key", () => {
    expect(statusTone("ACTIVE")).toBe("success");
    expect(statusTone("ERROR")).toBe("danger");
    expect(statusTone("DORMANT")).toBe("neutral");
    expect(statusTone("WHATEVER")).toBe("neutral");
    expect(statusKey("ERROR")).toBe("cc.integrations.status.ERROR");
    expect(statusKey("nope")).toBe("cc.integrations.status.DORMANT");
  });
});

describe("live confirm", () => {
  it("requires exactly LIVE", () => {
    expect(isLiveConfirmed("LIVE")).toBe(true);
    expect(isLiveConfirmed(" LIVE ")).toBe(true);
    expect(isLiveConfirmed("live")).toBe(false);
    expect(isLiveConfirmed("LIV")).toBe(false);
  });
  it("applies only to mode -> live", () => {
    expect(needsLiveConfirm({ kind: "ENUM", name: "mode" }, "live")).toBe(true);
    expect(needsLiveConfirm({ kind: "ENUM", name: "mode" }, "test")).toBe(false);
    expect(needsLiveConfirm({ kind: "VALUE", name: "sender" }, "live")).toBe(false);
  });
});

describe("capabilities", () => {
  it("writes only when the key capability says write", () => {
    expect(canWrite(capsFor(true), "integrations.toss.mode")).toBe(true);
    expect(canWrite(capsFor(false), "integrations.toss.mode")).toBe(false);
    expect(canWrite({}, "integrations.toss.mode")).toBe(false);
  });
});

describe("change requests", () => {
  it("filters pending for a key, newest first", () => {
    const rows = [
      cr({ id: "a", requestedAt: "2026-12-01T00:00:00Z" }),
      cr({ id: "b", requestedAt: "2026-12-03T00:00:00Z" }),
      cr({ id: "c", status: "APPLIED" }),
      cr({ id: "d", settingKey: "integrations.toss.enabled" }),
    ];
    expect(pendingFor(rows, "integrations.toss.mode").map((r) => r.id)).toEqual(["b", "a"]);
  });
  it("allows apply only after applicableAt", () => {
    const at = Date.parse("2026-12-02T00:00:00Z");
    expect(canApply(cr({}), at - 1)).toBe(false);
    expect(canApply(cr({}), at)).toBe(true);
    expect(canApply(cr({ applicableAt: "garbage" }), at)).toBe(false);
  });
  it("never displays a secret proposed value raw", () => {
    expect(proposedDisplay("SECRET", { redacted: true, last4: "9f3a" })).toEqual({ kind: "masked", text: "•••• 9f3a" });
    expect(proposedDisplay("SECRET", { redacted: true, cleared: true })).toEqual({ kind: "cleared" });
    expect(proposedDisplay("SECRET", SECRET_PLAINTEXT)).toEqual({ kind: "hidden" });
    expect(proposedDisplay("ENUM", "live")).toEqual({ kind: "value", text: "live" });
  });
});

describe("parseValueInput", () => {
  it("parses JSON objects and rejects others", () => {
    expect(parseValueInput(true, '{"a":"b"}')).toEqual({ ok: true, value: { a: "b" } });
    expect(parseValueInput(true, "[1]")).toEqual({ ok: false, errorKey: "cc.integrations.err.jsonObject" });
    expect(parseValueInput(true, "{")).toEqual({ ok: false, errorKey: "cc.integrations.err.json" });
    expect(parseValueInput(false, "  01012345678 ")).toEqual({ ok: true, value: "01012345678" });
    expect(parseValueInput(false, "  ")).toEqual({ ok: false, errorKey: "cc.integrations.err.empty" });
  });
});

describe("errorKeyFor", () => {
  it("maps known codes only", () => {
    expect(errorKeyFor("COOLDOWN_ACTIVE")).toBe("cc.integrations.err.COOLDOWN_ACTIVE");
    expect(errorKeyFor("HTTP_500")).toBeNull();
    expect(errorKeyFor(undefined)).toBeNull();
  });
});

describe("canSetupDirectly", () => {
  const f = (over: Partial<IntegrationField> & Pick<IntegrationField, "kind">): IntegrationField =>
    field({ key: "integrations.turnstile.site_key", name: "site_key", ...over });
  it("offers the setup card for an unset secret or blank value", () => {
    expect(canSetupDirectly(f({ kind: "SECRET", set: false }))).toBe(true);
    expect(canSetupDirectly(f({ kind: "VALUE", value: "" }))).toBe(true);
    expect(canSetupDirectly(f({ kind: "VALUE", value: null }))).toBe(true);
  });
  it("routes stored values, toggles and choices through a change request", () => {
    expect(canSetupDirectly(f({ kind: "SECRET", set: true, last4: "9f3a" }))).toBe(false);
    expect(canSetupDirectly(f({ kind: "VALUE", value: "abc" }))).toBe(false);
    expect(canSetupDirectly(f({ kind: "BOOL", value: false }))).toBe(false);
    expect(canSetupDirectly(f({ kind: "ENUM", value: "none" }))).toBe(false);
  });
  it("never offers it for JSON fields", () => {
    expect(canSetupDirectly(f({ kind: "VALUE", name: "template_codes", value: null }))).toBe(false);
  });
});

describe("errorKeyFor ALREADY_CONFIGURED", () => {
  it("has dedicated copy", () => {
    expect(errorKeyFor("ALREADY_CONFIGURED")).toBe("cc.integrations.err.ALREADY_CONFIGURED");
  });
});
