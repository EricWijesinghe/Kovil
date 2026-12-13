import { useMutation, useQueryClient } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useAuth } from "../../auth";
import { resumeProductSale, stopProductSale, updateProductPrice, updateProductStock, type SellerProduct } from "../../productApi";
import { useT } from "../../i18n";
import { Button } from "../../ui/Button";
import { InlineNumber } from "../../ui/InlineNumber";
import { StatusDot, type Tone } from "../../ui/StatusDot";
import { shortDate, totalStock } from "../../productRules";
import { canResume } from "../../registration/resumeRules";
import { StockCell } from "./StockCell";

const STATUS_TONE: Partial<Record<SellerProduct["status"], Tone>> = { LIVE: "green", PAUSED: "grey", TAKEN_DOWN: "grey" };

const won = (krw: number): string => `₩${krw.toLocaleString("ko-KR")}`;

/** Prototype `.t` row: price and stock edit in place; sale stop/resume and discount sit at the end. */
export function ProductRow({ product }: { readonly product: SellerProduct }) {
  const { t } = useT();
  const { session } = useAuth();
  const queryClient = useQueryClient();
  const refresh = () => queryClient.invalidateQueries({ queryKey: ["seller", "products"] });
  const requireSession = () => {
    if (session === null) throw new Error("no session");
    return session;
  };

  const price = useMutation({ mutationFn: (next: number) => updateProductPrice(requireSession(), product.id, next), onSuccess: refresh });
  const stock = useMutation({ mutationFn: (changed: Parameters<typeof updateProductStock>[2]) => updateProductStock(requireSession(), product.id, changed), onSuccess: refresh });
  const sale = useMutation({
    mutationFn: () => (product.status === "PAUSED" ? resumeProductSale(requireSession(), product.id) : stopProductSale(requireSession(), product.id)),
    onSuccess: refresh,
  });

  const editable = product.status === "LIVE" || product.status === "PAUSED";

  return (
    <tr className="border-t border-rule align-middle">
      <td className="px-3 py-3">
        <div className="flex items-center gap-3">
          {product.images[0] !== undefined ? (
            <img src={product.images[0]} alt="" className="size-12 rounded-md object-cover" />
          ) : (
            <span className="size-12 rounded-md bg-sky" aria-hidden="true" />
          )}
          <div>
            <div className="font-semibold">{product.title}</div>
            <small className="text-xs text-[#888888]">{product.id.slice(0, 8)}</small>
          </div>
        </div>
      </td>
      <td className="px-3 py-3 text-right whitespace-nowrap">
        {editable ? (
          <InlineNumber label={t("products.colPrice")} value={product.priceKrw} display={won(product.priceKrw)} onSave={(next) => price.mutateAsync(next)} />
        ) : (
          won(product.priceKrw)
        )}
      </td>
      <td className="px-3 py-3 text-xs whitespace-nowrap">
        {product.activeDiscount === null ? (
          "—"
        ) : (
          <span className="font-semibold text-[#E5226F]">{`${product.activeDiscount.percent}% · ~${shortDate(product.activeDiscount.endsAt)}`}</span>
        )}
      </td>
      <td className="px-3 py-3 text-right">
        {editable ? <StockCell variants={product.variants} onSave={(changed) => stock.mutateAsync(changed)} /> : totalStock(product.variants)}
      </td>
      <td className="px-3 py-3 whitespace-nowrap">
        <StatusDot tone={STATUS_TONE[product.status] ?? "default"}>{t(`products.status.${product.status}`)}</StatusDot>
      </td>
      <td className="px-3 py-3 text-right whitespace-nowrap">
        <div className="flex justify-end gap-1.5">
          {editable && (
            <Button size="sm" variant="outline" onClick={() => sale.mutate()} disabled={sale.isPending}>
              {product.status === "PAUSED" ? t("products.resumeSale") : t("products.stopSale")}
            </Button>
          )}
          {editable && (
            <Link to="/products/$productId/discount" params={{ productId: product.id }} className="inline-flex h-8 items-center rounded-[10px] border border-[#cccccc] px-2.5 text-xs font-bold">
              {t("products.discount")}
            </Link>
          )}
          {canResume(product) && (
            <Link to="/products/new/resume/$productId" params={{ productId: product.id }} className="inline-flex h-8 items-center rounded-[10px] border border-[#cccccc] px-2.5 text-xs font-bold">
              {t("products.resumeDraft")}
            </Link>
          )}
        </div>
      </td>
    </tr>
  );
}
