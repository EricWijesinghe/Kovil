import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useParams } from "@tanstack/react-router";
import { useState, type FormEvent } from "react";
import { useAuth } from "../../auth";
import { useT } from "../../i18n";
import { cancelProductDiscount, createProductDiscount, getSellerProduct, listProductDiscounts, type PeriodDiscount } from "../../productApi";
import { discountedPriceKrw, discountProblem, localDateTime, parseWholeNumber, shortDate, type DiscountProblem } from "../../productRules";
import { Button } from "../../ui/Button";
import { Field, TextInput } from "../../ui/Field";
import { PageFrame } from "../../ui/PageFrame";
import { Panel } from "../../ui/Panel";

const PROBLEM_KEY: Record<DiscountProblem, string> = {
  percent: "discount.err.percent",
  period: "discount.err.period",
  ended: "discount.err.ended",
};

/** Prototype 기간 할인 dialog as a page. Pre-discount price is fixed by the backend at creation; the preview mirrors its rounding. */
export function DiscountScreen() {
  const { t } = useT();
  const { productId } = useParams({ from: "/shell/products/$productId/discount" });
  const { session } = useAuth();
  const queryClient = useQueryClient();
  const userId = session?.me.id;
  const enabled = session !== null;

  const product = useQuery({ queryKey: ["seller", "product", userId, productId], queryFn: () => getSellerProduct(session!, productId), enabled });
  const discounts = useQuery({ queryKey: ["seller", "discounts", userId, productId], queryFn: () => listProductDiscounts(session!, productId), enabled });

  const [percentText, setPercentText] = useState("");
  const [startText, setStartText] = useState("");
  const [endText, setEndText] = useState("");
  const [problem, setProblem] = useState<DiscountProblem | null>(null);

  const refresh = () => {
    void queryClient.invalidateQueries({ queryKey: ["seller", "discounts", userId, productId] });
    void queryClient.invalidateQueries({ queryKey: ["seller", "products"] });
  };
  const create = useMutation({
    mutationFn: (body: { readonly percent: number; readonly startsAt: string; readonly endsAt: string }) => createProductDiscount(session!, productId, body),
    onSuccess: refresh,
  });
  const cancel = useMutation({ mutationFn: (id: string) => cancelProductDiscount(session!, productId, id), onSuccess: refresh });

  const percent = parseWholeNumber(percentText);
  const price = product.data?.priceKrw;
  const preview = price !== undefined && percent !== null && percent >= 1 && percent <= 90 ? discountedPriceKrw(price, percent) : null;

  const onSubmit = (e: FormEvent) => {
    e.preventDefault();
    const startsAt = localDateTime(startText) ?? new Date(Number.NaN);
    const endsAt = localDateTime(endText) ?? new Date(Number.NaN);
    const found = discountProblem({ percent: percent ?? Number.NaN, startsAt, endsAt, now: new Date() });
    setProblem(found);
    if (found !== null || percent === null) return;
    create.mutate({ percent, startsAt: startsAt.toISOString(), endsAt: endsAt.toISOString() });
  };

  return (
    <PageFrame title={t("discount.title")}>
      {product.isError && (
        <p role="alert" className="mb-3 text-sm text-red-600">
          {t("discount.loadError")}
        </p>
      )}
      {product.data && (
        <p className="mb-3.5 text-[13px] text-dim">
          {product.data.title} · {t("discount.price", { price: product.data.priceKrw.toLocaleString("ko-KR") })}
        </p>
      )}
      <div className="grid grid-cols-[minmax(0,1fr)_minmax(0,1fr)] gap-4">
        <Panel title={t("discount.newTitle")}>
          <form onSubmit={onSubmit} noValidate>
            <Field label={t("discount.percent")} hint={t("discount.percentHint")}>
              <TextInput inputMode="numeric" value={percentText} onChange={(e) => setPercentText(e.target.value)} />
            </Field>
            <Field label={t("discount.startsAt")}>
              <TextInput type="datetime-local" value={startText} onChange={(e) => setStartText(e.target.value)} />
            </Field>
            <Field label={t("discount.endsAt")}>
              <TextInput type="datetime-local" value={endText} onChange={(e) => setEndText(e.target.value)} />
            </Field>
            <div className="mb-3 rounded-lg bg-page p-3 text-sm">
              <div className="flex justify-between">
                <span>{t("discount.prePrice")}</span>
                <span className="tabular-nums">{price === undefined ? "—" : `₩${price.toLocaleString("ko-KR")}`}</span>
              </div>
              <div className="flex justify-between font-bold">
                <span>{t("discount.discountedPrice")}</span>
                <span className="text-[#E5226F] tabular-nums">{preview === null ? "—" : `₩${preview.toLocaleString("ko-KR")}`}</span>
              </div>
            </div>
            {problem !== null && (
              <p role="alert" className="mb-3 text-sm text-[#D92D20]">
                {t(PROBLEM_KEY[problem])}
              </p>
            )}
            {create.isError && (
              <p role="alert" className="mb-3 text-sm text-[#D92D20]">
                {t("discount.saveError")}
              </p>
            )}
            <Button type="submit" variant="pink" size="block" disabled={create.isPending || product.data === undefined}>
              {t("discount.submit")}
            </Button>
          </form>
        </Panel>

        <Panel title={t("discount.listTitle")}>
          {discounts.isError && (
            <p role="alert" className="text-sm text-red-600">
              {t("discount.loadError")}
            </p>
          )}
          {discounts.data?.length === 0 && <p className="text-sm text-dim">{t("discount.empty")}</p>}
          {discounts.data !== undefined && discounts.data.length > 0 && (
            <ul className="flex flex-col gap-2">
              {discounts.data.map((d) => (
                <DiscountItem key={d.id} discount={d} onCancel={() => cancel.mutate(d.id)} busy={cancel.isPending} />
              ))}
            </ul>
          )}
        </Panel>
      </div>
    </PageFrame>
  );
}

function DiscountItem({ discount, onCancel, busy }: { readonly discount: PeriodDiscount; readonly onCancel: () => void; readonly busy: boolean }) {
  const { t } = useT();
  const cancellable = discount.status === "SCHEDULED" || discount.status === "ACTIVE";
  return (
    <li className="flex items-center justify-between gap-3 rounded-lg border border-rule p-3 text-sm">
      <div>
        <div className="font-semibold">
          <span className="text-[#E5226F]">{`${discount.percent}%`}</span> · ₩{discount.discountedPriceKrw.toLocaleString("ko-KR")}
        </div>
        <small className="text-xs text-[#666666]">{`${shortDate(discount.startsAt)} ~ ${shortDate(discount.endsAt)} · ${t(`discount.status.${discount.status}`)}`}</small>
      </div>
      {cancellable && (
        <Button size="sm" variant="outline" onClick={onCancel} disabled={busy}>
          {t("discount.cancel")}
        </Button>
      )}
    </li>
  );
}
