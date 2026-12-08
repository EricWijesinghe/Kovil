import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { withStepUp } from "../auth/stepUp";
import { useStepUp } from "../auth/StepUpModal";
import { t } from "../i18n/useT";
import { Button, Muted, Panel } from "../ui/primitives";

/** Setting key read by PromoService.requireStacking (ADM-15). */
export const STACKING_KEY = "coupon.stacking_mode";
const ONE_PER_FUNDING = "ONE_PER_FUNDING";
const ALLOW_DUPLICATES = "ALLOW_DUPLICATES";
const SETTINGS_KEY = ["settings", "promo"];

/** Duplicate-coupon rule: one platform plus one seller coupon per order, or duplicates allowed. */
export function StackingRuleToggle() {
  const qc = useQueryClient();
  const { prompt, modal } = useStepUp();
  const [note, setNote] = useState<string | null>(null);
  const settings = useQuery({ queryKey: SETTINGS_KEY, queryFn: () => api.settings() });
  const current = settings.data?.find((s) => s.key === STACKING_KEY)?.value ?? ONE_PER_FUNDING;
  const [choice, setChoice] = useState<string | null>(null);
  const selected = choice ?? String(current);
  const save = useMutation({
    mutationFn: () =>
      withStepUp((token) => api.saveSetting(STACKING_KEY, selected, token), prompt, api.stepUp),
    onSuccess: () => {
      setNote(t("promo.stacking.saved"));
      void qc.invalidateQueries({ queryKey: SETTINGS_KEY });
    },
  });
  return (
    <Panel>
      <p className="font-medium text-ink">{t("promo.stacking.title")}</p>
      <div className="mt-3 flex flex-wrap gap-2">
        <Button variant={selected === ONE_PER_FUNDING ? "primary" : "ghost"} onClick={() => setChoice(ONE_PER_FUNDING)}>
          {t("promo.stacking.onePerFunding")}
        </Button>
        <Button variant={selected === ALLOW_DUPLICATES ? "primary" : "ghost"} onClick={() => setChoice(ALLOW_DUPLICATES)}>
          {t("promo.stacking.allowDuplicates")}
        </Button>
      </div>
      <div className="mt-3 flex flex-wrap items-center gap-3">
        <Button onClick={() => save.mutate()} disabled={save.isPending || selected === String(current)}>
          {t("promo.stacking.save")}
        </Button>
        <Muted>{t("promo.stacking.hint")}</Muted>
      </div>
      {note ? <Muted>{note}</Muted> : null}
      {save.isError ? <Muted>{errorMessage(save.error)}</Muted> : null}
      {modal}
    </Panel>
  );
}
