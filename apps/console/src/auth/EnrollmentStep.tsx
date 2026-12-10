import QRCode from "qrcode";
import { useEffect, useState, type FormEvent } from "react";
import { ApiError } from "../api/client";
import { emailCodeApi } from "../api/instance";
import type { TotpSetup } from "../api/types";
import { t } from "../i18n/useT";
import { Button, Field, Muted } from "../ui/primitives";
import { devSignInError } from "./EmailCodeStep";

const CODE_LENGTH = 6;
const QR_SIZE = 192;

/** The enrollment session is short-lived; 401/403 means it expired or was used for the wrong call. */
const enrollError = (e: unknown): string =>
  e instanceof ApiError && (e.status === 401 || e.status === 403) ? t("devSignIn.enrollExpired") : devSignInError(e);

interface Props {
  /** Enrollment-only bearer, held in memory by the caller; never the staff session. */
  token: string;
  onDone: () => void;
  onCancel: () => void;
}

/** First TOTP enrollment: QR and manual key, 6-digit confirm, recovery codes shown once. */
export function EnrollmentStep({ token, onDone, onCancel }: Props) {
  const [setup, setSetup] = useState<TotpSetup | null>(null);
  const [codes, setCodes] = useState<string[] | null>(null);
  const [code, setCode] = useState("");
  const [error, setError] = useState<string>();
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let live = true;
    emailCodeApi.totpSetup(token).then((s) => live && setSetup(s), (e: unknown) => live && setError(enrollError(e)));
    return () => {
      live = false;
    };
  }, [token]);

  const confirm = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(undefined);
    try {
      setCodes((await emailCodeApi.totpConfirm(token, code.trim())).codes);
      setSetup(null);
    } catch (err) {
      setError(enrollError(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="flex flex-col gap-4">
      <h3 className="text-base font-semibold">{t("devSignIn.enrollTitle")}</h3>
      {codes ? <RecoveryCodesOnce codes={codes} onAck={onDone} /> : null}
      {setup ? (
        <form onSubmit={(e) => void confirm(e)} className="flex flex-col gap-4">
          <Muted>{t("devSignIn.enrollIntro")}</Muted>
          <SetupQr uri={setup.otpauthUri} />
          <p className="text-xs text-dim">
            {t("devSignIn.secret")}: <code className="break-all font-mono text-ink">{setup.secret}</code>
          </p>
          <Field label={t("cn.totp")} inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" maxLength={CODE_LENGTH}
            value={code} onChange={(e) => setCode(e.target.value)} />
          <Button type="submit" disabled={busy || code.trim().length !== CODE_LENGTH}>{t("cn.verify")}</Button>
        </form>
      ) : null}
      {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
      {codes ? null : <Button variant="ghost" onClick={onCancel}>{t("cn.backToEmail")}</Button>}
    </div>
  );
}

function SetupQr({ uri }: { uri: string }) {
  const [src, setSrc] = useState<string | null>(null);
  useEffect(() => {
    let live = true;
    QRCode.toDataURL(uri, { margin: 1, width: QR_SIZE }).then((url) => live && setSrc(url), () => live && setSrc(null));
    return () => {
      live = false;
    };
  }, [uri]);
  if (!src) return null;
  return <img src={src} alt={t("devSignIn.qrAlt")} width={QR_SIZE} height={QR_SIZE} className="size-48 rounded-xl bg-white p-2" />;
}

function RecoveryCodesOnce({ codes, onAck }: { codes: string[]; onAck: () => void }) {
  const [saved, setSaved] = useState(false);
  return (
    <div className="flex flex-col gap-3">
      <Muted>{t("devSignIn.recoveryIntro")}</Muted>
      <ul className="grid grid-cols-2 gap-2 font-mono text-sm text-ink">
        {codes.map((c) => <li key={c} className="rounded-lg border border-hairline px-3 py-2">{c}</li>)}
      </ul>
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" checked={saved} onChange={(e) => setSaved(e.target.checked)} />
        {t("devSignIn.recoverySaved")}
      </label>
      <Button onClick={onAck} disabled={!saved}>{t("cn.next")}</Button>
    </div>
  );
}
