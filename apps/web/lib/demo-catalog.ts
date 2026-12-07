import type { Fit, Product, ProductSummary, SizeRow } from "./api";
import type { CategorySlug } from "./categories";

// Demo catalogue for previews, visual QA and offline builds (no API origin). Art is original SVG drawn here,
// no third-party photography. Only reached when the API is unconfigured outside production (see api.ts).

type Garment = "tee" | "hoodie" | "pants" | "skirt" | "dress" | "coat" | "knit" | "sport";

type Seed = {
  id: string;
  title: string;
  category: CategorySlug;
  priceKrw: number;
  wasKrw?: number;
  garment: Garment;
  palette: number;
};

const SEEDS: readonly Seed[] = [
  { id: "demo-01", title: "Boxy Cotton Tee", category: "tops", priceKrw: 9900, garment: "tee", palette: 0 },
  { id: "demo-02", title: "Ribbed Knit Polo", category: "knitwear", priceKrw: 24000, garment: "knit", palette: 1 },
  { id: "demo-03", title: "Wide Straight Denim", category: "bottoms", priceKrw: 42000, wasKrw: 59000, garment: "pants", palette: 2 },
  { id: "demo-04", title: "Lightweight Windbreaker", category: "outerwear", priceKrw: 58000, garment: "coat", palette: 3 },
  { id: "demo-05", title: "Linen Midi Dress", category: "dresses", priceKrw: 39000, garment: "dress", palette: 4 },
  { id: "demo-06", title: "Heavyweight Hoodie", category: "tops", priceKrw: 36000, garment: "hoodie", palette: 5 },
  { id: "demo-07", title: "Pleated Mini Skirt", category: "bottoms", priceKrw: 8900, garment: "skirt", palette: 6 },
  { id: "demo-08", title: "Crew Sweatshirt", category: "tops", priceKrw: 15900, garment: "tee", palette: 7 },
  { id: "demo-09", title: "Track Jogger", category: "sportswear", priceKrw: 22000, garment: "pants", palette: 0 },
  { id: "demo-10", title: "Basic Long Sleeve", category: "tops", priceKrw: 6900, garment: "tee", palette: 2 },
  { id: "demo-11", title: "Cable Cardigan", category: "knitwear", priceKrw: 48000, garment: "coat", palette: 1 },
  { id: "demo-12", title: "Cropped Jacket", category: "outerwear", priceKrw: 69000, garment: "coat", palette: 4 },
  { id: "demo-13", title: "Slip Satin Dress", category: "dresses", priceKrw: 29000, garment: "dress", palette: 3 },
  { id: "demo-14", title: "Tapered Chinos", category: "bottoms", priceKrw: 28000, garment: "pants", palette: 5 },
  { id: "demo-15", title: "Stripe Rugby Shirt", category: "tops", priceKrw: 12900, garment: "sport", palette: 6 },
  { id: "demo-16", title: "Zip Track Top", category: "sportswear", priceKrw: 18500, garment: "hoodie", palette: 7 },
  { id: "demo-17", title: "Mock-neck Rib Top", category: "knitwear", priceKrw: 9500, garment: "knit", palette: 0 },
  { id: "demo-18", title: "Utility Cargo Shorts", category: "bottoms", priceKrw: 17000, garment: "pants", palette: 1 },
  { id: "demo-19", title: "Wrap Midi Dress", category: "dresses", priceKrw: 44000, garment: "dress", palette: 2 },
  { id: "demo-20", title: "Padded Parka", category: "outerwear", priceKrw: 98000, garment: "coat", palette: 5 },
  { id: "demo-21", title: "Graphic Print Tee", category: "tops", priceKrw: 4900, garment: "tee", palette: 3 },
  { id: "demo-22", title: "Running Shorts", category: "sportswear", priceKrw: 7900, garment: "pants", palette: 4 },
  { id: "demo-23", title: "Mesh Training Tank", category: "sportswear", priceKrw: 8500, garment: "sport", palette: 0 },
  { id: "demo-24", title: "Oxford Button-down", category: "tops", priceKrw: 33000, garment: "tee", palette: 6 },
];

const PALETTES: readonly (readonly [string, string])[] = [
  ["#7C5CFF", "#19D3C5"],
  ["#FF7A59", "#FFB547"],
  ["#FF4FA3", "#7C5CFF"],
  ["#19D3C5", "#123E73"],
  ["#3DDC97", "#0FB5AE"],
  ["#FFB547", "#FF6B8B"],
  ["#251A63", "#7C5CFF"],
  ["#FF6B8B", "#1B1446"],
];

const COLOR_NAMES = ["Ink", "Lavender", "Sand", "Teal", "Coral", "Mist", "Plum", "Saffron"] as const;
const BRANDS = ["Northfield", "Haru Atelier", "Mono Seoul", "Coast & Co", "Lumen Knit", "Kiln Studio"] as const;
const FIT: Record<Garment, Fit> = { tee: "regular", hoodie: "relaxed", pants: "regular", skirt: "slim", dress: "slim", coat: "oversized", knit: "regular", sport: "regular" };
const SIZES = ["S", "M", "L", "XL"] as const;

