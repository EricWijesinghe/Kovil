import { createApiClient } from "./api/client";
import { createContentApi } from "./api/content";
import { createCsApi } from "./api/cs";
import { createOpsApi } from "./api/ops";
import { createStaffApi } from "./api/staff";
import { createTrustApi } from "./api/trust";
import { withStepUp } from "./auth/stepUp";
import { stepUpPrompts } from "./auth/stepUpPrompt";
import { secureVault } from "./auth/secureVault";
import { createTokenStore } from "./auth/tokenStore";
import { API_BASE_URL } from "./config/env";
import { DEFAULT_LOCALE, type Locale } from "./i18n/translate";

let locale: Locale = DEFAULT_LOCALE;
export const setApiLocale = (next: Locale): void => {
  locale = next;
};
export const apiLocale = (): Locale => locale;

const signedOutListeners = new Set<() => void>();
export const onSignedOut = (listener: () => void): (() => void) => {
  signedOutListeners.add(listener);
  return () => {
    signedOutListeners.delete(listener);
  };
};

export const tokens = createTokenStore(API_BASE_URL, fetch, secureVault);
const client = createApiClient({
  apiBase: API_BASE_URL,
  tokens,
  lang: () => locale,
  onSignedOut: () => signedOutListeners.forEach((l) => l()),
});

export const staffApi = createStaffApi(client, tokens);
export const opsApi = createOpsApi(client);
export const csApi = createCsApi(client);
export const trustApi = createTrustApi(client);
export const contentApi = createContentApi(client);

/** Runs a call that may answer 412 STEP_UP_REQUIRED: prompts for TOTP (StepUpHost) and retries with the token. */
export const stepUp = <T>(attempt: (stepUpToken?: string) => Promise<T>): Promise<T> =>
  withStepUp(attempt, stepUpPrompts.prompt, staffApi.stepUp);
