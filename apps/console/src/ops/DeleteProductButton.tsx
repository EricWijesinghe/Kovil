import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Button, Failed, Muted, Panel, TextArea } from "../ui/primitives";
import { canSubmitTakedown, PRODUCT_TAKEDOWN_REASONS, TAKEDOWN_MEMO_MAX, type ProductTakedownReason } from "./productDeleteRules";

/** Delete one product with a coded reason. Hidden at once, seller notified by AlimTalk, in-progress orders kept. */
export function DeleteProductButton({ productId }: { productId: string }) {
  const qc = useQueryClient();
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState<ProductTakedownReason | "">("");
  const [memo, setMemo] = useState("");
  const remove = useMutation({
    mutationFn: () => api.takedownProduct(productId, { reason: reason as ProductTakedownReason, memo: memo.trim() || undefined }),
    onSuccess: async () => {
      setOpen(false);
      setReason("");
      setMemo("");
      await qc.invalidateQueries({ queryKey: ["review"] });
      await qc.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });

  if (!open) {
    return (
      <Button variant="danger" onClick={() => setOpen(true)}>
        {t("productDelete.open")}
      </Button>
    );
  }
  return (
    <Panel className="flex flex-col gap-3">
      <h3 className="font-medium">{t("productDelete.title")}</h3>
      <label className="flex flex-col text-sm">
        {t("productDelete.reason")}
        <select aria-label={t("productDelete.reason")} value={reason} onChange={(e) => setReason(e.target.value as ProductTakedownReason | "")} className="rounded bg-black/[0.05] p-2">
          <option value="">—</option>
          {PRODUCT_TAKEDOWN_REASONS.map((r) => <option key={r} value={r}>{t(`productDelete.reasons.${r}`)}</option>)}
        </select>
      </label>
      <TextArea
        label={reason === "OTHER" ? t("productDelete.memoRequired") : t("productDelete.memo")}
        maxLength={TAKEDOWN_MEMO_MAX}
        value={memo}
        onChange={(e) => setMemo(e.target.value)}
      />
      <Muted>{t("productDelete.notice")}</Muted>
      {remove.isError ? <Failed message={errorMessage(remove.error)} retryLabel={t("c.retry")} onRetry={() => remove.reset()} /> : null}
      <div className="flex flex-wrap gap-2">
        <Button variant="ghost" disabled={remove.isPending} onClick={() => setOpen(false)}>{t("productDelete.cancel")}</Button>
        <Button variant="danger" disabled={remove.isPending || !canSubmitTakedown(reason, memo)} onClick={() => remove.mutate()}>
          {t("productDelete.submit")}
        </Button>
      </div>
    </Panel>
  );
}
