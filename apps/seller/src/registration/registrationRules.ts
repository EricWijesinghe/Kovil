import { SellerApiError } from "../apiError";
import type { ProductStatus } from "../productApi";
import type { CategoryNode } from "./registrationApi";

export interface LeafCategory {
  readonly id: string;
  readonly slug: string;
  readonly label: string;
}

/** Mirrors ProductDraftValidator / SellerProductDraft limits. */
export const REG_TITLE_MAX = 200;
export const REG_BRAND_MAX = 100;
export const REG_DESCRIPTION_MAX = 10000;
export const REG_SIZE_MAX = 16;
export const REG_COLOR_MAX = 32;
export const REG_STOCK_MAX = 1000000;
export const REG_CM_MAX = 999;

export interface RegBasic {
  readonly title: string;
  readonly brand: string;
  readonly categoryId: string;
  readonly categorySlug: string;
  readonly categoryPath: string;
  readonly description: string;
}

export interface RegVariant {
  readonly size: string;
  readonly color: string;
  readonly stock: string;
}

/** Raw input strings per size; converted to SizeRow only when submitting. */
export interface RegMeasure {
  readonly chestCm: string;
  readonly waistCm: string;
  readonly lengthCm: string;
}

export interface RegAttributeSpec {
  readonly key: string;
  readonly required: boolean;
}

export const EMPTY_BASIC: RegBasic = { title: "", brand: "", categoryId: "", categorySlug: "", categoryPath: "", description: "" };

export type BasicProblem = "title" | "titleTooLong" | "brandTooLong" | "descriptionTooLong" | "category";

/** First basic-info rule the form breaks, or null. Title and category are required. */
export function basicProblem(basic: RegBasic): BasicProblem | null {
  if (basic.title.trim() === "") return "title";
  if (basic.title.trim().length > REG_TITLE_MAX) return "titleTooLong";
  if (basic.brand.trim().length > REG_BRAND_MAX) return "brandTooLong";
  if (basic.description.length > REG_DESCRIPTION_MAX) return "descriptionTooLong";
  if (basic.categoryId === "") return "category";
  return null;
}

export type VariantProblem = "empty" | "size" | "color" | "stock" | "duplicate";

/** First option rule broken across all variant rows, or null. Stock must be a whole number 0..max. */
export function variantProblem(variants: readonly RegVariant[]): VariantProblem | null {
  if (variants.length === 0) return "empty";
  const seen = new Set<string>();
  for (const v of variants) {
    const size = v.size.trim();
    const color = v.color.trim();
    if (size === "" || size.length > REG_SIZE_MAX) return "size";
    if (color === "" || color.length > REG_COLOR_MAX) return "color";
    if (!isWholeInRange(v.stock, REG_STOCK_MAX)) return "stock";
    const key = `${size}\u0000${color}`;
    if (seen.has(key)) return "duplicate";
    seen.add(key);
  }
  return null;
}

/** Distinct sizes in first-seen order; the size chart needs one row per size. */
export function uniqueSizes(variants: readonly RegVariant[]): readonly string[] {
  const out: string[] = [];
  for (const v of variants) {
    const size = v.size.trim();
    if (size !== "" && !out.includes(size)) out.push(size);
  }
  return out;
}

/** Parses a centimetre input: blank is null, otherwise a non-negative number up to REG_CM_MAX with at most 1 decimal. */
export function parseCm(raw: string): number | null {
  const trimmed = raw.trim();
  if (!/^\d{1,3}(\.\d)?$/.test(trimmed)) return null;
  const value = Number(trimmed);
  return value <= REG_CM_MAX ? value : null;
}

/** Sizes whose measurement row lacks the required chest or length. Waist is optional. */
export function sizesMissingMeasure(sizes: readonly string[], measures: Readonly<Record<string, RegMeasure>>): readonly string[] {
  return sizes.filter((size) => {
    const m = measures[size];
    return m === undefined || parseCm(m.chestCm) === null || parseCm(m.lengthCm) === null;
  });
}

/** Category attribute keys that are required and still blank. An empty list means the labelling step can pass. */
export function missingRequiredAttributes(specs: readonly RegAttributeSpec[], values: Readonly<Record<string, string>>): readonly string[] {
  return specs.filter((s) => s.required && (values[s.key] ?? "").trim() === "").map((s) => s.key);
}

/** Leaf categories only, with a `A › B › C` path label, so a seller picks the most specific node. */
export function leafCategories(nodes: readonly CategoryNode[], parentPath: readonly string[] = []): readonly LeafCategory[] {
  return nodes.flatMap((node) => {
    const path = [...parentPath, node.name];
    if (node.children.length === 0) return [{ id: node.id, slug: node.slug, label: path.join(" › ") }];
    return leafCategories(node.children, path);
  });
}

function isWholeInRange(raw: string, max: number): boolean {
  const trimmed = raw.trim();
  if (!/^\d+$/.test(trimmed)) return false;
  const value = Number(trimmed);
  return Number.isSafeInteger(value) && value <= max;
}

/** Result of a submitted draft, read from the server status only. Review and live count as accepted; anything else needs fixing. */
export function registrationOutcome(status: ProductStatus): "review" | "failed" {
  return status === "PENDING_REVIEW" || status === "LIVE" ? "review" : "failed";
}

/** i18n suffix for a failed registration call. Unknown codes fall back to the generic message. */
export function submitErrorKey(error: unknown): "illegal" | "validation" | "generic" {
  if (!(error instanceof SellerApiError)) return "generic";
  if (error.code === "ILLEGAL_TRANSITION") return "illegal";
  if (error.code === "VALIDATION_FAILED") return "validation";
  return "generic";
}
