import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState, type ChangeEvent } from "react";
import { createApiClient } from "../api/client";
import { createRecoApi, type RecoSettings } from "../api/reco";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Button, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { validateReco, WEIGHT_KEYS, weightSum, type WeightKey } from "./recoRules";

const recoApi = createRecoApi(createApiClient(env, navigator.language));

/** Feed weights and exploration tiles (A-24). Save stays disabled until the weights total 1.000. */
export function RecoSettingsScreen() {
  return <Gate min="ADMIN">{() => <RecoSettingsView />}</Gate>;
}

function RecoSettingsView() {
  const qc = useQueryClient();
  const current = useQuery({ queryKey: ["reco", "settings"], queryFn: () => recoApi.current() });
  const [draft, setDraft] = useState<RecoSettings | null>(null);
  useEffect(() => {
    if (current.data) setDraft(current.data);
  }, [current.data]);
  const save = useMutation({
    mutationFn: (s: RecoSettings) => recoApi.save(s),
    onSuccess: (s) => {
      qc.setQueryData(["reco", "settings"], s);
    },
  });

  if (current.isPending || draft === null) return <Loading label={t("c.loading")} />;
  if (current.isError) return <Failed message={errorMessage(current.error)} retryLabel={t("c.retry")} onRetry={() => void current.refetch()} />;

  const problem = validateReco(draft);
  const set = (key: keyof RecoSettings) => (e: ChangeEvent<HTMLInputElement>) => setDraft({ ...draft, [key]: Number(e.target.value) });

  return (
    <>
      <PageTitle>{t("reco.admin.title")}</PageTitle>
      <div className="grid gap-4 md:grid-cols-2">
        <Panel className="flex flex-col gap-3">
          <h2 className="font-semibold">{t("reco.admin.weights")}</h2>
          {WEIGHT_KEYS.map((k: WeightKey) => (
            <Field key={k} label={t(`reco.admin.weight.${k}`)} type="number" step="0.001" min="0" max="1" value={draft[k]} onChange={set(k)} />
          ))}
          <p className="text-sm tabular-nums">{t("reco.admin.sum", { sum: weightSum(draft).toFixed(3) })}</p>
        </Panel>
        <Panel className="flex flex-col gap-3">
          <h2 className="font-semibold">{t("reco.admin.exploration")}</h2>
          <Field label={t("reco.admin.exploreRatio")} type="number" step="0.01" min="0" max="1" value={draft.exploreRatio} onChange={set("exploreRatio")} />
          <Field label={t("reco.admin.newProductDays")} type="number" step="1" min="1" max="30" value={draft.newProductDays} onChange={set("newProductDays")} />
          <Field label={t("reco.admin.sameSeller")} type="number" step="1" min="1" max="5" value={draft.sameSellerConsecutive} onChange={set("sameSellerConsecutive")} />
          <Field label={t("reco.admin.popularityCap")} type="number" step="0.01" min="0.5" max="1" value={draft.popularityCapPct} onChange={set("popularityCapPct")} />
        </Panel>
      </div>
      {problem ? <Muted>{t(`reco.admin.error.${problem}`)}</Muted> : null}
      <div className="mt-4 flex flex-wrap gap-2">
        <Button variant="ghost" onClick={() => current.data && setDraft(current.data)}>{t("reco.admin.revert")}</Button>
        <Gate min="ADMIN">
          {() => (
            <Button disabled={problem !== null || save.isPending} onClick={() => save.mutate(draft)}>
              {t("reco.admin.save")}
            </Button>
          )}
        </Gate>
      </div>
      {save.isError ? <Failed message={errorMessage(save.error)} retryLabel={t("c.retry")} onRetry={() => save.reset()} /> : null}
    </>
  );
}
