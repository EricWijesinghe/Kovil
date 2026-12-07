import { t } from "../i18n/useT";

/**
 * Marketing HTML preview. The iframe has an empty sandbox: no allow-scripts, no allow-same-origin,
 * so the markup runs with an opaque origin and cannot read console cookies or storage.
 */
export function CreativePreview({ html }: { html: string }) {
  return (
    <iframe
      title={t("gr.creative.previewTitle")}
      srcDoc={html}
      sandbox=""
      referrerPolicy="no-referrer"
      loading="lazy"
      className="glass aspect-[4/5] w-full rounded-xl bg-white"
    />
  );
}
