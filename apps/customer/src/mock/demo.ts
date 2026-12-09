import type { Address } from "../api/address";
import type { Order, OrderItem, OrderStatus, OrderSummary, SellerOrderStatus } from "../api/commerceTypes";
import type { Session } from "../api/types";
import { cartTotal, lineKey, type CartLine } from "../cart/math";
import { MOCK_PRODUCTS } from "./catalog";

// Demo fixtures for EXPO_PUBLIC_DEMO=1 (local and CI visual QA only; api/config.ts fails closed otherwise).
// Everything here is fabricated: no real people, orders, or addresses.

export const DEMO_SESSION: Session = {
  accessToken: "demo-token",
  refreshToken: "demo-refresh",
  me: { id: "u-demo", name: "Min-ji", locale: "ko", roles: ["CUSTOMER", "SELLER"] },
};

const product = (id: string) => {
  const p = MOCK_PRODUCTS.find((x) => x.id === id);
  if (!p) throw new Error(`demo product missing: ${id}`);
  return p;
};

/** Cart line for a size of a product, in the first colour that has stock in that size. */
function line(productId: string, size: string, qty: number): CartLine {
  const p = product(productId);
  const v = p.variants.find((x) => x.size === size);
  if (!v) throw new Error(`demo variant missing: ${productId} ${size}`);
  return {
    key: lineKey(p.id, v.id),
    productId: p.id,
    variantId: v.id,
    title: p.title,
    variantLabel: `${v.size} / ${v.color}`,
    unitKrw: p.priceKrw,
    qty,
    stock: v.stock,
  };
}

export function demoCartLines(): CartLine[] {
  return [line("p-linen-shirt", "M", 1), line("p-knit-cardigan", "L", 1), line("p-wide-pants", "M", 2)];
}

const ADDRESS: Address = {
  id: "a-demo",
  recipient: "Min-ji Kim",
  phone: "010-0000-0000",
  countryCode: "KR",
  postalCode: "06236",
  roadAddressKo: "서울특별시 강남구 테헤란로 000",
  roadAddressEn: "000 Teheran-ro, Gangnam-gu, Seoul",
  detail: "00층",
  isDefault: true,
};

function item(id: string, productId: string, size: string, color: string, qty: number): OrderItem {
  const unitPriceKrw = product(productId).priceKrw;
  return {
    id: `${id}-i`,
    skuId: `${productId}-${size}`,
    productId,
    productTitle: product(productId).title,
    size,
    color,
    qty,
    unitPriceKrw,
    lineTotalKrw: unitPriceKrw * qty,
  };
}

interface DemoOrder {
  id: string;
  status: OrderStatus;
  sellerStatus: SellerOrderStatus;
  createdAt: string;
  items: OrderItem[];
  shipped: boolean;
}

// Wishlist fixtures: one on sale (compare-at above price), one sold out (greyed), one plain.
const DEMO_LIKES = ["p-linen-shirt", "p-zip-hoodie", "p-wool-coat"].map((id, i) => {
  const p = product(id);
  const onSale = i === 0;
  return {
    productId: p.id,
    title: p.title,
    priceKrw: p.priceKrw,
    status: "LIVE",
    likeCount: 12,
    likedAt: "2026-12-01T00:00:00Z",
    compareAtKrw: onSale ? Math.round(p.priceKrw * 1.25) : null,
    thumbnailUrl: p.images[0] ?? null,
    soldOut: i === 2,
  };
});

// Category tree for the Category tab and category lists (demo only).
const DEMO_CATEGORIES = [
  { id: "c-women", slug: "women", name: "Women", icon: null, coverImageUrl: null, children: [] },
  {
    id: "c-outer",
    slug: "outer",
    name: "Outer",
    icon: null,
    coverImageUrl: null,
    children: [
      { id: "c-coats", slug: "coats", name: "Coats", icon: null, coverImageUrl: null, children: [] },
      { id: "c-jackets", slug: "jackets", name: "Jackets", icon: null, coverImageUrl: null, children: [] },
    ],
  },
];

const dealItem = (id: string, remaining: number) => {
  const p = product(id);
  return {
    skuPublicId: `sku-${p.id}`,
    productTitle: p.title,
    regularPriceKrw: p.compareAtKrw ?? p.priceKrw,
    dealPriceKrw: p.priceKrw,
    stockCap: 50,
    remaining,
    perUserLimit: 2,
  };
};

// Relative to load time so the countdown reads as a live 2-hour flash deal, never a multi-year timer.
const HOUR_MS = 3_600_000;
const DEMO_NOW = Date.now();
const DEMO_DEALS = [
  {
    id: "d-flash",
    title: "Flash deal",
    status: "LIVE",
    startsAt: new Date(DEMO_NOW - HOUR_MS).toISOString(),
    endsAt: new Date(DEMO_NOW + 2 * HOUR_MS).toISOString(),
    serverTime: new Date(DEMO_NOW).toISOString(),
    items: [dealItem("p-linen-shirt", 12), dealItem("p-zip-hoodie", 30), dealItem("p-knit-cardigan", 4)],
  },
];

