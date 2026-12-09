import { Button, Field, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { ApiError } from "../api/client";
import { useT } from "../i18n";
import { issueStepUpToken, type StepUpChannel } from "../privacy/privacyApi";
import { startReauth, type Reauth } from "../privacy/reauth";
import { changeMyPhone, type PersonalProfile } from "./accountApi";
import { toE164 } from "./phone";

/**
 * Replaces the login phone. A code goes to the account's current email or phone first; that makes
 * the step-up token, and the server accepts the new number only with it.
 */
export function PhoneChangeCard({ token, onChanged, onCancel }: {
  token: string;
  onChanged: (profile: PersonalProfile) => void;
  onCancel: () => void;
}) {
  const { t } = useT();
  const [input, setInput] = useState("");
  const [code, setCode] = useState("");
  const [reauth, setReauth] = useState<Reauth | null>(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const e164 = toE164(input);

  const sendCode = () => {
    if (!e164) return setMessage(t("account.phone.invalid"));
    setBusy(true);
    setMessage(null);
    startReauth(token)
      .then((r) => setReauth(r))
      .catch(() => setMessage(t("account.phone.error")))
      .finally(() => setBusy(false));
  };

  const confirm = () => {
    if (!e164 || !reauth) return;
    setBusy(true);
    setMessage(null);
    const channel = reauth.mode === "TOTP" ? undefined : (reauth.mode as StepUpChannel);
    issueStepUpToken(token, code, channel)
      .then(({ stepUpToken }) => changeMyPhone(token, stepUpToken, e164))
      .then(onChanged)
      .catch((err: unknown) => setMessage(t(phoneErrorKey(err))))
      .finally(() => setBusy(false));
  };

  return (
    <>
      {reauth === null ? (
        <>
          <Field
            label={t("account.phone.new")}
            value={input}
            keyboardType="phone-pad"
            onChangeText={(v) => { setInput(v); setMessage(null); }}
            accessibilityLabel={t("account.phone.new")}
          />
          <Button label={t("account.phone.sendCode")} onPress={sendCode} disabled={!input.trim()} busy={busy} />
        </>
      ) : (
        <>
          <Txt variant="caption" dim>{t(reauth.mode === "TOTP" ? "privacy.delete.reauthTotp" : "privacy.delete.reauthOtpSent")}</Txt>
          <Field
            label={t("privacy.delete.reauthCode")}
            value={code}
            keyboardType="number-pad"
            onChangeText={(v) => { setCode(v); setMessage(null); }}
            accessibilityLabel={t("privacy.delete.reauthCode")}
          />
          <Button label={t("account.phone.confirm")} onPress={confirm} disabled={!/^[0-9]{6}$/.test(code)} busy={busy} />
        </>
      )}
      {message ? <Txt variant="caption" tone={color.danger}>{message}</Txt> : null}
      <Button label={t("account.phone.cancel")} kind="glass" onPress={onCancel} />
    </>
  );
}

function phoneErrorKey(err: unknown): string {
  if (err instanceof ApiError && err.code === "PHONE_TAKEN") return "account.phone.taken";
  if (err instanceof ApiError && (err.status === 401 || err.status === 412 || err.status === 429)) return "privacy.delete.reauthFailed";
  return "account.phone.error";
}
