import { afterEach, beforeAll, describe, expect, it } from "vitest";
import { cleanup, renderUi } from "./harness";
import { FieldRenderer } from "../../framework/FieldRenderer";
import { SPECS } from "./fixtures";
import type { SettingSpec } from "../../schema/types";

beforeAll(() => {
  (globalThis as { IS_REACT_ACT_ENVIRONMENT?: boolean }).IS_REACT_ACT_ENVIRONMENT = true;
});
afterEach(cleanup);

const specOf = (key: string): SettingSpec => SPECS.find((s) => s.key === key)!;

const mount = (key: string, value: unknown = specOf(key).default) =>
  renderUi(<FieldRenderer id={`f-${key}`} spec={specOf(key)} value={value} disabled={false} onChange={() => undefined} />);

// Per-type shape checks. Copy is not loaded in tests, so i18n keys render as-is.
describe("schema renderer, one control per type", () => {
  it("BOOL renders a labelled switch", () => {
    const el = mount("t.bool").querySelector<HTMLInputElement>("input");
    expect(el?.type).toBe("checkbox");
    expect(el?.getAttribute("role")).toBe("switch");
    expect(el?.checked).toBe(true);
  });

  it.each(["t.int", "t.decimal", "t.percent", "t.money", "t.duration"])("%s renders a number input with bounds", (key) => {
    const el = mount(key).querySelector<HTMLInputElement>("input");
    expect(el?.type).toBe("number");
    expect(el?.min).toBe(String(specOf(key).min));
    expect(el?.max).toBe(String(specOf(key).max));
  });

  it("DECIMAL uses any step, INT uses 1", () => {
    expect(mount("t.decimal").querySelector("input")?.step).toBe("any");
    expect(mount("t.int").querySelector("input")?.step).toBe("1");
  });

  it("TEXT renders a text input capped at maxChars", () => {
    const el = mount("t.text").querySelector<HTMLInputElement>("input");
    expect(el?.type).toBe("text");
    expect(el?.maxLength).toBe(60);
    expect(el?.value).toBe("KOVIL");
  });

  it("ENUM renders a select with every choice", () => {
    const el = mount("t.enum").querySelector<HTMLSelectElement>("select");
    expect([...(el?.options ?? [])].map((o) => o.value)).toEqual(["full", "percent"]);
    expect(el?.value).toBe("full");
  });

  it("JSON renders a textarea with pretty-printed value", () => {
    const el = mount("t.json").querySelector<HTMLTextAreaElement>("textarea");
    expect(el?.value).toBe('[\n  "mon"\n]');
  });

  it("SECRET_REF shows presence only, no input", () => {
    const host = mount("t.secret");
    expect(host.querySelector("input,textarea,select")).toBeNull();
    expect(host.textContent).toContain("cc.secret.notSet");
  });

  it("SEMVER falls back to a text input", () => {
    expect(mount("t.semver").querySelector("input")?.type).toBe("text");
  });

  it("COLOR widget renders swatch and hex text", () => {
    const inputs = mount("t.color").querySelectorAll<HTMLInputElement>("input");
    expect(inputs[0]?.type).toBe("color");
    expect(inputs[1]?.value).toBe("#8B70FF");
  });

  it("CIDR_LIST widget renders one entry per line", () => {
    const el = mount("t.cidr", ["10.0.0.0/8", "192.168.0.0/16"]).querySelector<HTMLTextAreaElement>("textarea");
    expect(el?.value).toBe("10.0.0.0/8\n192.168.0.0/16");
  });

  it("TEMPLATE widget shows a character counter", () => {
    const host = mount("t.template", "hello");
    expect(host.querySelector("textarea")?.value).toBe("hello");
    expect(host.textContent).toContain("5/500");
  });
});