const SHAPES: Record<Garment, string> = {
  tee: "M120 92 L168 62 Q200 84 232 62 L280 92 L338 152 L300 198 L274 176 L274 446 L126 446 L126 176 L100 198 L62 152 Z",
  sport: "M120 92 L168 62 Q200 84 232 62 L280 92 L338 152 L300 198 L274 176 L274 446 L126 446 L126 176 L100 198 L62 152 Z",
  knit: "M120 92 L168 62 Q200 84 232 62 L280 92 L338 152 L300 198 L274 176 L274 446 L126 446 L126 176 L100 198 L62 152 Z",
  hoodie: "M120 92 L150 70 Q200 40 250 70 L280 92 L338 152 L300 198 L274 176 L274 446 L126 446 L126 176 L100 198 L62 152 Z",
  pants: "M128 70 L272 70 L296 458 L214 458 L200 214 L186 458 L104 458 Z",
  skirt: "M140 80 L260 80 L306 440 L94 440 Z",
  dress: "M162 58 L238 58 L252 118 L314 462 L86 462 L148 118 Z",
  coat: "M120 62 L280 62 L330 186 L314 474 L208 474 L200 230 L192 474 L86 474 L70 186 Z",
};

const STRIPED: ReadonlySet<Garment> = new Set<Garment>(["knit", "sport"]);

const stripeLines = (): string =>
  Array.from({ length: 14 }, (_, i) => `<line x1="0" x2="400" y1="${i * 40 + 20}" y2="${i * 40 + 20}"/>`).join("");

/** Original vector art: gradient backdrop, garment silhouette, floor shadow. Returned as a data URI. */
export function garmentArt(garment: Garment, palette: readonly [string, string]): string {
  const [from, to] = palette;
  const path = SHAPES[garment];
  const stripes = STRIPED.has(garment)
    ? `<g clip-path="url(#c)" stroke="${from}" stroke-opacity=".35" stroke-width="10">${stripeLines()}</g>`
    : "";
  const svg =
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 500">` +
    `<defs>` +
    `<linearGradient id="b" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${from}"/><stop offset="1" stop-color="${to}"/></linearGradient>` +
    `<linearGradient id="g" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff" stop-opacity=".96"/><stop offset="1" stop-color="#fff" stop-opacity=".72"/></linearGradient>` +
    `<clipPath id="c"><path d="${path}"/></clipPath>` +
    `</defs>` +
    `<rect width="400" height="500" fill="url(#b)"/>` +
    `<circle cx="318" cy="96" r="150" fill="#fff" opacity=".16"/>` +
    `<ellipse cx="200" cy="466" rx="150" ry="14" fill="#000" opacity=".22"/>` +
    `<path d="${path}" fill="url(#g)" stroke="#fff" stroke-opacity=".5" stroke-width="2"/>` +
    stripes +
    `</svg>`;
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`;
}

const SIZE_CHART: readonly SizeRow[] = [
  { size: "S", chestCm: 96, waistCm: 74, lengthCm: 66 },
  { size: "M", chestCm: 100, waistCm: 78, lengthCm: 68 },
  { size: "L", chestCm: 104, waistCm: 82, lengthCm: 70 },
  { size: "XL", chestCm: 108, waistCm: 86, lengthCm: 72 },
];

const SELLER = {
  name: "KOVIL Demo Studio",
  representative: "Demo representative",
  mailOrderNo: "DEMO-0000",
  businessNo: "000-00-00000",
  contact: "demo@example.test",
};

// exactOptionalPropertyTypes: optional price keys are omitted, never set to undefined.
const withWas = (wasKrw: number | undefined): { compareAtKrw?: number } => (wasKrw === undefined ? {} : { compareAtKrw: wasKrw });

function toProduct(seed: Seed, index: number): Product {
  const palette = PALETTES[seed.palette % PALETTES.length] ?? (["#7C5CFF", "#19D3C5"] as const);
  const color = COLOR_NAMES[seed.palette % COLOR_NAMES.length] ?? "Ink";
  return {
    id: seed.id,
    title: seed.title,
    brand: BRANDS[index % BRANDS.length] ?? "KOVIL",
    category: seed.category,
    priceKrw: seed.priceKrw,
    ...withWas(seed.wasKrw),
    fit: FIT[seed.garment],
    originCountry: "KR",
    images: [garmentArt(seed.garment, palette)],
    // shortcut: stock is derived from the seed index so demo pages show both in-stock and sold-out sizes
    variants: SIZES.map((size, i) => ({ id: `${seed.id}-${size}`, size, color, stock: (index * 3 + i) % 5 })),
    sizeChart: [...SIZE_CHART],
    seller: { ...SELLER },
  };
}

const PRODUCTS: readonly Product[] = SEEDS.map(toProduct);

const toSummary = (p: Product): ProductSummary => ({
  id: p.id,
  title: p.title,
  brand: p.brand,
  priceKrw: p.priceKrw,
  ...withWas(p.compareAtKrw),
  thumbnailUrl: p.images[0] ?? "",
});

export const demoProducts = (): ProductSummary[] => PRODUCTS.map(toSummary);

export const demoProduct = (id: string): Product | null => PRODUCTS.find((p) => p.id === id) ?? null;

/** `clothing` is the whole catalogue; any other slug filters by category. */
export const demoCategoryProducts = (slug: string): ProductSummary[] =>
  PRODUCTS.filter((p) => slug === "clothing" || p.category === slug).map(toSummary);
