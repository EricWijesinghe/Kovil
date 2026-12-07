import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { CategorySuggestion as Suggestion } from "../api/types";
import { t } from "../i18n/useT";
import { Button, Muted } from "./primitives";

/** Below this, staff should check the category before accepting (matches backend AUTO_ACCEPT). */
const LOW_CONFIDENCE = 0.6;

/** F17-03 suggestion on the review screen. Accepting it sets the product category (staff override). */
export function CategorySuggestion({ productId, suggestion }: { productId: string; suggestion: Suggestion | null }) {
  const qc = useQueryClient();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string>();
  if (!suggestion) return <Muted>{t("cat.none")}</Muted>;
  const accept = async () => {
    setBusy(true);
    setError(undefined);
    try {
      await api.overrideCategory(productId, suggestion.categoryId);
      await qc.invalidateQueries({ queryKey: ["review"] });
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };
  return (
    <div className="flex flex-col gap-2">
      <Muted>{t("cat.suggestion")}</Muted>
      <p className="font-medium">{suggestion.categoryName}</p>
      <Muted>
        {t("cat.confidence", { value: `${Math.round(suggestion.confidence * 100)}%` })} · {t(`cat.source.${suggestion.source}`)}
      </Muted>
      {suggestion.confidence < LOW_CONFIDENCE ? <Muted>{t("cat.lowConfidence")}</Muted> : null}
      {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
      <div>
        <Button disabled={busy} onClick={() => void accept()}>{t("cat.accept")}</Button>
      </div>
    </div>
  );
}
