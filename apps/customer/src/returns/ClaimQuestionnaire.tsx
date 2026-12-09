import { Button, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import type { OrderItem } from "../api/commerceTypes";
import type { ReturnKind, ReturnReason } from "../api/returns";
import { useT } from "../i18n";
import { CLAIM_TYPES, MAX_CLAIM_PHOTOS, canContinue, claimSteps, type ClaimStep, type ReturnDraft } from "./claimSteps";
import { payerText } from "./claimSummary";
import { ChipGroup } from "./ReturnOptions";
import { RETURN_REASONS } from "./policy";

export interface ClaimStepProps {
  items: OrderItem[]; line: OrderItem; draft: ReturnDraft; step: ClaimStep; index: number;
  onChange: (patch: Partial<ReturnDraft>) => void; onBack: () => void; onNext: () => void; onCancel: () => void;
  /** "Something else": opens the seller chat for this order instead of filing a claim. */
  onHelp: () => void;
  /** Host decides whether the resolution step is complete (exchange size, refund account). */
  resolutionReady: boolean;
  /** Shown on the resolution step; the host renders exchange size or refund account. */
  resolution: ReactNode;
  /** Shown on the last step; the host renders summary, quote and submit. */
  outcome: ReactNode;
  canAttachPhotos: boolean; onAttachPhotos: () => void; onRemovePhoto: (index: number) => void;
}

/** One claim questionnaire step (proto c-claim-1..5). The outcome step renders the host's `outcome` content. */
export function ClaimQuestionnaire(props: ClaimStepProps) {
  const { t } = useT();
  const { draft, step, index, onChange, onBack, onNext, onCancel, onHelp, resolutionReady, resolution, outcome } = props;
  const total = claimSteps(draft.reason).length;
  return (
    <>
      <Txt variant="caption" dim>{t("returns.claim.step", { n: index + 1, total })}</Txt>
      {step === "outcome" ? outcome : (
        <GlassCard>
          {step === "product" ? (
            <ChipGroup label={t("returns.claim.product")} options={props.items} value={props.line}
              text={(i) => `${i.productTitle} · ${i.size}/${i.color}`} onPick={(i) => onChange({ lineId: i.id, qty: 1 })} />
          ) : null}
          {step === "type" ? (
            <ChipGroup<ReturnKind | "HELP"> label={t("returns.claim.type")} options={CLAIM_TYPES} value={draft.kind}
              text={(k) => (k === "HELP" ? t("returns.claim.help") : t(`returns.kind.${k}`))}
              onPick={(k) => (k === "HELP" ? onHelp() : onChange({ kind: k }))} />
          ) : null}
          {step === "reason" ? <ReasonStep draft={draft} onChange={onChange} /> : null}
          {step === "photos" ? (
            <PhotosStep draft={draft} canAttach={props.canAttachPhotos} onAttach={props.onAttachPhotos}
              onRemove={props.onRemovePhoto} onNote={(reasonNote) => onChange({ reasonNote })} />
          ) : null}
          {step === "resolution" ? resolution : null}
        </GlassCard>
      )}
      {step === "outcome" ? null : (
        <View style={styles.nav}>
          {index > 0 ? <Button label={t("returns.claim.back")} kind="glass" onPress={onBack} /> : <Button label={t("returns.claim.cancel")} kind="glass" onPress={onCancel} />}
          <Button label={t("returns.claim.next")} disabled={!canContinue(step, draft, resolutionReady)} onPress={onNext} />
        </View>
      )}
    </>
  );
}

/** Reason chips with the return-shipping payer next to each reason; buyer-paid reasons show the amount (C-55, C-56). */
function ReasonStep({ draft, onChange }: { draft: ReturnDraft; onChange: (patch: Partial<ReturnDraft>) => void }) {
  const { t } = useT();
  return (
    <>
      <ChipGroup label={t("returns.reasonLabel")} options={RETURN_REASONS} value={draft.reason}
        text={(r) => `${t(`returns.reason.${r}`)} · ${payerText(r, t)}`} onPick={(reason) => onChange({ reason })} />
      {draft.reason ? <Txt variant="caption" dim>{t("returns.claim.payerLabel")} · {payerText(draft.reason, t)}</Txt> : null}
    </>
  );
}

/** Defect and wrong item cannot continue without photos (C-33). Up to five; removable; optional note (proto c-claim-4). */
function PhotosStep({ draft, canAttach, onAttach, onRemove, onNote }: {
  draft: ReturnDraft; canAttach: boolean; onAttach: () => void; onRemove: (index: number) => void; onNote: (note: string) => void;
}) {
  const { t } = useT();
  const count = draft.photoMediaIds.length;
  return (
    <>
      <Txt variant="title">{t("returns.claim.photosTitle")}</Txt>
      <Txt tone={color.danger}>{t("returns.claim.photosRequired")}</Txt>
      <Txt variant="caption" dim>{`${count} / ${MAX_CLAIM_PHOTOS}`}</Txt>
      {draft.photoMediaIds.map((_, i) => (
        <Button key={i} label={t("returns.claim.removePhoto", { n: i + 1 })} kind="glass" onPress={() => onRemove(i)} />
      ))}
      <Button label={t("returns.photos")} kind="glass" disabled={!canAttach || count >= MAX_CLAIM_PHOTOS} onPress={onAttach} />
      <Field label={t("returns.claim.noteLabel")} value={draft.reasonNote} maxLength={500} onChangeText={onNote} />
    </>
  );
}

/** Summary card shown on the last step; the same facts become the claim chat's first message (C-31). */
export function ClaimSummary({ line, draft, reason }: { line: OrderItem; draft: ReturnDraft; reason: ReturnReason }) {
  const { t } = useT();
  return (
    <GlassCard>
      <Txt variant="caption" dim>{t("returns.claim.summary")}</Txt>
      <Txt>{line.productTitle} · {line.size}/{line.color}</Txt>
      <Txt>{t(`returns.kind.${draft.kind}`)} · {t(`returns.reason.${reason}`)}</Txt>
      <Txt>{t("returns.claim.payerLabel")} · {payerText(reason, t)}</Txt>
      <Txt variant="caption" dim>{t("returns.claim.qtyOf", { qty: draft.qty })}</Txt>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  nav: { flexDirection: "row", gap: space.sm, justifyContent: "flex-end" },
});
