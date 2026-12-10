import { useState } from "react";
import type { SellerVariant } from "../../productApi";
import { changedStock, parseWholeNumber, totalStock } from "../../productRules";
import { useT } from "../../i18n";
import { Button } from "../../ui/Button";

/** Total stock as a button; opens one input per option (size / colour). Only changed options are sent. */
export function StockCell({ variants, onSave }: { readonly variants: readonly SellerVariant[]; readonly onSave: (changed: readonly { readonly id: string; readonly stock: number }[]) => Promise<unknown> }) {
  const { t } = useT();
  const [open, setOpen] = useState(false);
  const [draft, setDraft] = useState<Readonly<Record<string, string>>>({});
  const [error, setError] = useState<"invalid" | "save" | null>(null);
  const [busy, setBusy] = useState(false);

  const openEditor = () => {
    setDraft(Object.fromEntries(variants.map((v) => [v.id, String(v.stock)])));
    setError(null);
    setOpen(true);
  };

  const save = async () => {
    const numbers = Object.fromEntries(Object.entries(draft).map(([id, raw]) => [id, parseWholeNumber(raw)]));
    if (Object.values(numbers).some((n) => n === null)) {
      setError("invalid");
      return;
    }
    const changes = changedStock(variants, numbers as Record<string, number>);
    if (changes.length === 0) {
      setOpen(false);
      return;
    }
    setBusy(true);
    try {
      await onSave(changes);
      setOpen(false);
    } catch {
      setError("save");
    } finally {
      setBusy(false);
    }
  };

  if (!open) {
    return (
      <button type="button" className="rounded px-1 tabular-nums underline decoration-dotted underline-offset-4" onClick={openEditor}>
        {totalStock(variants)}
      </button>
    );
  }

  return (
    <div className="flex min-w-[260px] flex-col gap-2 rounded-lg border border-rule bg-page p-3 text-left">
      {variants.map((v) => (
        <label key={v.id} className="flex items-center justify-between gap-2 text-xs">
          <span>{`${v.size} / ${v.color}`}</span>
          <input
            inputMode="numeric"
            aria-label={`${v.size} ${v.color}`}
            value={draft[v.id] ?? ""}
            onChange={(e) => setDraft({ ...draft, [v.id]: e.target.value })}
            className="h-8 w-20 rounded-md border border-[#dddddd] bg-canvas px-2 text-right text-sm tabular-nums"
          />
        </label>
      ))}
      {error === "invalid" && <small className="text-xs text-[#D92D20]">{t("products.numberInvalid")}</small>}
      {error === "save" && (
        <small role="alert" className="text-xs text-[#D92D20]">
          {t("products.saveError")}
        </small>
      )}
      <div className="flex justify-end gap-2">
        <Button size="sm" variant="outline" onClick={() => setOpen(false)} disabled={busy}>
          {t("common.cancel")}
        </Button>
        <Button size="sm" onClick={() => void save()} disabled={busy}>
          {t("common.save")}
        </Button>
      </div>
    </div>
  );
}
