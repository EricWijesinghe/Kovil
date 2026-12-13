import { createAppConfigClient } from "@kovil/config/app-config-client";
import type { AppConfig, AppConfigClient, KeyValueStore } from "@kovil/config/app-config-client";
import { API_BASE_URL } from "../api/config";
import { customerCenterContact } from "../support/customerCenter";
import type { CustomerCenterContact } from "../support/customerCenter";

export type LegalKind = "terms" | "privacy" | "refund" | "youth" | "business";

/** localStorage on the web; native has no localStorage, so the client keeps its copy in memory only. */
export const webStorage = (): KeyValueStore | null =>
  typeof localStorage === "undefined"
    ? null
    : { getItem: (key) => localStorage.getItem(key), setItem: (key, value) => localStorage.setItem(key, value) };

/** One app-config client per base URL. Callers mount it once through AppConfigProvider. */
export function createAppConfig(baseUrl: string, storage: KeyValueStore | null = webStorage()): AppConfigClient {
  return createAppConfigClient({ baseUrl, storage });
}

/** Shared app instance: same base URL resolution as src/config/live.ts. */
export const appConfig: AppConfigClient = createAppConfig(API_BASE_URL);

/** Remote logo only when the developer marked it custom; null keeps the bundled KovilLogo. */
export const customLogoUrl = (config: AppConfig): string | null =>
  config.logo.custom && config.logo.url !== null ? config.logo.url : null;

/** Terms and privacy use the remote URL when set; every other document uses the web legal page. */
export function legalDocUrl(kind: LegalKind, config: AppConfig, webOrigin: string): string | null {
  if (kind === "terms" && config.legal.termsUrl) return config.legal.termsUrl;
  if (kind === "privacy" && config.legal.privacyUrl) return config.legal.privacyUrl;
  return webOrigin ? `${webOrigin}/legal/${kind}` : null;
}

/** Business and contact lines for the legal footer; unset values are dropped. */
export function businessLines(config: AppConfig): string[] {
  const { legal, support } = config;
  return [
    legal.companyName,
    legal.ceoName,
    legal.businessRegNo,
    legal.mailOrderNo,
    legal.address,
    support.email,
    support.phone,
    support.hours,
  ].filter((line): line is string => line !== null);
}

/** Remote support contact wins; the build-time env value is the fallback. */
export function supportContactFor(
  config: AppConfig,
  env: { readonly email?: string | undefined; readonly phone?: string | undefined },
): CustomerCenterContact {
  return customerCenterContact({
    email: config.support.email ?? env.email,
    phone: config.support.phone ?? env.phone,
  });
}
