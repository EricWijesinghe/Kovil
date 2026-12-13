/**
 * App-config client for GET /v1/public/app-config. Every app reads it at startup: the last good
 * copy comes from storage at once, the network refresh follows (ETag), and any field that is
 * missing, malformed or unsafe falls back to the bundled default. Dependency-free so web, console
 * and React Native share it. A null logo URL means "show the locked bundled logo".
 */

export interface AppConfig {
  readonly version: number;
  readonly appName: string;
  readonly logo: { readonly url: string | null; readonly custom: boolean };
  readonly colors: { readonly primary: string | null; readonly action: string | null };
  readonly social: Readonly<Record<string, string>>;
  readonly stores: { readonly ios: string | null; readonly android: string | null };
  readonly support: {
    readonly email: string | null;
    readonly phone: string | null;
    readonly hours: string | null;
    readonly kakaoUrl: string | null;
  };
  readonly legal: {
    readonly termsUrl: string | null;
    readonly privacyUrl: string | null;
    readonly sellerTermsUrl: string | null;
    readonly companyName: string | null;
    readonly ceoName: string | null;
    readonly businessRegNo: string | null;
    readonly mailOrderNo: string | null;
    readonly address: string | null;
  };
  readonly features: Readonly<Record<string, boolean>>;
  readonly turnstileSiteKey: string | null;
  readonly versions: {
    readonly min: Readonly<Record<string, string | null>>;
    readonly latest: Readonly<Record<string, string | null>>;
    readonly forceUpdateMode: string | null;
  };
}

export const DEFAULT_APP_NAME = "KOVIL";

/** Bundled defaults: what every app shows before (or without) a server copy. */
export const DEFAULT_APP_CONFIG: AppConfig = {
  version: 0,
  appName: DEFAULT_APP_NAME,
  logo: { url: null, custom: false },
  colors: { primary: null, action: null },
  social: {},
  stores: { ios: null, android: null },
  support: { email: null, phone: null, hours: null, kakaoUrl: null },
  legal: {
    termsUrl: null,
    privacyUrl: null,
    sellerTermsUrl: null,
    companyName: null,
    ceoName: null,
    businessRegNo: null,
    mailOrderNo: null,
    address: null,
  },
  features: {},
  turnstileSiteKey: null,
  versions: { min: {}, latest: {}, forceUpdateMode: null },
};

export const APP_CONFIG_PATH = "/v1/public/app-config";
const MAX_TEXT = 300;
const HEX = /^#[0-9A-Fa-f]{6}$/;
const SOCIAL_KEYS = ["instagram", "youtube", "tiktok", "x", "facebook", "kakao_channel", "blog"] as const;

type Raw = Record<string, unknown>;
const obj = (v: unknown): Raw => (typeof v === "object" && v !== null && !Array.isArray(v) ? (v as Raw) : {});
const text = (v: unknown): string | null =>
  typeof v === "string" && v.trim() !== "" && v.length <= MAX_TEXT ? v.trim() : null;

/** https only, parsed by URL: blocks javascript:, data: and http: values from reaching a link. */
export const safeUrl = (v: unknown): string | null => {
  const s = text(v);
  if (!s) return null;
  try {
    const url = new URL(s);
    return url.protocol === "https:" && url.username === "" && url.password === "" ? url.toString() : null;
  } catch {
    return null;
  }
};

const hex = (v: unknown): string | null => {
  const s = text(v);
  return s && HEX.test(s) ? s : null;
};

const textMap = (v: unknown): Record<string, string | null> => {
  const out: Record<string, string | null> = {};
  for (const [k, val] of Object.entries(obj(v))) out[k] = text(val);
  return out;
};

/** Defensive parse: never throws, every bad field becomes its default. */
export function parseAppConfig(raw: unknown): AppConfig {
  const r = obj(raw);
  const logo = obj(r.logo);
  const logoUrl = safeUrl(logo.url);
  const colors = obj(r.colors);
  const stores = obj(r.stores);
  const support = obj(r.support);
  const legal = obj(r.legal);
  const versions = obj(r.versions);
  const social: Record<string, string> = {};
  const rawSocial = obj(r.social);
  for (const key of SOCIAL_KEYS) {
    const url = safeUrl(rawSocial[key]);
    if (url) social[key] = url;
  }
  const features: Record<string, boolean> = {};
  for (const [k, v] of Object.entries(obj(r.features))) if (typeof v === "boolean") features[k] = v;
  return {
    version: typeof r.version === "number" && Number.isFinite(r.version) ? r.version : 0,
    appName: text(r.appName) ?? DEFAULT_APP_NAME,
    logo: { url: logoUrl, custom: logoUrl !== null && logo.custom === true },
    colors: { primary: hex(colors.primary), action: hex(colors.action) },
    social,
    stores: { ios: safeUrl(stores.ios), android: safeUrl(stores.android) },
    support: {
      email: text(support.email),
      phone: text(support.phone),
      hours: text(support.hours),
      kakaoUrl: safeUrl(support.kakaoUrl),
    },
    legal: {
      termsUrl: safeUrl(legal.termsUrl),
      privacyUrl: safeUrl(legal.privacyUrl),
      sellerTermsUrl: safeUrl(legal.sellerTermsUrl),
      companyName: text(legal.companyName),
      ceoName: text(legal.ceoName),
      businessRegNo: text(legal.businessRegNo),
      mailOrderNo: text(legal.mailOrderNo),
      address: text(legal.address),
    },
    features,
    turnstileSiteKey: text(r.turnstileSiteKey),
    versions: { min: textMap(versions.min), latest: textMap(versions.latest), forceUpdateMode: text(versions.forceUpdateMode) },
  };
}

