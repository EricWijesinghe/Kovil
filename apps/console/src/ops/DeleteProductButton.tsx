import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createPortal } from "react-dom";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Button, Failed, Panel, TextArea } from "../ui/primitives";
import { canSubmitTakedown, PRODUCT_TAKEDOWN_REASONS, TAKEDOWN_MEMO_MAX, type ProductTakedownReason } from "./productDeleteRules";

export interface ProductDeleteTarget {
  productId: string;
  /** Shown in the modal subtitle; missing values render as an em dash. */
  title?: string | undefined;
  seller?: string | undefined;
}

/** Delete one product with a coded reason. Hidden at once, seller notified by AlimTalk, in-progress orders kept. */
export function DeleteProductButton({ className = "", ...target }: ProductDeleteTarget & { className?: string }) {
  const [open, setOpen] = useState(false);
  return (
    <>
      <Button variant="danger" className={className} onClick={() => setOpen(true)}>
        {t("productDelete.open")}
      </Button>
      {open ? <ProductDeleteModal {...target} onClose={() => setOpen(false)} /> : null}
    </>
  );
}

/** Prototype a-delete: radio reasons, optional memo, warning box, cancel and red delete. Delete stays disabled until a reason is chosen. */
export function ProductDeleteModal({ productId, title, seller, onClose }: ProductDeleteTarget & { onClose: () => void }) {
  const qc = useQueryClient();
  const [reason, setReason] = useState<ProductTakedownReason | "">("");
  const [memo, setMemo] = useState("");
  const remove = useMutation({
    mutationFn: () => api.takedownProduct(productId, { reason: reason as ProductTakedownReason, memo: memo.trim() || undefined }),
    onSuccess: async () => {
      onClose();
      await qc.invalidateQueries({ queryKey: ["review"] });
      await qc.invalidateQueries({ queryKey: ["dashboard"] });
      await qc.invalidateQueries({ queryKey: ["trust-reports"] });
    },
  });
  const titleId = `delete-${productId}`;
  const subtitle = [title ?? "—", seller ?? "—", productId].join(" · ");
  return createPortal(
    <div role="dialog" aria-modal="true" aria-labelledby={titleId} className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">
      <Panel strong className="flex w-full max-w-md flex-col gap-4 bg-white">
        <div className="flex flex-col gap-1">
          <h3 id={titleId} className="text-lg font-semibold text-danger">{t("productDelete.title")}</h3>
          <p className="text-sm text-dim">{subtitle}</p>
        </div>
        <fieldset className="flex flex-col">
          <legend className="sr-only">{t("productDelete.reason")}</legend>
          {PRODUCT_TAKEDOWN_REASONS.map((r) => (
            <label key={r} className="flex cursor-pointer items-center gap-3 border-b border-black/10 py-2.5 text-sm">
              <input
                type="radio"
                name={`delete-reason-${productId}`}
                value={r}
                checked={reason === r}
                onChange={() => setReason(r)}
                className="size-4 accent-black"
              />
              {t(`productDelete.reasons.${r}`)}
            </label>
          ))}
        </fieldset>
        <TextArea
          label={reason === "OTHER" ? t("productDelete.memoRequired") : t("productDelete.memo")}
          maxLength={TAKEDOWN_MEMO_MAX}
          value={memo}
          onChange={(e) => setMemo(e.target.value)}
        />
        <p className="rounded-lg border border-amber-300 bg-amber-50 p-3 text-sm text-ink">{t("productDelete.warning")}</p>
        {remove.isError ? <Failed message={errorMessage(remove.error)} retryLabel={t("c.retry")} onRetry={() => remove.reset()} /> : null}
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="ghost" disabled={remove.isPending} onClick={onClose}>{t("productDelete.cancel")}</Button>
          <Button variant="danger" disabled={remove.isPending || !canSubmitTakedown(reason, memo)} onClick={() => remove.mutate()}>
            {t("productDelete.submit")}
          </Button>
        </div>
      </Panel>
    </div>,
    document.body,
  );
}
