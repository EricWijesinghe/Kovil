import { sellerRequest } from "../api";
import type { SellerSession } from "../session";

/** Mirrors seller/api/SellerStoreDtos.StoreSettingsDraft (PUT /v1/seller/store). */
export interface StoreSettingsDraft {
  readonly introKo: string;
  readonly shippingFeeKrw: number;
  readonly freeShippingMinKrw: number | null;
  readonly returnAddress: string;
  readonly returnFeeKrw: number;
  readonly alimtalkPhone: string;
  /** 결제완료 후 N영업일, 2 (default) to 7. Omitting it would reset the store to the default. */
  readonly dispatchDeadlineDays: number;
}

/** Mirrors StoreSettingsView. introEn is empty when translation is dormant; the UI then shows Korean. */
export interface StoreSettingsView extends StoreSettingsDraft {
  readonly introEn: string;
  readonly updatedAt: string | null;
}

export interface WithdrawalView {
  readonly status: "ACTIVE" | "REQUESTED";
  readonly requestedAt: string | null;
  readonly openOrders: number;
  readonly openClaims: number;
  readonly openSettlementHolds: number;
  readonly canRequest: boolean;
}

/** Mirrors SellerRbac StaffResponse. role is REPRESENTATIVE, PRODUCTS or ORDERS_CS. */
export interface StaffMember {
  readonly id: string;
  readonly role: StaffRole;
  readonly displayName: string;
  readonly phone: string;
}

export type StaffRole = "REPRESENTATIVE" | "PRODUCTS" | "ORDERS_CS";

export interface MyAccess {
  readonly role: StaffRole | "NONE";
  readonly permissions: readonly string[];
}

export const getStore = (session: SellerSession): Promise<StoreSettingsView> =>
  sellerRequest<StoreSettingsView>(session, "/v1/seller/store");

export const putStore = (session: SellerSession, draft: StoreSettingsDraft): Promise<StoreSettingsView> =>
  sellerRequest<StoreSettingsView>(session, "/v1/seller/store", { method: "PUT", body: draft });

/** Mirrors settlement SettlementDtos.AccountView. holdEndsAt: payouts wait until then (24 h after a change). */
export interface PayoutAccountView {
  readonly bankCode: string;
  readonly maskedAccount: string;
  readonly setAt: string;
  readonly holdEndsAt: string;
}

/** GET answers an empty body while no account is registered. Owner only (seller:payout-account:manage). */
export const getPayoutAccount = async (session: SellerSession): Promise<PayoutAccountView | null> =>
  (await sellerRequest<PayoutAccountView | undefined>(session, "/v1/seller/payout-account")) ?? null;

export const putPayoutAccount = (session: SellerSession, bankCode: string, accountNo: string): Promise<PayoutAccountView> =>
  sellerRequest<PayoutAccountView>(session, "/v1/seller/payout-account", { method: "PUT", body: { bankCode, accountNo } });

export const getWithdrawal = (session: SellerSession): Promise<WithdrawalView> =>
  sellerRequest<WithdrawalView>(session, "/v1/seller/withdrawal");

export const requestWithdrawal = (session: SellerSession): Promise<WithdrawalView> =>
  sellerRequest<WithdrawalView>(session, "/v1/seller/withdrawal", { method: "POST" });

export const listStaff = (session: SellerSession): Promise<readonly StaffMember[]> =>
  sellerRequest<readonly StaffMember[]>(session, "/v1/seller/staff");

export const getMyAccess = (session: SellerSession): Promise<MyAccess> =>
  sellerRequest<MyAccess>(session, "/v1/seller/staff/me");

export const inviteStaff = (session: SellerSession, phone: string, role: StaffRole): Promise<{ readonly id: string }> =>
  sellerRequest<{ readonly id: string }>(session, "/v1/seller/staff", { method: "POST", body: { phone, role } });

export const changeStaffRole = (session: SellerSession, id: string, role: StaffRole): Promise<void> =>
  sellerRequest<void>(session, `/v1/seller/staff/${encodeURIComponent(id)}`, { method: "PATCH", body: { role } });

export const removeStaff = (session: SellerSession, id: string): Promise<void> =>
  sellerRequest<void>(session, `/v1/seller/staff/${encodeURIComponent(id)}`, { method: "DELETE" });
