import type { Product } from "../../api/types";

/** Test-only ProductDetail row; typed against the generated contract so a schema change breaks the build here. */
export const LINEN_SHIRT: Product = {
  id: "p-linen-shirt",
  title: "Washed Linen Shirt",
  brand: "Hanok Thread",
  category: "tops",
  priceKrw: 39900,
  compareAtKrw: 52000,
  shippingKrw: 3000,
  freeShippingMinKrw: 50000,
  fit: "regular",
  originCountry: "KR",
  images: ["https://cdn.test/p-linen-shirt.jpg"],
  variants: [
    { id: "s-oat", size: "S", color: "Oat", stock: 4 },
    { id: "m-oat", size: "M", color: "Oat", stock: 0 },
  ],
  sizeChart: [
    { size: "S", chestCm: 96, lengthCm: 68 },
    { size: "M", chestCm: 100, lengthCm: 70 },
  ],
  seller: {
    name: "Hanok Thread",
    representative: "Kim Seo-yeon",
    mailOrderNo: "2026-0001",
    businessNo: "000-00-00001",
    contact: "help@example.invalid",
  },
};
