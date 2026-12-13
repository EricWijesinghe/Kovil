// Pure model for the developer-console branding editor (GET /v1/public/app-config keys). No React.

export type BrandKind = "text" | "url" | "color" | "email" | "phone" | "bizno";

export interface BrandField {
  readonly key: string;
  readonly kind: BrandKind;
  readonly max: number;
}

export interface BrandSection {
  readonly id: "identity" | "social" | "stores" | "support" | "legal";
  readonly fields: readonly BrandField[];
}

const url = (key: string): BrandField => ({ key, kind: "url", max: 255 });
const text = (key: string, max: number): BrandField => ({ key, kind: "text", max });

/** Every branding key the editor writes; all live in the server's `store` settings group. */
export const BRAND_SECTIONS: readonly BrandSection[] = [
  {
    id: "identity",
    fields: [text("store.name", 60), { key: "brand.primary_color", kind: "color", max: 7 }, { key: "brand.action_color", kind: "color", max: 7 }],
  },
  {
    id: "social",
    fields: ["instagram", "youtube", "tiktok", "x", "facebook", "kakao_channel", "blog"].map((n) => url(`brand.social.${n}`)),
  },
  { id: "stores", fields: [url("app.store.ios_url"), url("app.store.android_url")] },
  {
    id: "support",
    fields: [
      { key: "store.support_email", kind: "email", max: 254 },
      { key: "store.support_phone", kind: "phone", max: 20 },
      text("store.support_hours", 80),
      url("store.support_kakao_url"),
    ],
  },
  {
    id: "legal",
    fields: [
      url("legal.terms_url"),
      url("legal.privacy_url"),
      url("legal.seller_terms_url"),
      text("legal.company_name", 80),
      text("legal.ceo_name", 40),
      { key: "legal.business_reg_no", kind: "bizno", max: 20 },
      text("legal.mail_order_no", 40),
      text("legal.address", 200),
    ],
  },
];

export const BRAND_GROUP = "store";
export const LOGO_KEY = "brand.logo_asset_id";
export const BRAND_KEYS: readonly string[] = [...BRAND_SECTIONS.flatMap((s) => s.fields.map((f) => f.key)), LOGO_KEY];

// Mirrors the server patterns (SettingCatalog); the server re-validates every save.
const HTTPS = /^https:\/\/([A-Za-z0-9-]+\.)+[A-Za-z]{2,63}(:[0-9]{2,5})?(\/[A-Za-z0-9._~%!$&'()*+,;=:@/-]*)?$/;
const HEX = /^#[0-9A-Fa-f]{6}$/;
const EMAIL = /^[^@\s]+@[^@\s]+\.[^@\s]+$/;
const PHONE = /^[0-9+()\- ]{1,20}$/;
const BIZNO = /^[0-9]{3}-[0-9]{2}-[0-9]{5}$/;

/** i18n key of the first problem, or null when the value is valid. Blank is valid except for the app name and colors. */
export function validateBrandField(field: BrandField, raw: string): string | null {
  const value = raw.trim();
  if (value.length > field.max) return "dev.brand.err.tooLong";
  if (value === "") return field.key === "store.name" || field.kind === "color" ? "dev.brand.err.required" : null;
  switch (field.kind) {
    case "url":
      return HTTPS.test(value) ? null : "dev.brand.err.url";
    case "color":
      return HEX.test(value) ? null : "dev.brand.err.color";
    case "email":
      return EMAIL.test(value) ? null : "dev.brand.err.email";
    case "phone":
      return PHONE.test(value) ? null : "dev.brand.err.phone";
    case "bizno":
      return BIZNO.test(value) ? null : "dev.brand.err.bizno";
    default:
      return null;
  }
}

export type BrandDraft = Readonly<Record<string, string>>;

/** Draft from the registry's effective values; anything missing or non-string becomes "". */
export const draftFrom = (effective: Readonly<Record<string, unknown>>): BrandDraft =>
  Object.fromEntries(BRAND_KEYS.map((k) => [k, typeof effective[k] === "string" ? (effective[k] as string) : ""]));

/** Only the keys whose trimmed value changed, ready for a group save. */
export function changedValues(initial: BrandDraft, draft: BrandDraft): Record<string, string> {
  const out: Record<string, string> = {};
  for (const key of BRAND_KEYS) {
    const next = (draft[key] ?? "").trim();
    if (next !== (initial[key] ?? "").trim()) out[key] = next;
  }
  return out;
}

/** Map of key -> error i18n key for every invalid field in the draft. */
export function draftErrors(draft: BrandDraft): Record<string, string> {
  const errors: Record<string, string> = {};
  for (const section of BRAND_SECTIONS) {
    for (const field of section.fields) {
      const err = validateBrandField(field, draft[field.key] ?? "");
      if (err) errors[field.key] = err;
    }
  }
  return errors;
}

/** Logo override file rules: the media pipeline accepts JPEG, PNG and WebP up to 10 MB. */
export const LOGO_TYPES = ["image/png", "image/jpeg", "image/webp"] as const;
export const LOGO_MAX_BYTES = 10 * 1024 * 1024;
export const logoFileError = (file: { type: string; size: number }): string | null =>
  !(LOGO_TYPES as readonly string[]).includes(file.type) ? "dev.brand.err.logoType" : file.size > LOGO_MAX_BYTES ? "dev.brand.err.logoSize" : null;
