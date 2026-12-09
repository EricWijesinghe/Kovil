import { useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { api } from "../api/instance";
import type { LoginChallenge } from "../api/types";
import { errorMessage } from "../api/errors";
import { LOCALES } from "../i18n";
import { LOCALE, setConsoleLocale, t } from "../i18n/useT";
import { AdminChip } from "../ui/AdminChip";
import { Button, Field, Muted, Panel } from "../ui/primitives";
import { getPasskeyAssertion } from "./webauthn";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";

type Step = { kind: "email" } | { kind: "mfa"; challenge: LoginChallenge; useTotp: boolean };

export function LoginPage() {
  const qc = useQueryClient();
  const [step, setStep] = useState<Step>({ kind: "email" });
  const [email, setEmail] = useState("");
  const [code, setCode] = useState("");
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);
  const [locale, setLocale] = useState(LOCALE);
  const pickLocale = (next: string) => {
    setConsoleLocale(next);
    setLocale(next);
  };

  const run = async (fn: () => Promise<unknown>, failText?: string) => {
    setBusy(true);
    setError(undefined);
    try {
      await fn();
      await qc.invalidateQueries({ queryKey: ["me"] });
    } catch (e) {
      setError(failText ?? errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const submitEmail = (e: FormEvent) => {
    e.preventDefault();
    void run(async () => {
      const challenge = await api.challenge(email.trim());
      setStep({ kind: "mfa", challenge, useTotp: challenge.passkey === null });
    });
  };

  const passkey = (challenge: LoginChallenge) =>
    run(async () => {
      if (!challenge.passkey) throw new Error("PASSKEY_UNAVAILABLE");
      const credential = await getPasskeyAssertion(challenge.passkey);
      await api.passkeyVerify(challenge.challengeId, credential);
    }, t("cn.passkeyFailed"));

  const totp = (challenge: LoginChallenge) =>
    run(() => api.totpVerify(challenge.challengeId, code.trim()), t("cn.invalidCode"));

  return (
    <main className="console-canvas flex min-h-dvh items-center justify-center p-6">
      <div className="w-full max-w-sm">
        <div className="mb-6 flex items-center gap-3">
          <span aria-hidden="true" className="grid size-10 place-items-center rounded-2xl bg-action text-base font-bold text-white">K</span>
          <h1 className="text-xl font-semibold tracking-tight">KOVIL</h1>
          <AdminChip />
        </div>
        <label className="mb-6 flex flex-col gap-1.5 text-sm">
          <span className="font-medium text-ink">{t("cn.language")}</span>
          <select className="glass min-h-11 px-3 text-ink" value={locale} onChange={(e) => pickLocale(e.target.value)}>
            {LOCALES.map((code) => (
              <option key={code} value={code}>{new Intl.DisplayNames([code], { type: "language" }).of(code) ?? code}</option>
            ))}
          </select>
        </label>
        <Panel strong>
          <h2 className="mb-5 text-lg font-semibold">{t("cn.signIn")}</h2>
          {step.kind === "email" ? (
            <form onSubmit={submitEmail} className="flex flex-col gap-4">
              <Field label={t("cn.email")} type="email" autoComplete="username" required placeholder={t("cn.emailPlaceholder")}
                value={email} onChange={(e) => setEmail(e.target.value)} />
              <Button type="submit" disabled={busy || !email.trim()}>{t("cn.next")}</Button>
            </form>
          ) : (
            <MfaStep
              challenge={step.challenge} useTotp={step.useTotp} code={code} busy={busy}
              onCode={setCode} onPasskey={() => void passkey(step.challenge)} onTotp={() => void totp(step.challenge)}
              onToggle={() => setStep({ ...step, useTotp: !step.useTotp })} onBack={() => setStep({ kind: "email" })}
            />
          )}
          {error ? <p role="alert" className="mt-4 text-sm text-danger">{error}</p> : null}
        </Panel>
        <p className="mt-4 text-xs text-dim">{t("cn.mfaHint")}</p>
        <p className="mt-6 text-center text-[11px] text-dim">{COPYRIGHT_NOTICE}</p>
      </div>
    </main>
  );
}

interface MfaProps {
  challenge: LoginChallenge;
  useTotp: boolean;
  code: string;
  busy: boolean;
  onCode: (v: string) => void;
  onPasskey: () => void;
  onTotp: () => void;
  onToggle: () => void;
  onBack: () => void;
}

function MfaStep(p: MfaProps) {
  if (!p.useTotp) {
    return (
      <div className="flex flex-col gap-3">
        <Button onClick={p.onPasskey} disabled={p.busy}>{t("cn.passkey")}</Button>
        {p.challenge.totpAllowed ? <Button variant="ghost" onClick={p.onToggle}>{t("cn.useTotp")}</Button> : null}
        <Button variant="ghost" onClick={p.onBack}>{t("cn.backToEmail")}</Button>
      </div>
    );
  }
  return (
    <form onSubmit={(e) => { e.preventDefault(); p.onTotp(); }} className="flex flex-col gap-4">
      <Muted>{t("cn.useTotp")}</Muted>
      <Field label={t("cn.totp")} inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6}
        value={p.code} onChange={(e) => p.onCode(e.target.value)} />
      <Button type="submit" disabled={p.busy || p.code.length !== 6}>{t("cn.verify")}</Button>
      <Button variant="ghost" onClick={p.onBack}>{t("cn.backToEmail")}</Button>
    </form>
  );
}
