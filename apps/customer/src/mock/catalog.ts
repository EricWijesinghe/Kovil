import type { Product } from "../api/types";

const seller = {
  name: "Hanok Thread",
  representative: "Kim Seo-yeon",
  mailOrderNo: "2026-서울강남-0000",
  businessNo: "000-00-00000",
  contact: "help@example.invalid",
};

const chart = [
  { size: "S", chestCm: 96, lengthCm: 68 },
  { size: "M", chestCm: 100, lengthCm: 70 },
  { size: "L", chestCm: 104, lengthCm: 72 },
];

/** Mock catalog for screens until the products API ships. Prices are integer KRW. */
export const MOCK_PRODUCTS: Product[] = [
  {
    id: "p-linen-shirt", title: "Washed Linen Shirt", brand: "Hanok Thread", category: "tops",
    priceKrw: 39900, compareAtKrw: 52000, fit: "regular", originCountry: "KR", images: [], seller,
    variants: [
      { id: "S-black", size: "S", color: "Black", stock: 4 },
      { id: "M-black", size: "M", color: "Black", stock: 0 },
      { id: "L-black", size: "L", color: "Black", stock: 2 },
      { id: "M-oat", size: "M", color: "Oat", stock: 6 },
    ],
    sizeChart: chart,
  },
  {
    id: "p-wide-pants", title: "Wide Cotton Trousers", brand: "Seoul Stitch", category: "bottoms",
    priceKrw: 34500, fit: "relaxed", images: [], seller,
    variants: [
      { id: "M-navy", size: "M", color: "Navy", stock: 8 },
      { id: "L-navy", size: "L", color: "Navy", stock: 3 },
    ],
    sizeChart: chart,
  },
  {
    id: "p-knit-cardigan", title: "Chunky Knit Cardigan", brand: "Hanok Thread", category: "tops",
    priceKrw: 58000, compareAtKrw: 72000, fit: "oversized", images: [], seller,
    variants: [{ id: "L-cream", size: "L", color: "Cream", stock: 5 }],
    sizeChart: chart,
  },
];
