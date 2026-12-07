import { useState, type FormEvent } from "react";
import { adsApi } from "../api/growthInstance";
import { errorMessage } from "../api/errors";
import type { OwnerType, PricingModel, Pacing } from "../api/ads";
import { t } from "../i18n/useT";
import { Button, Field, Muted, Panel } from "../ui/primitives";
import { campaignErrors, toCampaignRequest, type CampaignInput } from "./adsRules";
import { Select } from "./Select";

const EMPTY: CampaignInput = {
  name: "", ownerType: "STAFF", ownerId: "", partnerId: "", pricingModel: "CPC",
  bidKrw: 0, cpaCapKrw: 0, budgetKrw: 0, startAt: "", endAt: "",
};

const OWNERS: OwnerType[] = ["STAFF", "SELLER", "PARTNER"];
const PRICING: PricingModel[] = ["CPC", "FIXED", "CPA"];
const PACING: Pacing[] = ["EVEN", "ASAP"];
const int = (raw: string): number => Math.max(0, Math.trunc(Number(raw) || 0));

/** Budget, pacing, schedule, pricing and partner for a new campaign (contract has no PATCH; edits need a new contract route). */
export function CampaignForm({ onCreated }: { onCreated: (id: string) => void }) {
  const [draft, setDraft] = useState<CampaignInput>(EMPTY);
  const [pacing, setPacing] = useState<Pacing>("EVEN");
  const [error, setError] = useState<string>();
  const set = <K extends keyof CampaignInput>(key: K, value: CampaignInput[K]) => setDraft((d) => ({ ...d, [key]: value }));
  const errors = campaignErrors(draft);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (errors.length) return;
    setError(undefined);
    try {
      const res = await adsApi.createCampaign(toCampaignRequest(draft, pacing));
      onCreated(res.id);
    } catch (err) {
      setError(errorMessage(err));
    }
  };

  return (
    <Panel strong>
      <form onSubmit={(e) => void submit(e)} className="grid gap-4 sm:grid-cols-2" noValidate>
        <Field label={t("gr.campaign.name")} value={draft.name} onChange={(e) => set("name", e.target.value)} />
        <Select label={t("gr.campaign.owner")} value={draft.ownerType} options={OWNERS.map((o): [string, string] => [o, t(`gr.owner.${o}`)])}
          onChange={(v) => set("ownerType", v as OwnerType)} />
        <Field label={t("gr.campaign.ownerId")} value={draft.ownerId} onChange={(e) => set("ownerId", e.target.value)} />
        <Field label={t("gr.campaign.partnerId")} value={draft.partnerId} onChange={(e) => set("partnerId", e.target.value)} />
        <Select label={t("gr.campaign.pricing")} value={draft.pricingModel} options={PRICING.map((p): [string, string] => [p, t(`gr.pricing.${p}`)])}
          onChange={(v) => set("pricingModel", v as PricingModel)} />
        {draft.pricingModel === "CPC" ? (
          <Field label={t("gr.campaign.bid")} type="number" min={1} step={1} value={draft.bidKrw || ""}
            onChange={(e) => set("bidKrw", int(e.target.value))} />
        ) : null}
        {draft.pricingModel === "CPA" ? (
          <Field label={t("gr.campaign.cpaCap")} type="number" min={1} step={1} value={draft.cpaCapKrw || ""}
            onChange={(e) => set("cpaCapKrw", int(e.target.value))} />
        ) : null}
        <Field label={t("gr.campaign.budget")} type="number" min={1} step={1} value={draft.budgetKrw || ""}
          onChange={(e) => set("budgetKrw", int(e.target.value))} />
        <Select label={t("gr.campaign.pacing")} value={pacing} options={PACING.map((p): [string, string] => [p, t(`gr.pacing.${p}`)])}
          onChange={(v) => setPacing(v as Pacing)} />
        <Field label={t("gr.campaign.start")} type="datetime-local" value={draft.startAt} onChange={(e) => set("startAt", e.target.value)} />
        <Field label={t("gr.campaign.end")} type="datetime-local" value={draft.endAt} onChange={(e) => set("endAt", e.target.value)} />
        <div className="sm:col-span-2 flex flex-col gap-2">
          {errors.length ? <Muted>{errors.map((k) => t(k)).join(" · ")}</Muted> : null}
          {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
          <Button type="submit" disabled={errors.length > 0}>{t("gr.campaign.save")}</Button>
        </div>
      </form>
    </Panel>
  );
}
