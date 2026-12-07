import { Button, Field, GlassCard, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { useT } from "../i18n";
import { ApiError } from "../api/client";
import { requestAccountDeletion, type DeletionView } from "./privacyApi";

// Typed phrase is the re-auth gate. Server /v1/me/privacy/deletion takes no step-up token yet (see docs/wiring/privacy-ui.md).
export const DELETE_PHRASE = "DELETE";

type Phase = "idle" | "confirming" | "busy" | "done" | "error" | "conflict";

/** Explains legal retention, then deletes only after the user types the confirmation phrase. */
export function DeleteAccountSection({ token, onDeleted }: { token: string; onDeleted: () => void }) {
  const { t } = useT();
  const [phase, setPhase] = useState<Phase>("idle");
  const [typed, setTyped] = useState("");
  const [result, setResult] = useState<DeletionView | null>(null);
  const canConfirm = typed.trim() === DELETE_PHRASE && phase !== "busy";

  const submit = () => {
    setPhase("busy");
    requestAccountDeletion(token)
      .then((view) => { setResult(view); setPhase("done"); onDeleted(); })
      .catch((err: unknown) => setPhase(err instanceof ApiError && err.status === 409 ? "conflict" : "error"));
  };

  if (phase === "done" && result) {
    return (
      <GlassCard>
        <Txt>{t("privacy.delete.done", { date: result.piiPurgeAfter.slice(0, 10) })}</Txt>
      </GlassCard>
    );
  }

  return (
    <GlassCard>
      <Txt variant="bodyLg" tone={color.danger}>{t("privacy.delete.title")}</Txt>
      <Txt variant="caption" dim>{t("privacy.delete.explain")}</Txt>
      <Txt variant="caption" dim>{t("privacy.delete.retention")}</Txt>
      {phase === "idle" ? (
        <Button label={t("privacy.delete.start")} kind="danger" onPress={() => setPhase("confirming")} />
      ) : null}
      {phase !== "idle" && phase !== "done" ? (
        <>
          <Field
            label={t("privacy.delete.typeLabel", { phrase: DELETE_PHRASE })}
            value={typed}
            onChangeText={setTyped}
            autoCapitalize="characters"
            autoCorrect={false}
            accessibilityLabel={t("privacy.delete.typeLabel", { phrase: DELETE_PHRASE })}
          />
          <Button label={t("privacy.delete.confirm")} kind="danger" disabled={!canConfirm} busy={phase === "busy"} onPress={submit} />
          <Button label={t("privacy.delete.cancel")} kind="glass" onPress={() => { setTyped(""); setPhase("idle"); }} />
        </>
      ) : null}
      {phase === "error" ? <Txt variant="caption" tone={color.danger}>{t("privacy.errorGeneric")}</Txt> : null}
      {phase === "conflict" ? <Txt variant="caption" tone={color.danger}>{t("privacy.delete.alreadyDeleted")}</Txt> : null}
    </GlassCard>
  );
}
