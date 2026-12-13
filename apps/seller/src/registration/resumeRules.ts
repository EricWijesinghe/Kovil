import type { SellerProduct } from "../productApi";
import { EMPTY_EXPOSURE } from "./exposureRules";
import type { RegDraft } from "./RegistrationContext";
import type { LeafCategory, RegMeasure, RegVariant } from "./registrationRules";
import { shippingFromOptions } from "./shippingRules";

/** Only a DRAFT is reopened in the wizard; other statuses go through edit/review flows. */
export function canResume(product: Pick<SellerProduct, "status">): boolean {
  return product.status === "DRAFT";
}

function cmText(value: number | null | undefined): string {
  return value === null || value === undefined ? "" : String(value);
}

/**
 * Wizard state for a saved draft: step 1 (category from the leaf list, price, shipping), options,
 * measurements and images. Exposure picks start empty; step 6 writes them again on submit.
 */
export function draftFromProduct(product: SellerProduct, leaves: readonly LeafCategory[]): RegDraft {
  const leaf = leaves.find((l) => l.id === product.categoryId);
  const variants: RegVariant[] = product.variants.map((v) => ({ size: v.size, color: v.color, stock: String(v.stock) }));
  const measures: Record<string, RegMeasure> = {};
  for (const row of product.sizeChart ?? []) {
    measures[row.size] = { chestCm: cmText(row.chestCm), waistCm: cmText(row.waistCm), lengthCm: cmText(row.lengthCm) };
  }
  return {
    basic: {
      title: product.title,
      brand: product.brand ?? "",
      categoryId: leaf?.id ?? "",
      categorySlug: leaf?.slug ?? "",
      categoryPath: leaf?.label ?? "",
      priceKrw: String(product.priceKrw),
      description: product.description ?? "",
    },
    shipping: shippingFromOptions(product.shipping),
    variants,
    measures,
    attributes: {},
    images: product.images,
    exposure: EMPTY_EXPOSURE,
    productId: product.id,
    outcome: null,
  };
}
