import { useCallback, useState, type FormEvent } from "react";
import { t } from "../i18n/useT";
import { Button, Field, Muted, Panel } from "../ui/primitives";

const CODE_PATTERN = /^\d{6}$/;

interface Pending {
  invalid: boolean;
  settle: (code: string | null) => void;
}

/**
 * Promise-based step-up prompt. Pass `prompt` to withStepUp and render `modal` once in the screen.
 * Resolves with the TOTP code, or null when the user cancels.
 */
export function useStepUp() {
  const [pending, setPending] = useState<Pending | null>(null);
  const prompt = useCallback(
    (invalid: boolean) => new Promise<string | null>((settle) => setPending({ invalid, settle })),
    [],
  );
  const close = (code: string | null) => {
    pending?.settle(code);
    setPending(null);
  };
  const modal = pending ? (
    <StepUpModal invalid={pending.invalid} onSubmit={(code) => close(code)} onCancel={() => close(null)} />
  ) : null;
  return { prompt, modal };
}

export function StepUpModal({
  invalid,
  onSubmit,
  onCancel,
}: {
  invalid: boolean;
  onSubmit: (code: string) => void;
  onCancel: () => void;
}) {
  const [code, setCode] = useState("");
  const ready = CODE_PATTERN.test(code);
  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (ready) onSubmit(code);
  };
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4 backdrop-blur-sm fade-in"
      onKeyDown={(e) => {
        if (e.key === "Escape") onCancel();
      }}
    >
      <form role="dialog" aria-modal="true" aria-labelledby="su-title" onSubmit={submit} className="pop-in w-full max-w-sm">
        <Panel strong className="flex flex-col gap-3">
          <h2 id="su-title" className="text-lg font-semibold">{t("su.title")}</h2>
          <Muted>{t("su.body")}</Muted>
          <Field
            label={t("su.code")}
            inputMode="numeric"
            autoComplete="one-time-code"
            maxLength={6}
            autoFocus
            value={code}
            onChange={(e) => setCode(e.target.value.replace(/\D/g, ""))}
          />
          {invalid ? <p role="alert" className="text-sm text-danger">{t("su.invalid")}</p> : null}
          <div className="flex justify-end gap-2">
            <Button variant="ghost" onClick={onCancel}>{t("su.cancel")}</Button>
            <Button type="submit" disabled={!ready}>{t("su.submit")}</Button>
          </div>
        </Panel>
      </form>
    </div>
  );
}
