import { readFileSync } from "node:fs";
import { describe, expect, it, vi } from "vitest";

// Render tests without a renderer: primitives are plain function components, so calling them yields the element tree.
// Host components become string tags, so the tree is inspectable as { type, props }.
vi.mock("react-native", () => ({
  StyleSheet: { create: <T,>(s: T) => s, hairlineWidth: 1 },
  View: "View",
  Text: "Text",
  ActivityIndicator: "ActivityIndicator",
  Platform: { OS: "web" },
}));
vi.mock("@expo/vector-icons", () => ({ Ionicons: "Ionicons" }));
vi.mock("./Press", () => ({ Press: "Press" }));
vi.mock("./Txt", () => ({ Txt: "Txt" }));
vi.mock("./tokens", () => ({
  color: {
    text: "#T-text", textDim: "#T-dim", danger: "#T-danger", onDanger: "#T-onDanger",
    action: { bg: "#T-actionBg", onBg: "#T-actionOn" },
    savings: { bg: "#T-savingsBg", onBg: "#T-savingsOn", text: "#T-savingsText" },
    brand: { bg: "#T-brandBg", onBg: "#T-brandOn" },
    sparkle: { bg: "#T-sparkleBg", onBg: "#T-sparkleOn" },
    solidGlass: "#T-solid", solidGlassBorder: "#T-solidBorder",
    surface: { calm: { bg: "#T-calm", border: "#T-calmBorder" } },
  },
  radius: { md: 12, lg: 16, pill: 999 },
  space: { xs: 2, sm: 8, md: 12, lg: 16, xl: 24, xxl: 32 },
}));

import { color } from "./tokens";
import { Button } from "./Button";
import { Chip, Badge } from "./Chip";
import { GlassCard } from "./GlassCard";
import { GlassTile } from "./GlassTile";
import { Price } from "./Price";

interface El { type: unknown; props: Record<string, unknown> }

/** Depth-first list of every element in a rendered tree. */
function elements(node: unknown): El[] {
  if (Array.isArray(node)) return node.flatMap(elements);
  if (!node || typeof node !== "object" || !("props" in node)) return [];
  const el = node as El;
  return [el, ...elements(el.props.children)];
}

const ofType = (tree: unknown, type: string) => elements(tree).filter((e) => e.type === type);

/** Merges a style prop (object or nested array) into one flat object. */
function flat(style: unknown): Record<string, unknown> {
  if (Array.isArray(style)) return Object.assign({}, ...style.map(flat));
  return style && typeof style === "object" ? (style as Record<string, unknown>) : {};
}

describe("Button", () => {
  it("primary is black with white label", () => {
    const tree = Button({ label: "Add" });
    const fill = ofType(tree, "View").map((e) => flat(e.props.style)).find((s) => s.backgroundColor);
    expect(fill?.backgroundColor).toBe(color.action.bg);
    expect(ofType(tree, "Txt")[0]?.props.tone).toBe(color.action.onBg);
  });

  it("pay is the pink checkout fill with its own label colour", () => {
    const tree = Button({ label: "Pay", kind: "pay" });
    const fill = ofType(tree, "View").map((e) => flat(e.props.style)).find((s) => s.backgroundColor);
    expect(fill?.backgroundColor).toBe(color.savings.bg);
    expect(ofType(tree, "Txt")[0]?.props.tone).toBe(color.savings.onBg);
  });

  it("glass is a flat outlined secondary, not glass", () => {
    const tree = Button({ label: "Help", kind: "glass" });
    const fill = ofType(tree, "View").map((e) => flat(e.props.style)).find((s) => s.backgroundColor);
    expect(fill?.backgroundColor).toBe(color.solidGlass);
    expect(fill?.borderColor).toBe(color.solidGlassBorder);
    expect(ofType(tree, "Txt")[0]?.props.tone).toBe(color.text);
  });

  it("disabled and busy states drop the press handler and show a spinner when busy", () => {
    const onPress = vi.fn();
    const disabled = Button({ label: "Add", onPress, disabled: true });
    expect(ofType(disabled, "Press")[0]?.props.onPress).toBeUndefined();
    const busy = Button({ label: "Add", onPress, busy: true });
    expect(ofType(busy, "ActivityIndicator")).toHaveLength(1);
  });

  it("forwards onPress when enabled", () => {
    const onPress = vi.fn();
    expect(ofType(Button({ label: "Add", onPress }), "Press")[0]?.props.onPress).toBe(onPress);
  });
});

