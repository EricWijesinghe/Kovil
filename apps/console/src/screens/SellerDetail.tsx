import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "@tanstack/react-router";
import { opsApi } from "../api/ops";
import { hasPermission } from "../api/permissions";
import { usePermissions } from "../auth/usePermissions";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Failed, Loading, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";
import { KycBlock } from "./SellerApplications";
import { ContactPanel, MetricsPanel } from "./SellerMetricsPanels";
import { SellerSanctionPanel } from "./SellerSanctionPanel";

const SANCTION_KINDS: SellerSanctionKind[] = ["WARN", "SELLING_SUSPENSION", "ACCOUNT_SUSPENSION"];

export function SellerDetailScreen() {
  return (
    <Gate min="STAFF">{() => <SellerDetailBody />}</Gate>
  );
}

function SellerDetailBody() {
  const { id = "" } = useParams({ strict: false });
  const q = useQuery({ queryKey: ["seller-kyc", id], queryFn: () => opsApi.sellerKyc(id), enabled: id !== "" });
  const metrics = useQuery({ queryKey: ["seller-metrics", id], queryFn: () => opsApi.sellerMetrics(id), enabled: id !== "" });
  const perms = usePermissions(true);
  const canSanction = hasPermission(perms.data, "trust:sanction:write");
  if (q.isPending) return <Loading label={t("ops.sellers.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("ops.sellers.retry")} onRetry={() => q.refetch()} />;
  const seller = q.data;
  return (
    <>
      <Link to="/sellers" className="text-sm text-dim hover:text-ink">{t("ops.sellers.back")}</Link>
      <PageTitle>{seller.shopName}</PageTitle>
      <div className="grid gap-4 lg:grid-cols-2">
        <ContactPanel contact={seller.contact} />
        <Panel className="flex flex-col gap-3">
          <KycBlock kyc={seller.kyc} />
        </Panel>
      </div>
      <div className="mt-6">
        <MetricsPanel query={metrics} />
      </div>
      {canSanction ? <div className="mt-6"><SellerSanctionPanel targetUserId={seller.userPublicId} /></div> : null}
    </>
  );
}
