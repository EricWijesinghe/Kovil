import { useQueryClient } from "@tanstack/react-query";
import QRCode from "qrcode";
import { useEffect, useState, type FormEvent } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { PasskeyRegistrationOptions, RecoveryCodes, TotpSetup } from "../api/types";
import { useSession } from "../auth/useSession";
import { createPasskey } from "../auth/webauthn";
import { Gate } from "../ui/Gate";
import { Button, Field, Muted, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";

export function SecurityScreen() {
  return <Gate min="STAFF">{() => <SecuritySetup />}</Gate>;
}

function SecuritySetup() {
  const me = useSession();
  return (
    <>
      <PageTitle>{t("security.title")}</PageTitle>
      <div className="grid gap-4 xl:grid-cols-2">
        <TotpPanel enrolled={me?.mfaEnrolled ?? false} />
        <PasskeyPanel />
      </div>
    </>
  );
}

/** Enrollment: QR and manual key, first code verifies, then recovery codes are shown once. */
function TotpPanel({ enrolled }: { enrolled: boolean }) {
  const qc = useQueryClient();
  const [setup, setSetup] = useState<TotpSetup | null>(null);
  const [qr, setQr] = useState<string | null>(null);
  const [codes, setCodes] = useState<RecoveryCodes["codes"] | null>(null);
  const [code, setCode] = useState("");
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!setup) return;
    let live = true;
    void QRCode.toDataURL(setup.otpauthUri, { margin: 1, width: 192 }).then((url) => live && setQr(url));
    return () => {
      live = false;
    };
  }, [setup]);

  const run = async (fn: () => Promise<void>) => {
    setBusy(true);
    setError(undefined);
    try {
      await fn();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const start = () =>
    run(async () => {
      setSetup(await api.totpSetup());
      setCode("");
    });

  const confirm = (e: FormEvent) => {
    e.preventDefault();
    void run(async () => {
      setCodes((await api.totpConfirm(code.trim())).codes);
      setSetup(null);
      setQr(null);
      await qc.invalidateQueries({ queryKey: ["me"] });
    });
  };

  return (
    <Panel className="flex flex-col gap-4 p-5">
      <h2 className="text-base font-semibold">{t("security.totp.title")}</h2>
      {codes ? (
        <RecoveryList codes={codes} onDone={() => setCodes(null)} />
      ) : enrolled && !setup ? (
        <Muted>{t("security.totp.enabled")}</Muted>
      ) : setup ? (
        <form onSubmit={confirm} className="flex flex-col gap-4">
          <Muted>{t("security.totp.intro")}</Muted>
          {qr ? <img src={qr} alt={t("security.totp.qrAlt")} width={192} height={192} className="size-48 rounded-xl bg-white p-2" /> : null}
          <p className="text-xs text-dim">
            {t("security.totp.secret")}: <code className="break-all font-mono text-ink">{setup.secret}</code>
          </p>
          <Field label={t("security.totp.code")} inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={6}
            value={code} onChange={(e) => setCode(e.target.value)} />
          <Button type="submit" disabled={busy || code.trim().length !== 6}>{t("security.totp.confirm")}</Button>
        </form>
      ) : (
        <>
          <Muted>{t("security.totp.intro")}</Muted>
          <Button onClick={() => void start()} disabled={busy}>{t("security.totp.start")}</Button>
        </>
      )}
      {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
    </Panel>
  );
}

function RecoveryList({ codes, onDone }: { codes: string[]; onDone: () => void }) {
  return (
    <div className="flex flex-col gap-3">
      <h3 className="text-sm font-semibold">{t("security.recovery.title")}</h3>
      <Muted>{t("security.recovery.intro")}</Muted>
      <ul className="grid grid-cols-2 gap-2 font-mono text-sm text-ink">
        {codes.map((c) => <li key={c} className="rounded-lg border border-hairline px-3 py-2">{c}</li>)}
      </ul>
      <Button onClick={onDone}>{t("security.recovery.done")}</Button>
    </div>
  );
}

/** Registers a discoverable passkey for the signed-in account (WebAuthn, see auth/webauthn.ts). */
function PasskeyPanel() {
  const [done, setDone] = useState(false);
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);

  const register = async () => {
    setBusy(true);
    setError(undefined);
    try {
      const opts: PasskeyRegistrationOptions = await api.passkeyOptions();
      const credential = await createPasskey(opts);
      await api.passkeyRegister(opts.challengeId, credential);
      setDone(true);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Panel className="flex flex-col gap-4 p-5">
      <h2 className="text-base font-semibold">{t("security.passkey.title")}</h2>
      <Muted>{t("security.passkey.intro")}</Muted>
      {done ? <p className="text-sm text-success">{t("security.passkey.done")}</p> : null}
      <Button onClick={() => void register()} disabled={busy}>{t("security.passkey.add")}</Button>
      {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
    </Panel>
  );
}
