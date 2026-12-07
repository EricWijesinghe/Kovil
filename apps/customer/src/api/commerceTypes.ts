// Mirrors packages/api/openapi.yaml v0.3.0 (P3 commerce). Money is integer KRW (ADR-004).
export type OrderStatus = "CREATED" | "PAID" | "PARTIAL" | "CANCELLED" | "FAILED";
export type SellerOrderStatus = "PENDING" | "PAID" | "PREPARING" | "SHIPPED" | "DELIVERED" | "CONFIRMED" | "RETURNED" | "SETTLED" | "CANCELLED";

export interface CartItem {
  skuId: string;
  productId: string;
  productTitle: string;
  size: string;
  color: string;
  qty: number;
  unitPriceKrw: number;
  lineTotalKrw: number;
  available: boolean;
  availableStock: number;
}

export interface CartSeller {
  sellerId: string;
  identity: { name: string; representative: string; mailOrderNo: string; businessNo: string; contact: string; address: string };
  subtotalKrw: number;
  items: CartItem[];
}

export interface Cart {
  sellers: CartSeller[];
  itemCount: number;
  totalKrw: number;
  currency: "KRW";
}

export interface TossClientParams {
  clientKey: string;
  orderId: string;
  amount: number;
  orderName: string;
  successUrl: string;
  failUrl: string;
  customerKey: string;
}

export interface CheckoutOrder {
  orderId: string;
  status: "CREATED";
  amountKrw: number;
  orderName: string;
  expiresAt: string;
  toss: TossClientParams;
}

export interface OrderSummary {
  id: string;
  orderNo: string;
  status: OrderStatus;
  totalKrw: number;
  createdAt: string;
}

export interface OrderItem {
  id: string;
  skuId: string;
  productId: string;
  productTitle: string;
  size: string;
  color: string;
  qty: number;
  unitPriceKrw: number;
  lineTotalKrw: number;
}

export interface Shipment {
  carrierCode: string;
  trackingNo: string;
  shippedAt: string;
}

export interface SellerOrder {
  id: string;
  status: SellerOrderStatus;
  subtotalKrw: number;
  items: OrderItem[];
  shipment: Shipment | null;
}

export interface Order extends OrderSummary {
  itemsKrw: number;
  discountKrw: number;
  shippingKrw: number;
  paidAt?: string | null;
  sellers: Array<{ sellerId: string; status: SellerOrderStatus; items: OrderItem[]; shipment: Shipment | null }>;
}

export interface VirtualAccountInfo {
  bankCode: string;
  accountNumber: string;
  dueAt: string;
}

/** WAITING_FOR_DEPOSIT carries the issued account; paymentId and approvedAt are null until the deposit clears. */
export interface PaymentConfirmResult {
  orderId: string;
  status: "PAID" | "WAITING_FOR_DEPOSIT";
  paymentId: string | null;
  amountKrw: number;
  method: "CARD" | "EASY_PAY" | "VBANK";
  approvedAt: string | null;
  virtualAccount: VirtualAccountInfo | null;
}

export interface NotifyChannels {
  push?: boolean;
  sms?: boolean;
  email?: boolean;
}

export interface NotificationPreferences {
  serviceChannels: NotifyChannels;
  marketingChannels: NotifyChannels;
  marketingConsented: boolean;
  quietHours: { start: string; end: string; appliesTo: "MARKETING" };
}

export interface Consent {
  kind: "TERMS" | "PRIVACY" | "MARKETING";
  version: string;
  grantedAt: string;
  withdrawnAt?: string | null;
}

export interface CursorPage<T> {
  items: T[];
  nextCursor: string | null;
}
