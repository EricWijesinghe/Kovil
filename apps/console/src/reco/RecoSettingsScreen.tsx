import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createRecoAdminApi, type RecoWeightsView } from "../api/reco";
import { createApiClient } from "../api/client";
import { env } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, Failed, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import {
  EXPLORE_RANGE,
  EXPOSURE_RANGE,
  WEIGHT_KEYS,
  WEIGHT_STEP,
  type RecoForm,
  type WeightKey,
  isSameReco,
  setWeight,
  validateRecoForm,
  weightSum,
} from "./recoRules";

const recoApi = createRecoAdminApi(createApiClient(env, navigator.language));
const QUERY_KEY = ["reco", "weights"];
const PREVIEW_TILES = 6;
/** Prototype places the exploration tile at slot 5 of the preview. */
const PREVIEW_EXPLORE_INDEX = 4;

/** A-24: feed weights w1-w4 (sum 1), exploration tile ratio, new-product exposure window. */
export function RecoSettingsScreen() {
  return <Gate min="ADMIN">{() => <RecoSettings />}</Gate>;
}

function RecoSettings() {
  const query = useQuery({ queryKey: QUERY_KEY, queryFn: () => recoApi.get() });
  return (
    <>
      <PageTitle>{t("recoAdmin.title")}</PageTitle>
      {query.isPending ? <Loading label={t("cn.loading")} /> : null}
      {query.isError ? (
        <Failed
          message={errorMessage(query.error)}
          retryLabel={t("cn.retry")}
          onRetry={() => void query.refetch()}
        />
      ) : null}
      {query.data ? <RecoEditor saved={query.data} /> : null}
    </>
  );
}

function RecoEditor({ saved }: { saved: RecoWeightsView }) {
  const qc = useQueryClient();
  const [form, setForm] = useState<RecoForm>(saved);
  const [errors, setErrors] = useState<string[]>([]);
  const save = useMutation({
    mutationFn: (f: RecoForm) => recoApi.save(f),
    onSuccess: (view) => {
      setForm(view);
      void qc.invalidateQueries({ queryKey: QUERY_KEY });
    },
  });
  const submit = () => {
    const problems = validateRecoForm(form);
    setErrors(problems);
    if (problems.length === 0) save.mutate(form);
  };
  const dirty = !isSameReco(form, saved);
  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <Panel>
        <p className="font-medium text-ink">{t("recoAdmin.weights")}</p>
        <div className="mt-3 flex flex-col gap-3">
          {WEIGHT_KEYS.map((k) => (
            <WeightSlider
              key={k}
              weightKey={k}
              value={form[k]}
              onChange={(v) => setForm((f) => setWeight(f, k, v))}
            />
          ))}
        </div>
        <Muted>{t("recoAdmin.sum", { sum: weightSum(form).toFixed(2) })}</Muted>
        <div className="mt-4 grid grid-cols-2 gap-3">
          <NumberField
            label={t("recoAdmin.exploreRatio")}
            hint={t("recoAdmin.exploreHint", { min: EXPLORE_RANGE.min, max: EXPLORE_RANGE.max })}
            value={form.exploreEvery}
            min={EXPLORE_RANGE.min}
            max={EXPLORE_RANGE.max}
            onChange={(v) => setForm({ ...form, exploreEvery: v })}
          />
          <NumberField
            label={t("recoAdmin.exposureDays")}
            hint={t("recoAdmin.exposureHint", { min: EXPOSURE_RANGE.min, max: EXPOSURE_RANGE.max })}
            value={form.newExposureDays}
            min={EXPOSURE_RANGE.min}
            max={EXPOSURE_RANGE.max}
            onChange={(v) => setForm({ ...form, newExposureDays: v })}
          />
        </div>
        <Muted>{t("recoAdmin.fixedRules")}</Muted>
        {errors.length > 0 ? <Muted>{errors.map((k) => t(`recoAdmin.errors.${k}`)).join(", ")}</Muted> : null}
        {save.isError ? <Muted>{errorMessage(save.error)}</Muted> : null}
        {save.isSuccess && !dirty ? <Muted>{t("recoAdmin.saved")}</Muted> : null}
        <div className="mt-4 flex gap-3">
          <Button
            variant="ghost"
            onClick={() => {
              setForm(saved);
              setErrors([]);
            }}
            disabled={!dirty || save.isPending}
          >
            {t("recoAdmin.revert")}
          </Button>
          <Button onClick={submit} disabled={!dirty || save.isPending}>
            {t("recoAdmin.save")}
          </Button>
        </div>
      </Panel>
      <Panel>
        <p className="font-medium text-ink">{t("recoAdmin.preview")}</p>
        <div className="mt-3 grid grid-cols-3 gap-2">
          {Array.from({ length: PREVIEW_TILES }, (_, i) => (
            <div key={i} className="relative aspect-square rounded-lg bg-sky">
              {i === PREVIEW_EXPLORE_INDEX ? (
                <span className="absolute left-1 top-1 rounded bg-ink px-1.5 py-0.5 text-[10px] font-medium text-white">
                  {t("recoAdmin.discover")}
                </span>
              ) : null}
            </div>
          ))}
        </div>
        <Muted>{t("recoAdmin.previewNote", { every: form.exploreEvery })}</Muted>
      </Panel>
    </div>
  );
}

function WeightSlider({
  weightKey,
  value,
  onChange,
}: {
  weightKey: WeightKey;
  value: number;
  onChange: (v: number) => void;
}) {
  const id = `reco-${weightKey}`;
  return (
    <div className="grid grid-cols-[1fr_3rem] items-center gap-3">
      <label htmlFor={id} className="text-sm text-ink">
        {t(`recoAdmin.${weightKey}`)}
      </label>
      <span className="text-right text-sm tabular-nums text-ink">{value.toFixed(2)}</span>
      <input
        id={id}
        type="range"
        min={0}
        max={1}
        step={WEIGHT_STEP}
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        className="col-span-2"
      />
    </div>
  );
}

function NumberField({
  label,
  hint,
  value,
  min,
  max,
  onChange,
}: {
  label: string;
  hint: string;
  value: number;
  min: number;
  max: number;
  onChange: (v: number) => void;
}) {
  return (
    <label className="flex flex-col gap-1 text-sm text-ink">
      {label}
      <input
        type="number"
        inputMode="numeric"
        min={min}
        max={max}
        step={1}
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        className="rounded-lg border border-hairline bg-canvas px-3 py-2"
      />
      <span className="text-xs text-dim">{hint}</span>
    </label>
  );
}
