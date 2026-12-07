import { canSave, pairBadge, AA_TEXT, type PairBadge } from "./contrast";
import { t } from "../../i18n/useT";
import { Badge, Muted } from "../../ui/primitives";

const INK = "#1D1D1F";
const WHITE = "#FFFFFF";
const HEX = /^#[0-9A-Fa-f]{6}$/;

/** Text/background pairs the glass theme renders with the two brand colours (ADR-030 pairs). */
export function themeBadges(primary: string, action: string): PairBadge[] {
  if (!HEX.test(primary) || !HEX.test(action)) {
    return [{ label: t("cc.theme.invalidColour"), ratio: 0, min: AA_TEXT, pass: false }];
  }
  return [
    pairBadge(t("cc.theme.pair.primaryOnWhite"), primary, WHITE, AA_TEXT),
    pairBadge(t("cc.theme.pair.inkOnAction"), INK, action, AA_TEXT),
    pairBadge(t("cc.theme.pair.whiteOnPrimary"), WHITE, primary, AA_TEXT),
  ];
}

/** Save gate for the theme: true only when every pair passes WCAG 2.2 AA. */
export const themeSaveAllowed = (primary: string, action: string): boolean => canSave(themeBadges(primary, action));

/** Sandboxed preview: renders the candidate colours only, never the live theme. */
export function ThemePreview({ primary, action }: { primary: string; action: string }) {
  const badges = themeBadges(primary, action);
  return (
    <section aria-labelledby="theme-preview-title" className="flex flex-col gap-3 rounded-2xl bg-white p-4">
      <h2 id="theme-preview-title" className="text-[15px] font-semibold text-[#1D1D1F]">{t("cc.theme.title")}</h2>
      <Muted>{t("cc.theme.hint")}</Muted>
      <div className="grid gap-3 md:grid-cols-2">
        <div className="rounded-2xl p-4" style={{ background: WHITE, color: primary, border: "1px solid #E5E5EA" }}>
          <p className="text-lg font-semibold">{t("cc.theme.sampleHeading")}</p>
          <p className="text-sm" style={{ color: INK }}>{t("cc.theme.sampleBody")}</p>
        </div>
        <div className="flex flex-col gap-2 rounded-2xl p-4" style={{ background: primary, color: WHITE }}>
          <p className="text-sm font-semibold">{t("cc.theme.sampleBanner")}</p>
          <span className="inline-block w-fit rounded-full px-4 py-1.5 text-sm font-semibold" style={{ background: action, color: INK }}>
            {t("cc.theme.sampleButton")}
          </span>
        </div>
      </div>
      <ul className="flex flex-wrap gap-2" aria-label={t("cc.theme.contrastLabel")}>
        {badges.map((b) => (
          <li key={b.label} className="flex items-center gap-2 text-sm">
            <Badge label={`${b.label} ${b.ratio.toFixed(2)}:1`} tone={b.pass ? "success" : "danger"} />
          </li>
        ))}
      </ul>
    </section>
  );
}
