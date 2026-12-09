import type { Fit } from "../../api/types";
import type { ColorOption, SellerProductDraft, SizeRow } from "./sellerApi";

export const PRODUCT_STEPS = ["photos", "basics", "variants", "sizeChart", "shipping", "preview"] as const;
export type ProductStep = (typeof PRODUCT_STEPS)[number];

export interface ProductWizardDraft {
  photos: string[];
  titleKo: string;
  titleEn: string;
  brand: string;
  categoryId: string;
  priceKrw: number;
  fit: Fit;
  description: string;
  sizes: string[];
  colors: string[];
  /** Free colour name (see colorKey) to the standard colour code it is linked to (S-08). */
  colorLinks: Record<string, string>;
  /** Keyed by `${size}|${color}` (lowercased), so the matrix survives size and colour reordering. */
  stock: Record<string, number>;
  sizeChart: SizeRow[];
  originCountry: string;
}

export const emptyProductDraft: ProductWizardDraft = {
  photos: [], titleKo: "", titleEn: "", brand: "", categoryId: "", priceKrw: 0, fit: "regular",
  description: "", sizes: [], colors: [], colorLinks: {}, stock: {}, sizeChart: [], originCountry: "",
};

/** Limits from openapi.yaml SellerProductDraft. */
export const LIMITS = {
  photos: 20, title: 200, brand: 100, description: 10000, sizeLen: 16, colorLen: 32,
  variants: 200, sizeChart: 50, stock: 1000000, minPrice: 100,
} as const;

export type ProductError = string; // i18n code under seller.product.error.<code>

export const stockKey = (size: string, color: string) => `${size}|${color}`.toLowerCase();
/** Free colour names compare trimmed and lowercased, as the server matches them. */
export const colorKey = (color: string) => color.trim().toLowerCase();

/** Links a free colour name to a standard colour code. Returns a new draft. */
export const linkColor = (d: ProductWizardDraft, color: string, code: string): ProductWizardDraft =>
  ({ ...d, colorLinks: { ...d.colorLinks, [colorKey(color)]: code } });

/** Standard colour a free name matches by code, English name or Korean name; undefined when none. */
export function matchStandardColor(color: string, options: ColorOption[]): string | undefined {
  const key = colorKey(color);
  return options.find((o) => [o.code, o.nameEn, o.nameKo].some((n) => n.toLowerCase() === key))?.code;
}

const uniqueCount = (xs: string[]) => new Set(xs.map((x) => x.toLowerCase())).size;

/** Size x colour matrix to contract variants. Missing stock cells default to 0. */
export function buildVariants(d: ProductWizardDraft): SellerProductDraft["variants"] {
  // Stock keys may arrive in any case; normalise them the way stockKey writes them.
  const stock = Object.fromEntries(Object.entries(d.stock).map(([k, v]): [string, number] => [k.toLowerCase(), v]));
  return d.sizes.flatMap((size) =>
    d.colors.map((color) => {
      const link = d.colorLinks[colorKey(color)];
      return { size, color, ...(link ? { colorStandard: link } : {}), stock: stock[stockKey(size, color)] ?? 0 };
    }),
  );
}

function photoErrors(d: ProductWizardDraft): ProductError[] {
  if (d.photos.length === 0) return ["photosRequired"];
  if (d.photos.length > LIMITS.photos || d.photos.some((u) => !/^https:\/\/\S+$/.test(u))) return ["photoInvalid"];
  return [];
}

function basicsErrors(d: ProductWizardDraft): ProductError[] {
  const errors: ProductError[] = [];
  const ko = d.titleKo.trim();
  if (!ko || ko.length > LIMITS.title) errors.push("titleKoInvalid");
  if (d.titleEn.trim().length > LIMITS.title) errors.push("titleEnTooLong");
  if (!d.brand.trim() || d.brand.trim().length > LIMITS.brand) errors.push("brandInvalid");
  if (!d.categoryId.trim()) errors.push("categoryRequired");
  if (!Number.isInteger(d.priceKrw) || d.priceKrw < LIMITS.minPrice) errors.push("priceInvalid");
  if (d.description.length > LIMITS.description) errors.push("descriptionTooLong");
  return errors;
}

function variantErrors(d: ProductWizardDraft): ProductError[] {
  const errors: ProductError[] = [];
  if (d.sizes.length === 0 || d.colors.length === 0) return ["variantsRequired"];
  if (uniqueCount(d.sizes) !== d.sizes.length || uniqueCount(d.colors) !== d.colors.length) errors.push("duplicateAxis");
  if (d.sizes.some((s) => !s.trim() || s.length > LIMITS.sizeLen) || d.colors.some((c) => !c.trim() || c.length > LIMITS.colorLen)) {
    errors.push("axisLabelInvalid");
  }
  if (d.colors.some((c) => !d.colorLinks[colorKey(c)])) errors.push("colorUnlinked");
  if (d.sizes.length * d.colors.length > LIMITS.variants) errors.push("variantsTooMany");
  const stocks = Object.values(d.stock);
  if (stocks.some((s) => !Number.isInteger(s) || s < 0 || s > LIMITS.stock)) errors.push("stockInvalid");
  return errors;
}

function sizeChartErrors(d: ProductWizardDraft): ProductError[] {
  if (d.sizeChart.length > LIMITS.sizeChart) return ["sizeChartTooLong"];
  const names = d.sizeChart.map((r) => r.size.trim().toLowerCase());
  const bad = d.sizeChart.some((r) =>
    !r.size.trim() || r.size.length > LIMITS.sizeLen || [r.chestCm, r.waistCm, r.lengthCm].some((v) => v !== undefined && !(v >= 0)),
  );
  if (bad) return ["sizeChartInvalid"];
  return new Set(names).size === names.length ? [] : ["sizeChartDuplicate"];
}

function shippingErrors(d: ProductWizardDraft): ProductError[] {
  return d.originCountry === "" || /^[A-Z]{2}$/.test(d.originCountry) ? [] : ["originCountryInvalid"];
}

/** Per-step validation. The preview step validates everything. Codes are i18n keys. */
export function validateStep(step: ProductStep, d: ProductWizardDraft): ProductError[] {
  switch (step) {
    case "photos": return photoErrors(d);
    case "basics": return basicsErrors(d);
    case "variants": return variantErrors(d);
    case "sizeChart": return sizeChartErrors(d);
    case "shipping": return shippingErrors(d);
    case "preview": return PRODUCT_STEPS.filter((s) => s !== "preview").flatMap((s) => validateStep(s, d));
  }
}

/** Builds the contract body. titleEn and per-variant price have no contract field yet (see wiring doc). */
export function toProductDraft(d: ProductWizardDraft): SellerProductDraft {
  const description = d.description.trim();
  const origin = d.originCountry.trim();
  return {
    title: d.titleKo.trim(),
    brand: d.brand.trim(),
    categoryId: d.categoryId,
    priceKrw: d.priceKrw,
    fit: d.fit,
    ...(description ? { description } : {}),
    ...(origin ? { originCountry: origin } : {}),
    variants: buildVariants(d),
    sizeChart: d.sizeChart,
    images: d.photos,
  };
}

export function nextProductStep(step: ProductStep): ProductStep {
  const i = PRODUCT_STEPS.indexOf(step);
  return PRODUCT_STEPS[Math.min(i + 1, PRODUCT_STEPS.length - 1)] ?? step;
}

export function prevProductStep(step: ProductStep): ProductStep {
  const i = PRODUCT_STEPS.indexOf(step);
  return PRODUCT_STEPS[Math.max(i - 1, 0)] ?? step;
}