/** A client feature is on only when the server says exactly true. */
export const isFeatureOn = (config: AppConfig, key: string): boolean => config.features[key] === true;

/** Sync or async key-value storage: localStorage on web, AsyncStorage on React Native. */
export interface KeyValueStore {
  getItem(key: string): string | null | Promise<string | null>;
  setItem(key: string, value: string): void | Promise<void>;
}

export interface AppConfigClientOptions {
  readonly baseUrl: string;
  readonly fetch?: typeof fetch;
  readonly storage?: KeyValueStore | null;
  readonly storageKey?: string;
  readonly timeoutMs?: number;
}

export interface AppConfigClient {
  getSnapshot(): AppConfig;
  subscribe(listener: () => void): () => void;
  /** Stored copy first (if any), then the network. Resolves with the newest config; never rejects. */
  load(): Promise<AppConfig>;
}

interface Stored {
  readonly etag: string | null;
  readonly body: unknown;
}

export const DEFAULT_TIMEOUT_MS = 4000;
export const DEFAULT_STORAGE_KEY = "kovil.appConfig.v1";
const HTTP_OK = 200;
const HTTP_NOT_MODIFIED = 304;

export function createAppConfigClient(options: AppConfigClientOptions): AppConfigClient {
  const doFetch = options.fetch ?? globalThis.fetch.bind(globalThis);
  const storage = options.storage ?? null;
  const storageKey = options.storageKey ?? DEFAULT_STORAGE_KEY;
  const timeoutMs = options.timeoutMs ?? DEFAULT_TIMEOUT_MS;
  const url = options.baseUrl.replace(/\/+$/, "") + APP_CONFIG_PATH;
  let snapshot: AppConfig = DEFAULT_APP_CONFIG;
  let etag: string | null = null;
  const listeners = new Set<() => void>();

  const publish = (next: AppConfig): void => {
    snapshot = next;
    for (const l of listeners) l();
  };

  const readStored = async (): Promise<Stored | null> => {
    if (!storage) return null;
    try {
      const raw = await storage.getItem(storageKey);
      if (!raw) return null;
      const parsed = obj(JSON.parse(raw));
      return { etag: typeof parsed.etag === "string" ? parsed.etag : null, body: parsed.body };
    } catch {
      return null;
    }
  };

  const writeStored = async (value: Stored): Promise<void> => {
    if (!storage) return;
    try {
      await storage.setItem(storageKey, JSON.stringify(value));
    } catch {
      // Storage full or unavailable: the in-memory copy still serves this session.
    }
  };

  const fetchFresh = async (): Promise<void> => {
    const controller = typeof AbortController === "function" ? new AbortController() : null;
    const timer = controller ? setTimeout(() => controller.abort(), timeoutMs) : null;
    try {
      const res = await doFetch(url, {
        headers: etag ? { Accept: "application/json", "If-None-Match": etag } : { Accept: "application/json" },
        ...(controller ? { signal: controller.signal } : {}),
      });
      if (res.status === HTTP_NOT_MODIFIED) return;
      if (res.status !== HTTP_OK) return;
      const body: unknown = await res.json();
      etag = res.headers.get("ETag");
      publish(parseAppConfig(body));
      await writeStored({ etag, body });
    } catch {
      // Offline, timeout or bad JSON: keep the stored copy or the bundled defaults.
    } finally {
      if (timer) clearTimeout(timer);
    }
  };

  return {
    getSnapshot: () => snapshot,
    subscribe(listener) {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },
    async load() {
      const stored = await readStored();
      if (stored) {
        etag = stored.etag;
        publish(parseAppConfig(stored.body));
      }
      await fetchFresh();
      return snapshot;
    },
  };
}
