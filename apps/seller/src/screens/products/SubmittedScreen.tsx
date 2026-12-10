import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "@tanstack/react-router";
import { useAuth } from "../../auth";
import { getSellerProductForResult } from "../../registration/registrationApi";
import { registrationOutcome } from "../../registration/registrationRules";
import { useT } from "../../i18n";
import { Button } from "../../ui/Button";
import { Panel } from "../../ui/Panel";
import { PageFrame } from "../../ui/PageFrame";

/** Prototype s-reg-done. The outcome comes from the server status; no client-side check decides pass or fail. */
export function SubmittedScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const { productId } = useParams({ from: "/shell/products/$productId/submitted" });

  const product = useQuery({
    queryKey: ["seller", "product", productId],
    queryFn: () => getSellerProductForResult(session!, productId),
    enabled: session !== null,
  });

  return (
    <PageFrame title={t("registration.submitted.title")}>
      <Panel>
        {product.isPending && <p className="text-sm text-dim">{t("common.loading")}</p>}
        {product.isError && (
          <div role="alert" className="flex items-center gap-3 text-sm text-red-600">
            {t("registration.submitted.loadError")}
            <Button variant="outline" size="sm" onClick={() => void product.refetch()}>
              {t("common.retry")}
            </Button>
          </div>
        )}
        {product.data !== undefined && (
          <div className="py-6 text-center">
            {registrationOutcome(product.data.status) === "review" ? (
              <>
                <h2 className="text-lg font-bold">{t("registration.submitted.reviewTitle")}</h2>
                <p className="mt-1 text-sm text-dim">{t("registration.submitted.reviewBody", { title: product.data.title })}</p>
              </>
            ) : (
              <>
                <h2 className="text-lg font-bold text-[#D92D20]">{t("registration.submitted.failedTitle")}</h2>
                <p className="mt-1 text-sm text-dim">{t("registration.submitted.statusLine", { status: t(`products.status.${product.data.status}`) })}</p>
                {product.data.reviewNote !== null && <p className="mt-3 text-sm">{product.data.reviewNote}</p>}
              </>
            )}
            <div className="mt-6 flex justify-center">
              <Link to="/products" className="inline-flex h-10 items-center rounded-[10px] border border-[#cccccc] px-4 text-sm font-bold">
                {t("registration.submitted.toList")}
              </Link>
            </div>
          </div>
        )}
      </Panel>
    </PageFrame>
  );
}
