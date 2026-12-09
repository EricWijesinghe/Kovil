import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Button, Failed, Muted, TextArea } from "../ui/primitives";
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

  const close = () => {
    setOpen(false);
    setReason("");
    setMemo("");
    remove.reset();
  };
  const openModal = () => {
    setMemo(t("productDelete.memoExample"));
    setOpen(true);
  };

  if (!open) {
    return (
      <Button variant="danger" onClick={openModal}>
        {t("productDelete.open")}
      </Button>
    );
  }
  return (
    <div role="dialog" aria-modal="true" aria-labelledby={`delete-${productId}`} className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
      <div className="glass flex w-full max-w-md flex-col gap-3 bg-white p-5">
        <h3 id={`delete-${productId}`} className="font-medium">{t("productDelete.title")}</h3>
        <p className="text-sm text-danger">{t("productDelete.warning")}</p>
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
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="ghost" disabled={remove.isPending} onClick={close}>{t("productDelete.cancel")}</Button>
          <Button variant="danger" disabled={remove.isPending || !canSubmitTakedown(reason, memo)} onClick={() => remove.mutate()}>
            {t("productDelete.submit")}
          </Button>
        </div>
      </div>
    </div>
  );
}
