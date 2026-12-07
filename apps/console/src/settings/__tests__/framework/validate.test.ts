import { validateValue, validateCidrs } from "../../schema/validate";
import { SPECS } from "./fixtures";

const spec = (key: string) => SPECS.find((s) => s.key === key)!;

describe("validateValue", () => {
  it("accepts null as reset to default", () => {
    expect(validateValue(spec("t.int"), null)).toBeNull();
  });

  it("enforces numeric bounds and integers", () => {
    expect(validateValue(spec("t.int"), 0)).toBe("cc.err.min");
    expect(validateValue(spec("t.int"), 101)).toBe("cc.err.max");
    expect(validateValue(spec("t.int"), 1.5)).toBe("cc.err.integer");
    expect(validateValue(spec("t.int"), Number.NaN)).toBe("cc.err.number");
    expect(validateValue(spec("t.decimal"), 2.5)).toBeNull();
  });

  it("enforces enum choices and text length", () => {
    expect(validateValue(spec("t.enum"), "other")).toBe("cc.err.choice");
    expect(validateValue(spec("t.text"), "x".repeat(61))).toBe("cc.err.maxChars");
  });

  it("checks colour as #RRGGBB", () => {
    expect(validateValue(spec("t.color"), "#8B70FF")).toBeNull();
    expect(validateValue(spec("t.color"), "red")).toBe("cc.err.hex");
  });

  it("validates CIDR lists line by line", () => {
    expect(validateValue(spec("t.cidr"), ["10.0.0.0/8", "2001:db8::/32"])).toBeNull();
    expect(validateValue(spec("t.cidr"), ["10.0.0.0/33"])).toBe("cc.err.cidr");
    expect(validateCidrs("")).toBeNull();
  });

  it("refuses any value for SECRET_REF", () => {
    expect(validateValue(spec("t.secret"), "abc")).toBe("cc.err.secret");
  });
});
