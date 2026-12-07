import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useParams } from "@tanstack/react-router";
import { useState } from "react";
import { adsApi } from "../../api/growthInstance";
import { errorMessage } from "../../api/errors";
import type { AdPlacement, CampaignStatus } from "../../api/ads";
import { Gate } from "../../ui/Gate";
import { Button, Field, Muted, PageTitle, Panel } from "../../ui/primitives";
import { t } from "../../i18n/useT";
import { Select } from "../../growth/Select";
import { AdsCreativesPanel } from "./AdsCreativesPanel";

const STATUSES: Exclude<CampaignStatus, "DRAFT">[] = ["ACTIVE", "PAUSED", "ENDED"];
const PLACEMENTS: AdPlacement[] = [
  "HOME_BANNER", "CATEGORY_BANNER", "SEARCH_BANNER", "CAMPAIGN_LANDING", "SELLER_PROMOTION", "SPONSORED_PRODUCT", "SPONSORED_CATEGORY",
];

export function AdsCampaignDetailScreen() {
  return <Gate min="STAFF">{() => <CampaignDetail />}</Gate>;
}

function CampaignDetail() {
  const { id = "" } = useParams({ strict: false });
  return (
    <>
      <PageTitle>{t("gr.campaign.detail")}</PageTitle>
      <div className="flex flex-col gap-4">
        <StatusControl id={id} />
        <FlightPanel id={id} />
        <AdsCreativesPanel campaignId={id} />
      </div>
    </>
  );
}

function StatusControl({ id }: { id: string }) {
  const qc = useQueryClient();
  const m = useMutation({
    mutationFn: (status: Exclude<CampaignStatus, "DRAFT">) => adsApi.updateCampaign(id, { status }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["ads", "campaigns"] }),
  });
  return (
    <Panel>
      <h2 className="mb-3 font-semibold">{t("gr.campaign.status")}</h2>
      <div className="flex flex-wrap gap-2" role="group" aria-label={t("gr.campaign.status")}>
        {STATUSES.map((s) => (
          <Button key={s} variant="ghost" disabled={m.isPending} aria-pressed={m.variables === s} onClick={() => m.mutate(s)}>
            {t(`gr.status.${s}`)}
          </Button>
        ))}
      </div>
      {m.isError ? <p role="alert" className="mt-3 text-sm text-danger">{errorMessage(m.error)}</p> : null}
    </Panel>
  );
}

function FlightPanel({ id }: { id: string }) {
  const [placement, setPlacement] = useState<AdPlacement>("HOME_BANNER");
  const [locales, setLocales] = useState("");
  const [weight, setWeight] = useState(1);
  const [error, setError] = useState<string>();
  const [added, setAdded] = useState(0);
  const valid = Number.isInteger(weight) && weight >= 1 && weight <= 1000;

  const add = async () => {
    setError(undefined);
    try {
      const list = locales.split(",").map((l) => l.trim()).filter(Boolean);
      await adsApi.addFlight(id, { placement, locales: list, weight });
      setAdded((n) => n + 1);
    } catch (err) {
      setError(errorMessage(err));
    }
  };

  return (
    <Panel>
      <h2 className="mb-3 font-semibold">{t("gr.flight.title")}</h2>
      <Muted>{t("gr.flight.hint")}</Muted>
      <div className="mt-3 grid gap-4 sm:grid-cols-3">
        <Select label={t("gr.flight.placement")} value={placement} options={PLACEMENTS.map((p): [string, string] => [p, t(`gr.placement.${p}`)])}
          onChange={(v) => setPlacement(v as AdPlacement)} />
        <Field label={t("gr.flight.locales")} hint={t("gr.flight.localesHint")} value={locales} onChange={(e) => setLocales(e.target.value)} />
        <Field label={t("gr.flight.weight")} type="number" min={1} max={1000} value={weight}
          onChange={(e) => setWeight(Math.trunc(Number(e.target.value)))} />
      </div>
      <div className="mt-3 flex items-center gap-3">
        <Button disabled={!valid} onClick={() => void add()}>{t("gr.flight.add")}</Button>
        {added > 0 ? <Muted>{t("gr.flight.added", { count: added })}</Muted> : null}
      </div>
      {error ? <p role="alert" className="mt-3 text-sm text-danger">{error}</p> : null}
    </Panel>
  );
}
