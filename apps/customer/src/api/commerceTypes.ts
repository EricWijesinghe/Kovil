import type { components } from "@kovil/api/schema";

// Cart, checkout, payment and seller-order shapes alias the generated contract (ADR-004); Money is integer KRW.
type Schemas = components["schemas"];

export type SellerOrderStatus = Schemas["SellerOrderStatus"];
export type CartItem = Schemas["CartItem"];
export type CartSeller = Schemas["CartSeller"];
export type Cart = Schemas["Cart"];
export type TossClientParams = Schemas["TossClientParams"];
export type CheckoutOrder = Schemas["CheckoutOrder"];
export type ResumableCheckout = Schemas["ResumableCheckout"];
export type VirtualAccountInfo = NonNullable<Schemas["PaymentConfirmResult"]["virtualAccount"]>;
export type PaymentConfirmResult = Schemas["PaymentConfirmResult"];
export type OrderItem = Schemas["OrderItem"];
export type Shipment = Schemas["Shipment"];
export type SellerOrder = Schemas["SellerOrder"];
export type SellerCancelRequest = Schemas["SellerCancelRequest"];

// shortcut: Order/OrderSummary status unions still hand-written (schema OrderStatus is PENDING_PAYMENT/PURCHASE_CONFIRMED/...; Order.sellers shape differs), migrate when orders UI is updated.
export type OrderStatus = "CREATED" | "PAID" | "PARTIAL" | "CANCELLED" | "FAILED" | "REFUNDED";

export interface OrderSummary {
  id: string;
  orderNo: string;
  status: OrderStatus;
  totalKrw: number;
  createdAt: string;
  /** List preview (c-orders); absent on the detail payload. */
  firstItemTitle?: string | null;
  thumbnailUrl?: string | null;
  itemCount?: number;
  preparing?: boolean;
}

export interface Order extends OrderSummary {
  itemsKrw: number;
  discountKrw: number;
  /** Points spent on this order (orders.points_krw). */
  pointsKrw: number;
  shippingKrw: number;
  paidAt?: string | null;
  /** Set once the order is cancelled; the refund notice shows the time and the card approval number. */
  cancelledAt?: string | null;
  refundApprovalNo?: string | null;
  cancelRequest?: { status: "PENDING" | "APPROVED" | "REJECTED"; requestedAt: string } | null;
  cancelReason?: string | null;
  sellers: Array<{
    sellerId: string;
    status: SellerOrderStatus;
    items: OrderItem[];
    shipment: Shipment | null;
  }>;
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
  chatEnabled: boolean;
  communityEnabled: boolean;
  quietHours: { start: string; end: string; appliesTo: "MARKETING" };
}

export interface NotificationPreferencesPatch {
  serviceChannels?: NotifyChannels;
  marketingChannels?: NotifyChannels;
  chatEnabled?: boolean;
  communityEnabled?: boolean;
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

/** Inbox kinds that a user can switch off. Mirrors notify InboxKind. */
export type InboxKind =
  | "ORDER" | "QNA_ANSWER" | "DEAL" | "FOLLOWED_SHOP"
  | "CHAT" | "COMMUNITY_COMMENT" | "POINTS_EARNED" | "POINTS_EXPIRING" | "REFUND";

export interface KindPreference {
  kind: InboxKind;
  enabled: boolean;
}
