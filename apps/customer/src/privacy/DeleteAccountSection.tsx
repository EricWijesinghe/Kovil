import { Button, Field, GlassCard, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { useT } from "../i18n";
import { ApiError } from "../api/client";
import {
  issueStepUpToken,
  requestAccountDeletion,
  requestStepUpOtp,
  type DeletionView,
  type StepUpChannel,
} from "./privacyApi";

// Typed phrase is the first gate; the server additionally requires a fresh step-up token (X-Step-Up-Token).
export const DELETE_PHRASE = "DELETE";

type Phase = "idle" | "confirming" | "reauth" | "busy" | "done" | "error" | "conflict";
// "TOTP" means the account has an authenticator enrolled, so no OTP is sent.
type Reauth = { mode: StepUpChannel | "TOTP" };

const CHANNELS: StepUpChannel[] = ["EMAIL", "PHONE"];

/** Sends an OTP to the first channel the account has on file. Falls back to TOTP when none accepts it. */
async function startReauth(token: string): Promise<Reauth> {
  for (const channel of CHANNELS) {
    try {
      await requestStepUpOtp(token, channel);
      return { mode: channel };
    } catch (err: unknown) {
      if (!(err instanceof ApiError && err.status === 400)) throw err;
    }
  }
  return { mode: "TOTP" };
}

/** Explains legal retention, re-verifies the caller, then deletes after the typed phrase. */
export function DeleteAccountSection({ token, onDeleted }: { token: string; onDeleted: () => void }) {
  const { t } = useT();
  const [phase, setPhase] = useState<Phase>("idle");
  const [typed, setTyped] = useState("");
  const [code, setCode] = useState("");
  const [reauth, setReauth] = useState<Reauth | null>(null);
  const [reauthError, setReauthError] = useState(false);
  const [result, setResult] = useState<DeletionView | null>(null);
  const canConfirm = typed.trim() === DELETE_PHRASE && phase !== "busy";
  const canVerify = /^[0-9]{6}$/.test(code) && phase !== "busy";

  const fail = (err: unknown) => {
    if (err instanceof ApiError && err.status === 409) return setPhase("conflict");
    if (err instanceof ApiError && (err.status === 401 || err.status === 412 || err.status === 429)) {
      setReauthError(true);
      return setPhase("reauth");
    }
    setPhase("error");
  };

  const beginReauth = () => {
    setPhase("busy");
    startReauth(token)
      .then((r) => { setReauth(r); setReauthError(false); setPhase("reauth"); })
      .catch(fail);
  };

  const submit = () => {
    if (!reauth) return setPhase("error");
    setReauthError(false);
    setPhase("busy");
    const channel = reauth.mode === "TOTP" ? undefined : reauth.mode;
    issueStepUpToken(token, code, channel)
      .then(({ stepUpToken }) => requestAccountDeletion(token, stepUpToken))
      .then((view) => { setResult(view); setPhase("done"); onDeleted(); })
      .catch(fail);
  };

  if (phase === "done" && result) {
    return (
      <GlassCard>
        <Txt>{t("privacy.delete.done", { date: result.piiPurgeAfter.slice(0, 10) })}</Txt>
      </GlassCard>
    );
  }

  const reset = () => { setTyped(""); setCode(""); setReauth(null); setReauthError(false); setPhase("idle"); };

  return (
    <GlassCard>
      <Txt variant="bodyLg" tone={color.danger}>{t("privacy.delete.title")}</Txt>
      <Txt variant="caption" dim>{t("privacy.delete.explain")}</Txt>
      <Txt variant="caption" dim>{t("privacy.delete.retention")}</Txt>
      {phase === "idle" ? (
        <Button label={t("privacy.delete.start")} kind="danger" onPress={() => setPhase("confirming")} />
      ) : null}
      {phase !== "idle" && phase !== "done" && phase !== "reauth" ? (
        <>
          <Field
            label={t("privacy.delete.typeLabel", { phrase: DELETE_PHRASE })}
            value={typed}
            onChangeText={setTyped}
            autoCapitalize="characters"
            autoCorrect={false}
            accessibilityLabel={t("privacy.delete.typeLabel", { phrase: DELETE_PHRASE })}
          />
          <Button label={t("privacy.delete.confirm")} kind="danger" disabled={!canConfirm} busy={phase === "busy"} onPress={beginReauth} />
          <Button label={t("privacy.delete.cancel")} kind="glass" onPress={reset} />
        </>
      ) : null}
      {phase === "reauth" || (phase === "busy" && reauth) ? (
        <>
          <Txt variant="caption" dim>
            {t(reauth?.mode === "TOTP" ? "privacy.delete.reauthTotp" : "privacy.delete.reauthOtpSent")}
          </Txt>
          <Field
            label={t("privacy.delete.reauthCode")}
            value={code}
            onChangeText={setCode}
            accessibilityLabel={t("privacy.delete.reauthCode")}
          />
          {reauthError ? <Txt variant="caption" tone={color.danger}>{t("privacy.delete.reauthFailed")}</Txt> : null}
          <Button label={t("privacy.delete.reauthSubmit")} kind="danger" disabled={!canVerify} busy={phase === "busy"} onPress={submit} />
          <Button label={t("privacy.delete.cancel")} kind="glass" onPress={reset} />
        </>
      ) : null}
      {phase === "error" ? <Txt variant="caption" tone={color.danger}>{t("privacy.errorGeneric")}</Txt> : null}
      {phase === "conflict" ? <Txt variant="caption" tone={color.danger}>{t("privacy.delete.alreadyDeleted")}</Txt> : null}
    </GlassCard>
  );
}
