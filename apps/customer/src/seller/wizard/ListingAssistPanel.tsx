import { Button, GlassCard, Txt } from "@kovil/ui";
import { useState } from "react";
import { apiRequest, ApiError } from "../../api/client";
import { useT } from "../../i18n";

/** Mirrors backend SellerAssistDtos (F17-06). Drafts only; nothing is saved server-side. */
export interface ListingDraftRequest {
  productName: string;
  brand?: string;
  material?: string;
  color?: string;
  size?: string;
  condition?: string;
  photoAltTexts: string[];
}

export interface LocalizedText {
  locale: "ko" | "en" | "zh" | "vi";
  title: string;
  description: string;
}

export interface ListingDraft {
  texts: LocalizedText[];
  categoryCode: string;
  sizeChartTemplate: string;
  policyFlags: { code: string; term: string }[];
  submittable: boolean;
}

export interface ListingAssistPanelProps {
  token: string | undefined;
  request: ListingDraftRequest;
  /** Seller accepts a locale's copy; the wizard decides what to prefill. Seller edits before submit. */
  onApply: (draft: ListingDraft, text: LocalizedText) => void;
}

/** Hides itself when the server returns FEATURE_DISABLED (flag ai.seller_assist off). */
export function ListingAssistPanel({ token, request, onApply }: ListingAssistPanelProps) {
  const { t, locale } = useT();
  const [draft, setDraft] = useState<ListingDraft | null>(null);
  const [busy, setBusy] = useState(false);
  const [hidden, setHidden] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const generate = async () => {
    setBusy(true);
    setError(null);
    try {
      setDraft(
        await apiRequest<ListingDraft>("/v1/seller/assist/listing-drafts", {
          method: "POST",
          token,
          body: request,
        }),
      );
    } catch (err) {
      if (err instanceof ApiError && err.code === "FEATURE_DISABLED") setHidden(true);
      else setError(t("seller.assist.error"));
    } finally {
      setBusy(false);
    }
  };

  if (hidden) return null;
  const current = draft?.texts.find((x) => x.locale === locale) ?? draft?.texts[0];

  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.assist.hint")}</Txt>
      <Button label={t("seller.assist.generate")} kind="glass" onPress={generate} disabled={busy || !request.productName} />
      {error ? <Txt variant="caption">{error}</Txt> : null}
      {draft && current ? (
        <>
          <Txt variant="caption">{current.title}</Txt>
          <Txt variant="caption" dim>{current.description}</Txt>
          {draft.policyFlags.map((f) => (
            <Txt key={`${f.code}-${f.term}`} variant="caption">{t("seller.assist.policyFlag")}: {f.term}</Txt>
          ))}
          <Button label={t("seller.assist.apply")} kind="glass" onPress={() => onApply(draft, current)} disabled={!draft.submittable} />
        </>
      ) : null}
    </GlassCard>
  );
}
