import type { WalletCoupon } from "../api/coupons";

/** Mirrors PromoApi.STYLE_SURVEY_COUPON_ID: the welcome (first-purchase) coupon the style survey issues (C-13, 관-01). */
export const WELCOME_COUPON_ID = "0196f000-0000-7000-8000-00000000c013";

export interface WelcomeCard { percent: number; capKrw: number | null; minSpendKrw: number; endsAt: string }

/** The welcome coupon card from the wallet, with the terms the benefits policy applies. Undefined when not in the wallet. */
export function welcomeCard(wallet: WalletCoupon[]): WelcomeCard | undefined {
  const c = wallet.find((w) => w.id === WELCOME_COUPON_ID);
  if (!c || c.percent === null) return undefined;
  return { percent: c.percent, capKrw: c.capKrw, minSpendKrw: c.minSpendKrw, endsAt: c.endsAt };
}
