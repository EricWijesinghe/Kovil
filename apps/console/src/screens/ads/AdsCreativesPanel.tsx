import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { adsApi } from "../../api/growthInstance";
import { errorMessage } from "../../api/errors";
import type { CreativeSummary } from "../../api/ads";
import { t } from "../../i18n/useT";
import { Badge, Button, Failed, Loading, Muted, Panel } from "../../ui/primitives";
import { AbResults } from "../../growth/AbResults";
import { CreativeForm } from "../../growth/CreativeForm";
import { CreativePreview } from "../../growth/CreativePreview";

/** Creatives (review queue), create form and A/B results for one campaign. */
export function AdsCreativesPanel({ campaignId }: { campaignId: string }) {
  const [adding, setAdding] = useState(false);
  const qc = useQueryClient();
  const creatives = useQuery({ queryKey: ["ads", "creatives", campaignId], queryFn: () => adsApi.creatives(campaignId) });
  const variants = useQuery({ queryKey: ["ads", "variants", campaignId], queryFn: () => adsApi.variantResults(campaignId) });
  const refresh = () => void qc.invalidateQueries({ queryKey: ["ads", "creatives", campaignId] });

  return (
    <Panel>
      <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <h2 className="font-semibold">{t("gr.creative.title")}</h2>
        <Button variant="ghost" onClick={() => setAdding((a) => !a)}>{t("gr.creative.new")}</Button>
      </div>
      {adding ? <div className="mb-4"><CreativeForm campaignId={campaignId} onCreated={refresh} /></div> : null}
      <CreativeList query={creatives} onChanged={refresh} />
      <h3 className="mb-2 mt-6 font-semibold">{t("gr.ab.title")}</h3>
      {variants.isPending ? <Loading label={t("c.loading")} /> : null}
      {variants.isError ? <Failed message={errorMessage(variants.error)} retryLabel={t("c.retry")} onRetry={() => void variants.refetch()} /> : null}
      {variants.data ? <AbResults rows={variants.data} /> : null}
    </Panel>
  );
}

function CreativeList({ query, onChanged }: { query: { isPending: boolean; isError: boolean; error: unknown; data?: CreativeSummary[] | undefined; refetch: () => unknown }; onChanged: () => void }) {
  if (query.isPending) return <Loading label={t("c.loading")} />;
  if (query.isError) return <Failed message={errorMessage(query.error)} retryLabel={t("c.retry")} onRetry={() => void query.refetch()} />;
  if (!query.data?.length) return <Muted>{t("gr.creative.empty")}</Muted>;
  return (
    <ul className="flex flex-col gap-4">
      {query.data.map((c) => <CreativeRow key={c.id} creative={c} onChanged={onChanged} />)}
    </ul>
  );
}

function CreativeRow({ creative, onChanged }: { creative: CreativeSummary; onChanged: () => void }) {
  const review = useMutation({ mutationFn: (approve: boolean) => adsApi.reviewCreative(creative.id, approve), onSuccess: onChanged });
  const tone = creative.review === "APPROVED" ? "success" : creative.review === "REJECTED" ? "danger" : "saffron";
  return (
    <li className="glass rounded-xl p-4">
      <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
        <span className="text-sm">{creative.kind} · {creative.variant ?? "A"} · {creative.locale ?? "—"}</span>
        <Badge label={t(`gr.review.${creative.review}`)} tone={tone} />
      </div>
      {creative.kind === "HTML" ? <CreativePreview html={creative.payload.html ?? ""} /> : <p className="text-sm">{creative.payload.headline}</p>}
      {creative.review === "REVIEW" ? (
        <div className="mt-3 flex gap-2">
          <Button disabled={review.isPending} onClick={() => review.mutate(true)}>{t("gr.review.approve")}</Button>
          <Button variant="danger" disabled={review.isPending} onClick={() => review.mutate(false)}>{t("gr.review.reject")}</Button>
        </div>
      ) : null}
      {review.isError ? <p role="alert" className="mt-2 text-sm text-danger">{errorMessage(review.error)}</p> : null}
    </li>
  );
}
