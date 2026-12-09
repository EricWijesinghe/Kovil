import type { Fit, Product, SizeRow, Variant } from "../api/types";

export type Garment = "tee" | "shirt" | "hoodie" | "knit" | "coat" | "trousers" | "skirt" | "shorts";

export interface Palette {
  name: string;
  bg: string;
  ink: string;
  fabric: string;
  shade: string;
}

const SELLERS = {
  hanok: { name: "Hanok Thread", representative: "Kim Seo-yeon", mailOrderNo: "2026-서울강남-0001", businessNo: "000-00-00001", contact: "help@example.invalid" },
  stitch: { name: "Seoul Stitch", representative: "Park Jun-ho", mailOrderNo: "2026-서울마포-0002", businessNo: "000-00-00002", contact: "help@example.invalid" },
  namsan: { name: "Namsan Knit", representative: "Lee Ha-eun", mailOrderNo: "2026-서울중구-0003", businessNo: "000-00-00003", contact: "help@example.invalid" },
} as const;

type SellerKey = keyof typeof SELLERS;

const PALETTES: Record<string, Palette> = {
  oat: { name: "Oat", bg: "#F6F1E8", ink: "#B8AA90", fabric: "#CDBFA5", shade: "#8E7F64" },
  navy: { name: "Navy", bg: "#DDE4EF", ink: "#7D8BA5", fabric: "#2F4468", shade: "#17233A" },
  sage: { name: "Sage", bg: "#E4EAE1", ink: "#9AAA92", fabric: "#7D9276", shade: "#4B5C45" },
  clay: { name: "Clay", bg: "#F3E3D8", ink: "#CB9F88", fabric: "#B5714F", shade: "#7A4530" },
  black: { name: "Black", bg: "#DADADF", ink: "#4B4B56", fabric: "#26262E", shade: "#0E0E13" },
  rose: { name: "Rose", bg: "#F4E4E8", ink: "#CCA5B0", fabric: "#C48D9B", shade: "#8A5564" },
};

const CHART: SizeRow[] = [
  { size: "S", chestCm: 96, lengthCm: 68 },
  { size: "M", chestCm: 100, lengthCm: 70 },
  { size: "L", chestCm: 104, lengthCm: 72 },
];

type Category = "tops" | "bottoms" | "outer" | "knit";

interface Spec {
  id: string;
  title: string;
  seller: SellerKey;
  category: Category;
  garment: Garment;
  palette: keyof typeof PALETTES;
  priceKrw: number;
  compareAtKrw?: number;
  fit: Fit;
  /** Stock for S, M, L. Zero marks a sold-out size. */
  stock: readonly [number, number, number];
}

