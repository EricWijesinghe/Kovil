import { useState, type ReactNode } from "react";
import { useT } from "../i18n";
import { parseWholeNumber } from "../productRules";
import { Button } from "./Button";

/** Prototype `.ed`: a value that turns into a number input on click. Save runs `onSave`; a rejected save keeps the input open. */
export function InlineNumber({
  value,
  display,
  label,
  onSave,
}: {
  readonly value: number;
  readonly display: ReactNode;
  readonly label: string;
  readonly onSave: (next: number) => Promise<unknown>;
}) {
  const { t } = useT();
  const [draft, setDraft] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [invalid, setInvalid] = useState(false);
  const [failed, setFailed] = useState(false);

  if (draft === null) {
    return (
      <button type="button" aria-label={label} className="rounded px-1 tabular-nums underline decoration-dotted underline-offset-4" onClick={() => setDraft(String(value))}>
        {display}
      </button>
    );
  }

  const save = async () => {
    const next = parseWholeNumber(draft);
    if (next === null) {
      setInvalid(true);
      return;
    }
    setBusy(true);
    setFailed(false);
    try {
      await onSave(next);
      setDraft(null);
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <span className="inline-flex items-center gap-1.5">
      <input
        aria-label={label}
        inputMode="numeric"
        autoFocus
        value={draft}
        onChange={(e) => {
          setInvalid(false);
          setDraft(e.target.value);
        }}
        onKeyDown={(e) => {
          if (e.key === "Enter") void save();
          if (e.key === "Escape") setDraft(null);
        }}
        className={`h-8 w-24 rounded-md border bg-canvas px-2 text-right text-sm tabular-nums ${invalid ? "border-[1.5px] border-[#F04438]" : "border-[#dddddd]"}`}
      />
      <Button size="sm" variant="primary" onClick={() => void save()} disabled={busy}>
        {t("common.save")}
      </Button>
      <Button size="sm" variant="outline" onClick={() => setDraft(null)} disabled={busy}>
        {t("common.cancel")}
      </Button>
      {invalid && <small className="text-xs text-[#D92D20]">{t("products.numberInvalid")}</small>}
      {failed && (
        <small role="alert" className="text-xs text-[#D92D20]">
          {t("products.saveError")}
        </small>
      )}
    </span>
  );
}
