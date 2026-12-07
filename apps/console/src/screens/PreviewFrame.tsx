import { t } from "../i18n/useT";

/**
 * Marketing HTML renders only here: separate origin (ads host), no allow-scripts,
 * no allow-same-origin, so the frame has an opaque origin with no cookies (ADR-035).
 */
export function PreviewFrame({ src }: { src: string }) {
  return (
    <iframe
      title={t("cn.campaignPreview")}
      src={src}
      sandbox="allow-popups allow-popups-to-escape-sandbox"
      referrerPolicy="no-referrer"
      loading="lazy"
      className="glass aspect-[4/5] w-full rounded-xl bg-white"
    />
  );
}