const SPECS: readonly Spec[] = [
  { id: "p-linen-shirt", title: "Washed Linen Shirt", seller: "hanok", category: "tops", garment: "shirt", palette: "oat", priceKrw: 39900, compareAtKrw: 52000, fit: "regular", stock: [4, 0, 2] },
  { id: "p-cotton-tee", title: "Heavyweight Cotton Tee", seller: "stitch", category: "tops", garment: "tee", palette: "black", priceKrw: 24900, fit: "regular", stock: [6, 8, 4] },
  { id: "p-boxy-tee", title: "Boxy Pocket Tee", seller: "hanok", category: "tops", garment: "tee", palette: "sage", priceKrw: 27900, fit: "oversized", stock: [3, 5, 2] },
  { id: "p-zip-hoodie", title: "Brushed Fleece Zip Hoodie", seller: "namsan", category: "tops", garment: "hoodie", palette: "navy", priceKrw: 49000, compareAtKrw: 64000, fit: "relaxed", stock: [2, 4, 0] },
  { id: "p-oxford-shirt", title: "Oxford Button-Down", seller: "stitch", category: "tops", garment: "shirt", palette: "navy", priceKrw: 42000, fit: "regular", stock: [5, 6, 3] },
  { id: "p-garment-tee", title: "Garment-Dyed Tee", seller: "stitch", category: "tops", garment: "tee", palette: "rose", priceKrw: 26900, fit: "regular", stock: [4, 4, 4] },
  { id: "p-wide-pants", title: "Wide Cotton Trousers", seller: "stitch", category: "bottoms", garment: "trousers", palette: "navy", priceKrw: 34500, fit: "relaxed", stock: [0, 8, 3] },
  { id: "p-tapered-chino", title: "Tapered Chino", seller: "hanok", category: "bottoms", garment: "trousers", palette: "oat", priceKrw: 38000, fit: "regular", stock: [5, 5, 5] },
  { id: "p-pleat-skirt", title: "Pleated Midi Skirt", seller: "namsan", category: "bottoms", garment: "skirt", palette: "clay", priceKrw: 36900, fit: "regular", stock: [3, 4, 2] },
  { id: "p-linen-shorts", title: "Linen Shorts", seller: "hanok", category: "bottoms", garment: "shorts", palette: "sage", priceKrw: 29900, fit: "relaxed", stock: [4, 6, 2] },
  { id: "p-utility-cargo", title: "Utility Cargo Trousers", seller: "stitch", category: "bottoms", garment: "trousers", palette: "sage", priceKrw: 45900, fit: "relaxed", stock: [2, 3, 1] },
  { id: "p-a-line-mini", title: "A-line Mini Skirt", seller: "namsan", category: "bottoms", garment: "skirt", palette: "black", priceKrw: 28900, fit: "slim", stock: [6, 2, 0] },
  { id: "p-wool-coat", title: "Double-Breasted Wool Coat", seller: "namsan", category: "outer", garment: "coat", palette: "black", priceKrw: 189000, compareAtKrw: 240000, fit: "regular", stock: [1, 2, 1] },
  { id: "p-cotton-trench", title: "Cotton Trench", seller: "hanok", category: "outer", garment: "coat", palette: "oat", priceKrw: 139000, fit: "regular", stock: [2, 3, 2] },
  { id: "p-chore-coat", title: "Chore Coat", seller: "stitch", category: "outer", garment: "coat", palette: "sage", priceKrw: 98000, fit: "oversized", stock: [3, 4, 2] },
  { id: "p-camel-coat", title: "Camel Overcoat", seller: "namsan", category: "outer", garment: "coat", palette: "clay", priceKrw: 219000, fit: "regular", stock: [1, 1, 0] },
  { id: "p-navy-coat", title: "Unlined Navy Coat", seller: "stitch", category: "outer", garment: "coat", palette: "navy", priceKrw: 129000, fit: "regular", stock: [2, 2, 2] },
  { id: "p-rose-wrap", title: "Rose Wrap Coat", seller: "namsan", category: "outer", garment: "coat", palette: "rose", priceKrw: 159000, fit: "relaxed", stock: [0, 2, 2] },
  { id: "p-knit-cardigan", title: "Chunky Knit Cardigan", seller: "namsan", category: "knit", garment: "knit", palette: "oat", priceKrw: 58000, compareAtKrw: 72000, fit: "oversized", stock: [2, 3, 5] },
  { id: "p-merino-crew", title: "Merino Crew Knit", seller: "namsan", category: "knit", garment: "knit", palette: "navy", priceKrw: 52000, fit: "regular", stock: [4, 4, 2] },
  { id: "p-cable-sweater", title: "Cable Knit Sweater", seller: "hanok", category: "knit", garment: "knit", palette: "clay", priceKrw: 64000, fit: "regular", stock: [3, 2, 1] },
  { id: "p-ribbed-mock", title: "Ribbed Mock Neck", seller: "stitch", category: "knit", garment: "knit", palette: "black", priceKrw: 44000, fit: "slim", stock: [5, 5, 3] },
  { id: "p-waffle-knit", title: "Waffle Knit Sweater", seller: "hanok", category: "knit", garment: "knit", palette: "sage", priceKrw: 46000, fit: "regular", stock: [3, 3, 3] },
  { id: "p-brushed-rose", title: "Brushed Rose Knit", seller: "hanok", category: "knit", garment: "knit", palette: "rose", priceKrw: 49000, fit: "relaxed", stock: [2, 0, 4] },
];

const SIZES = ["S", "M", "L"] as const;

function variantsFor(spec: Spec): Variant[] {
  const color = PALETTES[spec.palette]?.name ?? "Black";
  return SIZES.map((size, i) => ({ id: `${size}-${color}`.toLowerCase(), size, color, stock: spec.stock[i] ?? 0 }));
}

/** Demo badges: NEW for fresh arrivals, BEST for top sellers. */
const NEW_IDS = new Set(["p-zip-hoodie", "p-wool-coat", "p-knit-cardigan", "p-ribbed-mock"]);
const BEST_IDS = new Set(["p-linen-shirt", "p-cotton-tee", "p-wool-coat", "p-merino-crew"]);

const DEMO_DESCRIPTION = "An easy-fit piece in soft fabric.";
const DEMO_ORIGINAL_DESCRIPTION = "부드러운 소재의 편한 핏 상품입니다.";

/** Seller identity block for a demo product (checkout shows it per seller group). */
export function demoSellerOf(productId: string): (typeof SELLERS)[SellerKey] {
  const spec = SPECS.find((s) => s.id === productId);
  if (!spec) throw new Error(`demo product missing: ${productId}`);
  return SELLERS[spec.seller];
}

function toProduct(spec: Spec): Product {
  const palette = PALETTES[spec.palette];
  if (!palette) throw new Error(`unknown palette ${spec.palette}`);
  const seller = SELLERS[spec.seller];
  return {
    id: spec.id,
    title: spec.title,
    brand: seller.name,
    category: spec.category,
    priceKrw: spec.priceKrw,
    shippingKrw: spec.priceKrw >= 50_000 ? 0 : 3_000,
    freeShippingMinKrw: 50_000,
    ...(spec.compareAtKrw === undefined ? {} : { compareAtKrw: spec.compareAtKrw }),
    fit: spec.fit,
    originCountry: "KR",
    images: [],
    variants: variantsFor(spec),
    sizeChart: CHART,
    seller,
    isNew: NEW_IDS.has(spec.id),
    isBest: BEST_IDS.has(spec.id),
    // Demo translation: English text with the Korean original kept for the Details toggle.
    description: DEMO_DESCRIPTION,
    originalTitle: spec.title,
    originalDescription: DEMO_ORIGINAL_DESCRIPTION,
    originalImages: [],
    originalAvailable: true,
  };
}

/** Demo and dev mock catalog (24 clothing products). No images until licensed product photos exist (design v1.3 P0-7). Prices are integer KRW. */
export const MOCK_PRODUCTS: Product[] = SPECS.map(toProduct);
