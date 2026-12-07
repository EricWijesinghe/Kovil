import { Failed, Loading, Screen, Txt, color } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useCallback, useState } from "react";
import { useT } from "../../../src/i18n";
import { useAsyncData } from "../../../src/seller/money/useAsyncData";
import { getSellerProduct, submitSellerProduct, type SellerProductRef } from "../../../src/seller/wizard/sellerApi";
import { ProductSubmitWizard, RejectionNotice } from "../../../src/seller/wizard/ProductSubmitWizard";
import { useSession } from "../../../src/session/SessionProvider";

/** New product: the six-step wizard. With ?id=, a rejected product shows its reviewer note and resubmits. */
export default function ProductWizardScreen() {
  const { id } = useLocalSearchParams<{ id?: string }>();
  const { t } = useT();
  return (
    <Screen>
      <Txt variant="title">{t("seller.newProduct")}</Txt>
      {id ? <RejectedProduct id={id} /> : <ProductSubmitWizard />}
    </Screen>
  );
}

/** Loads one of my products. Only REJECTED ones can be resubmitted from here (editing is a wiring gap). */
function RejectedProduct({ id }: { id: string }) {
  const { t } = useT();
  const { token } = useSession();
  const fetcher = useCallback((tok: string) => getSellerProduct(tok, id), [id]);
  const { state, reload } = useAsyncData(fetcher, token);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const resubmit = async () => {
    setBusy(true);
    setFailed(false);
    try {
      await submitSellerProduct(token, id);
      router.replace("/(seller)/products");
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  if (state.status === "loading") return <Loading />;
  if (state.status === "error") return <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={reload} />;
  return <ProductState product={state.data} busy={busy} failed={failed} onResubmit={resubmit} />;
}

function ProductState({ product, busy, failed, onResubmit }: { product: SellerProductRef; busy: boolean; failed: boolean; onResubmit: () => void }) {
  const { t } = useT();
  if (product.status !== "REJECTED") return <Txt dim>{t("seller.product.notRejected")}</Txt>;
  return (
    <>
      <RejectionNotice product={product} busy={busy} onResubmit={onResubmit} />
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.product.error.submitFailed")}</Txt> : null}
    </>
  );
}
