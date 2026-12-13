import { useState } from "react";
import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import type { ReportedPost } from "../api/community";
import { errorMessage } from "../api/errors";
import { hasPermission } from "../api/permissions";
import { usePermissions } from "../auth/usePermissions";
import { Gate } from "../ui/Gate";
import { EmptyState, Failed, Loading, PageTitle, Panel, TabBar } from "../ui/primitives";
import { t } from "../i18n/useT";
import { ReportTable } from "./community/ReportTable";
import { OperatorSeedPanel } from "./community/OperatorSeedPanel";
import { splitByStatus, type CommunityTab } from "./community/communityRules";
import { REPORTS_KEY, communityApi } from "./community/communityApi";

/** Reported and hidden community posts (STAFF). Hide, restore, keep and delete need community:moderate; member sanctions need community:sanction (ADMIN). */
export function CommunityScreen() {
  return (
    <Gate min="STAFF" perm="community:moderate">
      {() => <CommunityView />}
    </Gate>
  );
}

function CommunityView() {
  const perms = usePermissions(true);
  const canSanction = hasPermission(perms.data, "community:sanction");
  const [tab, setTab] = useState<CommunityTab>("reports");
  const q = useQuery({ queryKey: REPORTS_KEY, queryFn: () => communityApi.reports(50) });
  const groups = splitByStatus(q.data ?? []);
  const tabs = [
    { key: "reports" as const, text: `${t("cmod.tab.reports")} (${groups.reports.length})` },
    { key: "hidden" as const, text: `${t("cmod.tab.hidden")} (${groups.hidden.length})` },
    { key: "operator" as const, text: t("cmod.tab.operator") },
  ];
  return (
    <>
      <PageTitle>{t("cmod.title")}</PageTitle>
      <TabBar label={t("cmod.title")} items={tabs} value={tab} onChange={setTab} />
      {tab === "operator" ? (
        <OperatorSeedPanel />
      ) : (
        <CommunityList
          query={q}
          rows={tab === "reports" ? groups.reports : groups.hidden}
          canSanction={canSanction}
        />
      )}
    </>
  );
}

function CommunityList({
  query,
  rows,
  canSanction,
}: {
  query: UseQueryResult<ReportedPost[], Error>;
  rows: ReportedPost[];
  canSanction: boolean;
}) {
  if (query.isPending) return <Loading label={t("c.loading")} />;
  if (query.isError) {
    return (
      <Failed
        message={errorMessage(query.error)}
        retryLabel={t("c.retry")}
        onRetry={() => void query.refetch()}
      />
    );
  }
  if (rows.length === 0) return <EmptyState label={t("cmod.empty")} />;
  return (
    <Panel className="p-0">
      <ReportTable rows={rows} canSanction={canSanction} />
    </Panel>
  );
}
