import { confirmSatisfied, confirmVerb, dangerousKeys, isDangerous, moveOf } from "../../framework/danger";
import { SPECS, diff } from "./fixtures";

const specOf = (key: string) => SPECS.find((s) => s.key === key);

describe("dangerous direction", () => {
  it("flags only the key's dangerous direction", () => {
    const lower = diff({ key: "checkout.payment_request_hours", old: 48, new: 24, dangerDirection: "DOWN" });
    const raise = diff({ key: "checkout.payment_request_hours", old: 48, new: 96, dangerDirection: "DOWN" });
    expect(moveOf(lower, specOf(lower.key))).toBe("DOWN");
    expect(isDangerous(lower, specOf(lower.key))).toBe(true);
    expect(isDangerous(raise, specOf(raise.key))).toBe(false);
  });

  it("treats unordered or reset changes as dangerous when a direction is set", () => {
    const reset = diff({ key: "t.money", old: 5000, new: null, dangerDirection: "UP" });
    expect(isDangerous(reset, specOf("t.money"))).toBe(true);
  });

  it("never flags keys with dangerDirection NONE", () => {
    const e = diff({ key: "t.int", old: 1, new: 2 });
    expect(isDangerous(e, specOf("t.int"))).toBe(false);
  });

  it("orders booleans and enums", () => {
    const off = diff({ key: "checkout.enabled", old: true, new: false, dangerDirection: "DOWN" });
    expect(isDangerous(off)).toBe(true);
    const enumUp = diff({ key: "t.enum", old: "full", new: "percent", dangerDirection: "DOWN" });
    expect(moveOf(enumUp, specOf("t.enum"))).toBe("UP");
  });

  it("maps the verb from the dangerous direction", () => {
    expect(confirmVerb("DOWN")).toBe("cc.verb.lower");
    expect(confirmVerb("UP")).toBe("cc.verb.raise");
  });

  it("requires every dangerous key typed exactly", () => {
    const entries = [diff({ key: "a.one", old: 2, new: 1, dangerDirection: "DOWN" }), diff({ key: "a.two", old: 1, new: 0, dangerDirection: "DOWN" })];
    const keys = dangerousKeys(entries, () => undefined);
    expect(keys).toEqual(["a.one", "a.two"]);
    expect(confirmSatisfied(keys, { "a.one": "a.one" })).toBe(false);
    expect(confirmSatisfied(keys, { "a.one": "a.one", "a.two": "a.two " })).toBe(false);
    expect(confirmSatisfied(keys, { "a.one": "a.one", "a.two": "a.two" })).toBe(true);
  });
});
