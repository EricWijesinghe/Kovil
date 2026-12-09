import { Button, GlassCard, Txt, color, space } from "@kovil/ui";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import type { OrderItem } from "../api/commerceTypes";
import type { ReturnKind, ReturnReason } from "../api/returns";
import { useT } from "../i18n";
import { MAX_CLAIM_PHOTOS, canContinue, claimSteps, shippingPayer, type ClaimStep, type ReturnDraft } from "./claimSteps";
import { ChipGroup } from "./ReturnOptions";
import { RETURN_REASONS } from "./policy";

const KINDS: readonly ReturnKind[] = ["RETURN", "EXCHANGE"];

/** One claim questionnaire step; the outcome step renders the host's `outcome` content (qty, size, refund, submit). */
export function ClaimQuestionnaire({ items, line, draft, step, index, onChange, onBack, onNext, outcome, canAttachPhotos, onAttachPhotos }: {
  items: OrderItem[]; line: OrderItem; draft: ReturnDraft; step: ClaimStep; index: number;
  onChange: (patch: Partial<ReturnDraft>) => void; onBack: () => void; onNext: () => void; outcome: ReactNode;
  canAttachPhotos: boolean; onAttachPhotos: () => void;
}) {
  const { t } = useT();
  const total = claimSteps(draft.reason).length;
  return (
    <>
      <Txt variant="caption" dim>{t("returns.claim.step", { n: index + 1, total })}</Txt>
      {step === "outcome" ? outcome : (
        <GlassCard>
          {step === "product" ? (
            <ChipGroup label={t("returns.claim.product")} options={items} value={line}
              text={(i) => `${i.productTitle} · ${i.size}/${i.color}`} onPick={(i) => onChange({ lineId: i.id, qty: 1 })} />
          ) : null}
          {step === "type" ? (
            <ChipGroup label={t("returns.claim.type")} options={KINDS} value={draft.kind}
              text={(k) => t(`returns.kind.${k}`)} onPick={(kind) => onChange({ kind })} />
          ) : null}
          {step === "reason" ? <ReasonStep draft={draft} onChange={onChange} /> : null}
          {step === "photos" ? <PhotosStep count={draft.photoMediaIds.length} canAttach={canAttachPhotos} onAttach={onAttachPhotos} /> : null}
        </GlassCard>
      )}
      {step === "outcome" ? null : (
        <View style={styles.nav}>
          {index > 0 ? <Button label={t("returns.claim.back")} kind="glass" onPress={onBack} /> : null}
          <Button label={t("returns.claim.next")} disabled={!canContinue(step, draft)} onPress={onNext} />
        </View>
      )}
    </>
  );
}

/** Reason chips with the return-shipping payer shown next to each reason (C-56). */
function ReasonStep({ draft, onChange }: { draft: ReturnDraft; onChange: (patch: Partial<ReturnDraft>) => void }) {
  const { t } = useT();
  const payerOf = (r: ReturnReason) => t(`returns.claim.payer.${shippingPayer(r)}`);
  return (
    <>
      <ChipGroup label={t("returns.reasonLabel")} options={RETURN_REASONS} value={draft.reason}
        text={(r) => `${t(`returns.reason.${r}`)} · ${payerOf(r)}`} onPick={(reason) => onChange({ reason })} />
      {draft.reason ? <Txt variant="caption" dim>{t("returns.claim.payerLabel")} · {payerOf(draft.reason)}</Txt> : null}
    </>
  );
}

/** Defect and wrong item cannot continue without photos (C-33). Up to five; uploads run in the host. */
function PhotosStep({ count, canAttach, onAttach }: { count: number; canAttach: boolean; onAttach: () => void }) {
  const { t } = useT();
  return (
    <>
      <Txt variant="title">{t("returns.claim.photosTitle")}</Txt>
      <Txt tone={color.danger}>{t("returns.claim.photosRequired")}</Txt>
      <Txt variant="caption" dim>{`${count}/${MAX_CLAIM_PHOTOS}`}</Txt>
      <Button label={t("returns.photos")} kind="glass" disabled={!canAttach} onPress={onAttach} />
    </>
  );
}

/** Summary card that goes into the claim chat's first message (C-54, C-31). */
export function ClaimSummary({ line, draft, reason }: { line: OrderItem; draft: ReturnDraft; reason: ReturnReason }) {
  const { t } = useT();
  return (
    <GlassCard>
      <Txt variant="caption" dim>{t("returns.claim.summary")}</Txt>
      <Txt>{line.productTitle} · {line.size}/{line.color}</Txt>
      <Txt>{t(`returns.kind.${draft.kind}`)} · {t(`returns.reason.${reason}`)}</Txt>
      <Txt>{t("returns.claim.payerLabel")} · {t(`returns.claim.payer.${shippingPayer(reason)}`)}</Txt>
      <Txt variant="caption" dim>{t("returns.claim.qtyOf", { qty: draft.qty })}</Txt>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  nav: { flexDirection: "row", gap: space.sm, justifyContent: "flex-end" },
});
