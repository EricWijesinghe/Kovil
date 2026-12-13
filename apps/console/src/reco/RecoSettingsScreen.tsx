import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createRecoAdminApi, PREVIEW_LIMIT, type RecoPreviewItem, type RecoWeightsView } from "../api/reco";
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
  isIntIn,
  isSameReco,
  setWeight,
  validateRecoForm,
  weightSum,
} from "./recoRules";

const recoApi = createRecoAdminApi(createApiClient(env, navigator.language));
const QUERY_KEY = ["reco", "weights"];
const PREVIEW_KEY = ["reco", "preview"];

/** A-24: feed weights w1-w4 (sum 1), exploration tile ratio, new-product exposure window. */
export function RecoSettingsScreen() {
  return <Gate min="ADMIN">{() => <RecoSettings />}</Gate>;
}

export function RecoSettings() {
  const query = useQuery({ queryKey: QUERY_KEY, queryFn: () => recoApi.get() });
  return (
    <>
      <PageTitle>{t("recoAdmin.title")}</PageTitle>
      {query.isPending ? <Loading label={t("c.loading")} /> : null}
      {query.isError ? (
        <Failed
          message={errorMessage(query.error)}
          retryLabel={t("c.retry")}
          onRetry={() => void query.refetch()}
        />
      ) : null}
      {query.data ? <RecoEditor saved={query.data} /> : null}
    </>
  );
}

export function RecoEditor({ saved }: { saved: RecoWeightsView }) {
  const qc = useQueryClient();
  const [form, setForm] = useState<RecoForm>(saved);
  const save = useMutation({
    mutationFn: (f: RecoForm) => recoApi.save(f),
    onSuccess: (view) => {
      setForm(view);
      void qc.invalidateQueries({ queryKey: QUERY_KEY });
    },
  });
  const problems = validateRecoForm(form);
  const dirty = !isSameReco(form, saved);
  const canSave = dirty && problems.length === 0 && !save.isPending;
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
        <div className="mt-3 grid grid-cols-2 gap-3">
          {/* shortcut: same-seller spacing and the popularity cap are not stored by the backend yet; shown as a dash until the reco settings contract gains them (gap-analysis). */}
          <ReadOnlyField label={t("recoAdmin.sameSeller")} hint={t("recoAdmin.sameSellerHint")} />
          <ReadOnlyField label={t("recoAdmin.popularityCap")} hint={t("recoAdmin.popularityCapHint")} />
        </div>
        <Muted>{t("recoAdmin.fixedRules")}</Muted>
        {problems.length > 0 ? (
          <Muted>{problems.map((k) => t(`recoAdmin.errors.${k}`)).join(", ")}</Muted>
        ) : null}
        {save.isError ? <Muted>{errorMessage(save.error)}</Muted> : null}
        {save.isSuccess && !dirty ? <Muted>{t("recoAdmin.saved")}</Muted> : null}
        <div className="mt-4 flex gap-3">
          <Button variant="ghost" onClick={() => setForm(saved)} disabled={!dirty || save.isPending}>
            {t("recoAdmin.revert")}
          </Button>
          <Button onClick={() => save.mutate(form)} disabled={!canSave}>
            {t("recoAdmin.save")}
          </Button>
        </div>
      </Panel>
      <Panel>
        <PreviewPanel every={form.exploreEvery} />
      </Panel>
    </div>
  );
}

/** Sample tiles from the live feed; the Discover pill follows the draft ratio (1 of every N slots). */
function PreviewPanel({ every }: { every: number }) {
  const preview = useQuery({ queryKey: PREVIEW_KEY, queryFn: () => recoApi.preview(), retry: false });
  const tiles: (RecoPreviewItem | undefined)[] = Array.from(
    { length: PREVIEW_LIMIT },
    (_, i) => preview.data?.[i],
  );
  const ratioValid = isIntIn(every, EXPLORE_RANGE);
  return (
    <>
      <p className="font-medium text-ink">{t("recoAdmin.preview")}</p>
      <div className="mt-3 grid grid-cols-3 gap-2">
        {tiles.map((item, i) => (
          <div key={i} className="relative aspect-square overflow-hidden rounded-lg bg-sky">
            {item?.thumbnailUrl ? (
              <img src={item.thumbnailUrl} alt={item.title} className="size-full object-cover" />
            ) : null}
            {ratioValid && (i + 1) % every === 0 ? (
              <span className="absolute left-1 top-1 rounded bg-ink px-1.5 py-0.5 text-[10px] font-medium text-white">
                {t("recoAdmin.discover")}
              </span>
            ) : null}
          </div>
        ))}
      </div>
      {/* shortcut: no feed impression/click events yet, so the stats line shows the shared empty label; upgrade with feed click instrumentation. */}
      <Muted>{t("shop.empty")}</Muted>
      <Muted>{t("recoAdmin.previewNote", { every })}</Muted>
    </>
  );
}

function ReadOnlyField({ label, hint }: { label: string; hint: string }) {
  return (
    <div className="flex flex-col gap-1 text-sm text-ink">
      {label}
      <span className="rounded-lg border border-hairline bg-black/[0.03] px-3 py-2 text-dim">—</span>
      <span className="text-xs text-dim">{hint}</span>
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
  const pct = Math.round(value * 100);
  return (
    <div className="grid grid-cols-[1fr_3rem] items-center gap-2">
      <label htmlFor={id} className="text-sm text-ink">
        {t(`recoAdmin.${weightKey}`)}
      </label>
      <span className="text-right text-sm tabular-nums text-ink">{value.toFixed(2)}</span>
      <div className="relative col-span-2 flex h-5 items-center">
        <input
          id={id}
          type="range"
          min={0}
          max={1}
          step={WEIGHT_STEP}
          value={value}
          onChange={(e) => onChange(Number(e.target.value))}
          className="peer absolute inset-0 z-10 h-full w-full cursor-pointer opacity-0"
        />
        <div className="pointer-events-none relative h-1.5 w-full rounded-full bg-hairline">
          <div className="absolute inset-y-0 start-0 rounded-full bg-ink" style={{ width: `${pct}%` }} />
          <div
            className="absolute top-1/2 h-4 w-4 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-ink bg-canvas peer-focus-visible:ring-2 peer-focus-visible:ring-ink/40"
            style={{ insetInlineStart: `${pct}%` }}
          />
        </div>
      </div>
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
