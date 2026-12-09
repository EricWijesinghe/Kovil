import { getMyAccount, listMyConsents } from "../api/commerce";
import type { Consent } from "../api/commerceTypes";
import { latestMarketingConsent } from "../notifications/prefs";

export type SignUpMethod = "KAKAO" | "EMAIL" | "PHONE";

export interface AccountDetails {
  signUpMethod: SignUpMethod;
  maskedPhone: string | null;
  consents: Consent[];
}

/** Account screen data: the sign-up method and masked phone, plus consent records for the marketing card. */
export async function loadAccountDetails(token: string): Promise<AccountDetails> {
  const [profile, consents] = await Promise.all([getMyAccount(token), listMyConsents(token)]);
  return { signUpMethod: profile.signUpMethod, maskedPhone: profile.maskedPhone, consents: consents.items };
}

/** Marketing is on when the latest MARKETING record is a grant that has not been withdrawn. */
export function marketingGranted(consents: readonly Consent[]): boolean {
  const latest = latestMarketingConsent(consents);
  return !!latest && !latest.withdrawnAt;
}

/** i18n key for the sign-up method label (mypage.account.signUp.<method>). */
export const signUpLabelKey = (method: SignUpMethod) => `mypage.account.signUp.${method}` as const;
