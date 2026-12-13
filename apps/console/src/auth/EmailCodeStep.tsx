import { useState, type FormEvent } from "react";
import { ApiError } from "../api/client";
import { emailCodeApi } from "../api/instance";
import { t } from "../i18n/useT";
import { Button, Field, Muted } from "../ui/primitives";
import { TurnstileField } from "./Turnstile";

const CODE_LENGTH = 6;
const TOO_MANY = 429;

/** Stable problem codes to copy; server detail is never shown (it could echo input). */
export function devSignInError(e: unknown): string {
  if (!(e instanceof ApiError)) return t("c.errorGeneric");
  if (e.code === "TURNSTILE_FAILED") return t("devSignIn.turnstileFailed");
  if (e.code === "OTP_INVALID") return t("cn.invalidCode");
  if (e.code === "OTP_LOCKED" || e.status === TOO_MANY) return t("devSignIn.tooMany");
  // One answer for non-staff, unknown, locked and already-enrolled accounts (no enumeration).
  if (e.code === "INVALID_CREDENTIALS") return t("staffEnroll.unavailable");
  return t("c.errorGeneric");
}

/** The grant answers 403 AUTH_FORBIDDEN: the role is set, the user must sign in again with MFA. */
const isGrant = (e: unknown): boolean => e instanceof ApiError && e.status === 403 && e.code === "AUTH_FORBIDDEN";

interface Props {
  email: string;
  onEmail: (v: string) => void;
  /** {@code viaSetupCode}: the developer bootstrap (needs one more setup-code sign-in) rather than staff first-time 2FA. */
  onEnroll: (token: string, viaSetupCode: boolean) => void;
  onGranted: () => void;
  onBack: () => void;
}

/** First-time staff 2FA (and the developer bootstrap): email code, then enrollment. The developer setup code lives only in this component's state and is cleared on submit. */
export function EmailCodeStep(p: Props) {
  const [sent, setSent] = useState(false);
  const [code, setCode] = useState("");
  const [setupCode, setSetupCode] = useState("");
  const [turnstile, setTurnstile] = useState<string | null>(null);
  const [widgetKey, setWidgetKey] = useState(0);
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);

  const run = async (fn: () => Promise<void>) => {
    setBusy(true);
    setError(undefined);
    try {
      await fn();
    } catch (e) {
      if (isGrant(e)) p.onGranted();
      else setError(devSignInError(e));
    } finally {
      setBusy(false);
    }
  };

  const request = (e: FormEvent) => {
    e.preventDefault();
    if (!turnstile) return;
    const token = turnstile;
    setTurnstile(null);
    setWidgetKey((k) => k + 1);
    void run(async () => {
      await emailCodeApi.requestCode(p.email.trim(), token);
      setSent(true);
    });
  };

  const verify = (e: FormEvent) => {
    e.preventDefault();
    const setup = setupCode;
    setSetupCode("");
    void run(async () => {
      const result = await emailCodeApi.verifyCode(p.email.trim(), code.trim(), setup);
      if (result.kind === "enrollment") return p.onEnroll(result.token, setup.trim() !== "");
      // A full customer session is useless here: end it and point to the staff factors.
      await emailCodeApi.logout(result.token).catch(() => undefined);
      setError(t("devSignIn.notStaff"));
    });
  };

  if (!sent) {
    return (
      <form onSubmit={request} className="flex flex-col gap-4">
        <Muted>{t("staffEnroll.intro")}</Muted>
        <Field label={t("cn.email")} type="email" autoComplete="username" required value={p.email} onChange={(e) => p.onEmail(e.target.value)} />
        <TurnstileField key={widgetKey} onToken={setTurnstile} />
        <Button type="submit" disabled={busy || !p.email.trim() || !turnstile}>{t("devSignIn.sendCode")}</Button>
        <Footer error={error} onBack={p.onBack} />
      </form>
    );
  }
  return (
    <form onSubmit={verify} className="flex flex-col gap-4">
      <Muted>{t("devSignIn.codeSent", { email: p.email.trim() })}</Muted>
      <Field label={t("devSignIn.code")} inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={CODE_LENGTH}
        value={code} onChange={(e) => setCode(e.target.value)} />
      <SetupCodeField value={setupCode} onChange={setSetupCode} />
      <Button type="submit" disabled={busy || code.trim().length !== CODE_LENGTH}>{t("cn.verify")}</Button>
      <Footer error={error} onBack={p.onBack} />
    </form>
  );
}

/** Collapsed by default; password input so the value is masked and never autofilled or saved. */
function SetupCodeField({ value, onChange }: { value: string; onChange: (v: string) => void }) {
  const [open, setOpen] = useState(false);
  return (
    <>
      <button type="button" className="self-start text-sm text-dim underline" aria-expanded={open} onClick={() => setOpen((v) => !v)}>
        {t("devSignIn.setupCode")}
      </button>
      {open ? (
        <Field label={t("devSignIn.setupCode")} type="password" autoComplete="off" spellCheck={false}
          value={value} onChange={(e) => onChange(e.target.value)} />
      ) : null}
    </>
  );
}

function Footer({ error, onBack }: { error: string | undefined; onBack: () => void }) {
  return (
    <>
      <Button variant="ghost" onClick={onBack}>{t("cn.backToEmail")}</Button>
      {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
    </>
  );
}