describe("Chip", () => {
  it("selected is the pink selection wash with ink label and selected a11y state", () => {
    const tree = Chip({ label: "All", selected: true });
    const pill = ofType(tree, "View").map((e) => flat(e.props.style)).find((s) => s.backgroundColor);
    expect(pill?.backgroundColor).toBe(color.brand.bg);
    expect(ofType(tree, "Txt")[0]?.props.tone).toBe(color.brand.onBg);
    expect(ofType(tree, "Press")[0]?.props.accessibilityState).toEqual({ selected: true });
  });

  it("unselected is flat with a hairline border, never pink", () => {
    const pill = ofType(Chip({ label: "Shoes" }), "View").map((e) => flat(e.props.style)).find((s) => s.backgroundColor);
    expect(pill?.backgroundColor).toBe(color.solidGlass);
    expect(pill?.borderColor).toBe(color.solidGlassBorder);
  });

  it("Badge uses the sparkle tint by default", () => {
    const tree = Badge({ label: "NEW" });
    expect(flat(ofType(tree, "View")[0]?.props.style).backgroundColor).toBe(color.sparkle.bg);
  });
});

describe("GlassCard", () => {
  it("is a flat content surface and keeps its children and caller style", () => {
    const tree = GlassCard({ children: "body", style: { margin: 4 } });
    const style = flat(ofType(tree, "View")[0]?.props.style);
    expect(style.backgroundColor).toBe(color.solidGlass);
    expect(style.borderRadius).toBe(16);
    expect(style.margin).toBe(4);
    expect(ofType(tree, "View")[0]?.props.children).toBe("body");
  });
});

describe("GlassTile", () => {
  it("renders a flat calm tile with the label as its accessible name", () => {
    const onPress = vi.fn();
    const tree = GlassTile({ label: "Outer", onPress, width: 120 });
    const press = ofType(tree, "Press")[0];
    expect(press?.props.accessibilityLabel).toBe("Outer");
    expect(press?.props.onPress).toBe(onPress);
    expect(flat(press?.props.style).width).toBe(120);
    expect(flat(ofType(tree, "View")[0]?.props.style).backgroundColor).toBe(color.surface.calm.bg);
    expect(ofType(tree, "Txt")[0]?.props.children).toBe("Outer");
  });
});

describe("Price", () => {
  it("shows pink discount text and a struck-through compare-at price when on sale", () => {
    const tree = Price({ krw: 79920, compareAtKrw: 99900 });
    const txts = ofType(tree, "Txt");
    expect(txts[0]?.props.tone).toBe(color.savings.text);
    expect(txts[1]?.props.children).toBe("₩99,900");
  });

  it("uses ink and no strike when not discounted", () => {
    const tree = Price({ krw: 50000 });
    expect(ofType(tree, "Txt")).toHaveLength(1);
    expect(ofType(tree, "Txt")[0]?.props.tone).toBe(color.text);
    expect(ofType(tree, "View")[0]?.props.accessibilityLabel).toBe("₩50,000");
  });
});

describe("glass primitives source", () => {
  const files = ["Button", "Chip", "GlassCard", "GlassTile", "Price"];
  it.each(files)("%s.tsx contains no raw colour literals", (name) => {
    const src = readFileSync(new URL(`./${name}.tsx`, import.meta.url), "utf8");
    expect(src).not.toMatch(/#[0-9a-fA-F]{3,8}\b/);
  });
});
