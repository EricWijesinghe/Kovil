import { describe, expect, it } from "vitest";
import { applicationServerKey, webPushState } from "./webPush";

const base = { standalone: true, hasPush: true, permission: "default" as NotificationPermission, subscribed: false };

describe("webPushState", () => {
  it("is unsupported without PushManager or Notification", () => {
    expect(webPushState({ ...base, hasPush: false })).toBe("unsupported");
    expect(webPushState({ ...base, permission: undefined })).toBe("unsupported");
  });

  it("keeps a plain browser tab on email", () => {
    expect(webPushState({ ...base, standalone: false, permission: "granted", subscribed: true })).toBe("browser");
  });

  it("reports blocked, off and on for the installed app", () => {
    expect(webPushState({ ...base, permission: "denied" })).toBe("blocked");
    expect(webPushState(base)).toBe("off");
    expect(webPushState({ ...base, permission: "granted" })).toBe("off");
    expect(webPushState({ ...base, permission: "granted", subscribed: true })).toBe("on");
  });
});

describe("applicationServerKey", () => {
  it("decodes unpadded base64url", () => {
    expect(Array.from(applicationServerKey("-_8"))).toEqual([0xfb, 0xff]);
    expect(Array.from(applicationServerKey("AQID"))).toEqual([1, 2, 3]);
  });
});