const DEMO_ORDERS: readonly DemoOrder[] = [
  {
    id: "o-2612001",
    status: "PAID",
    sellerStatus: "SHIPPED",
    createdAt: "2026-12-02T10:14:00+09:00",
    shipped: true,
    items: [
      item("o-2612001", "p-zip-hoodie", "M", "Navy", 1),
      item("o-2612001", "p-garment-tee", "M", "Rose", 1),
    ],
  },
  {
    id: "o-2612002",
    status: "PAID",
    sellerStatus: "PREPARING",
    createdAt: "2026-12-06T19:40:00+09:00",
    shipped: false,
    items: [item("o-2612002", "p-wool-coat", "M", "Black", 1)],
  },
  {
    id: "o-2611003",
    status: "PAID",
    sellerStatus: "DELIVERED",
    createdAt: "2026-11-21T13:05:00+09:00",
    shipped: true,
    items: [item("o-2611003", "p-cable-sweater", "S", "Clay", 1)],
  },
];

function toOrder(o: DemoOrder): Order {
  const total = o.items.reduce((sum, i) => sum + i.lineTotalKrw, 0);
  const sellerId = product(o.items[0]?.productId ?? "p-linen-shirt").seller.name;
  const shipment = o.shipped
    ? { carrierCode: "CJ", trackingNo: "6100-0000-0000", shippedAt: "2026-12-04T09:00:00+09:00" }
    : null;
  return {
    id: o.id,
    orderNo: o.id.toUpperCase(),
    status: o.status,
    totalKrw: total,
    createdAt: o.createdAt,
    itemsKrw: total,
    discountKrw: 0,
    shippingKrw: total >= 50_000 ? 0 : 3_000,
    paidAt: o.createdAt,
    sellers: [{ sellerId, status: o.sellerStatus, items: o.items, shipment }],
  };
}

export function demoOrderSummaries(): OrderSummary[] {
  return DEMO_ORDERS.map(({ id, status, createdAt, items }) => ({
    id,
    orderNo: id.toUpperCase(),
    status,
    totalKrw: items.reduce((s, i) => s + i.lineTotalKrw, 0),
    createdAt,
  }));
}

export function demoOrder(id: string): Order {
  const o = DEMO_ORDERS.find((x) => x.id === id);
  if (!o) throw new Error(`demo order missing: ${id}`);
  return toOrder(o);
}

/**
 * Response for a demo API call. Only the paths the customer screens reach in demo mode are mapped;
 * anything else throws so a missing fixture shows up as an error state, not as fake data.
 */
// Demo claim for the seller claim review flow (S-27/S-28): approve or reject flips the shared status.
let demoClaimStatus: "REQUESTED" | "APPROVED" | "REJECTED" = "REQUESTED";
const demoClaim = () => ({
  id: "r-demo-claim-1",
  orderId: "o-2612002",
  sellerOrderId: "so-2612002",
  orderLineId: "ol-2612002-1",
  kind: "RETURN",
  reasonCode: "SIZE_MISMATCH",
  qty: 1,
  status: demoClaimStatus,
  refundAmountKrw: null,
  replacementLineId: null,
  pickupCarrier: null,
  pickupTrackingNo: null,
  requestedAt: "2026-12-07T09:30:00+09:00",
});

export function demoResponse(path: string, method: string): unknown {
  const pathname = path.split("?")[0] ?? path;
  if (method === "GET" && pathname === "/v1/me/addresses") return [ADDRESS];
  if (method === "GET" && pathname === "/v1/seller/returns") return [demoClaim()];
  const decision = /^\/v1\/seller\/returns\/[^/]+\/(approve|reject)$/.exec(pathname);
  if (method === "POST" && decision?.[1]) {
    demoClaimStatus = decision[1] === "approve" ? "APPROVED" : "REJECTED";
    return demoClaim();
  }
  if (method === "GET" && pathname === "/v1/deals") return DEMO_DEALS;
  if (method === "GET" && pathname === "/v1/me/likes") return { items: DEMO_LIKES, nextCursor: null };
  if (method === "GET" && pathname === "/v1/me/coupons") return [];
  if (method === "GET" && pathname === "/v1/me/likes/count") return { count: DEMO_LIKES.length };
  if (method === "GET" && pathname === "/v1/points/balance")
    return { balance: 2400, tier: "BRONZE", earnRateBp: 100, maxSpendBp: 5000 };
  if (method === "GET" && pathname === "/v1/categories") return { items: DEMO_CATEGORIES };
  if (method === "GET" && pathname === "/v1/orders") return { items: demoOrderSummaries(), nextCursor: null };
  if (method === "POST" && pathname === "/v1/orders/preview") {
    const total = cartTotal(demoCartLines());
    return { itemsKrw: total, discountKrw: 0, totalKrw: total };
  }
  const order = /^\/v1\/orders\/([^/]+)$/.exec(pathname);
  if (method === "GET" && order?.[1]) return demoOrder(decodeURIComponent(order[1]));
  throw new Error(`demo: no fixture for ${method} ${pathname}`);
}
