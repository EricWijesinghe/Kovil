import { KovilWordmark } from "../ui/KovilWordmark";
import { t } from "../i18n/useT";
import type { BrandDraft } from "./brandingModel";

const SOCIAL = ["instagram", "youtube", "tiktok", "x", "facebook", "kakao_channel", "blog"] as const;
const DEFAULT_PRIMARY = "#111111";
const DEFAULT_ACTION = "#FF3E8A";
const HEX = /^#[0-9A-Fa-f]{6}$/;

const color = (value: string | undefined, fallback: string): string => (value && HEX.test(value) ? value : fallback);

/**
 * Phone-sized preview of what the apps render from app-config: logo (custom or the locked
 * wordmark), app name, colours and the footer links. White surfaces, no glass, no shadows.
 */
export function BrandPreview({ draft, logoUrl }: { draft: BrandDraft; logoUrl: string | null }) {
  const primary = color(draft["brand.primary_color"], DEFAULT_PRIMARY);
  const action = color(draft["brand.action_color"], DEFAULT_ACTION);
  const name = draft["store.name"]?.trim() || "KOVIL";
  const socials = SOCIAL.filter((s) => (draft[`brand.social.${s}`] ?? "").trim() !== "");
  const legal = [draft["legal.company_name"], draft["legal.ceo_name"], draft["legal.business_reg_no"], draft["legal.address"]]
    .map((v) => (v ?? "").trim())
    .filter(Boolean);
  return (
    <figure aria-label={t("dev.brand.preview")} className="mx-auto w-[300px] overflow-hidden rounded-[28px] border border-hairline bg-white">
      <header className="flex items-center justify-between border-b border-hairline px-4 py-3">
        {logoUrl ? <img src={logoUrl} alt={name} className="h-7 max-w-[120px] object-contain" /> : <KovilWordmark />}
        <span className="text-xs font-semibold text-ink">{name}</span>
      </header>
      <div className="flex flex-col gap-3 p-4">
        <div className="h-24 rounded-xl bg-[#F5F5F7]" />
        <p className="text-sm font-semibold" style={{ color: primary }}>{t("dev.brand.previewHeadline")}</p>
        <button type="button" tabIndex={-1} className="h-10 rounded-[10px] text-sm font-bold text-white" style={{ backgroundColor: primary }}>
          {t("dev.brand.previewPrimary")}
        </button>
        <span className="self-start rounded-full px-2.5 py-0.5 text-xs font-bold text-[#1D1D1F]" style={{ backgroundColor: action }}>
          {t("dev.brand.previewAction")}
        </span>
      </div>
      <footer className="flex flex-col gap-1 border-t border-hairline bg-white px-4 py-3 text-[10px] text-dim">
        {socials.length ? <p>{socials.map((s) => t(`dev.brand.field.brand.social.${s}`)).join(" · ")}</p> : null}
        <p>
          {draft["legal.terms_url"] ? t("dev.brand.field.legal.terms_url") : null}
          {draft["legal.terms_url"] && draft["legal.privacy_url"] ? " · " : null}
          {draft["legal.privacy_url"] ? t("dev.brand.field.legal.privacy_url") : null}
        </p>
        {legal.length ? <p>{legal.join(" | ")}</p> : null}
      </footer>
    </figure>
  );
}
