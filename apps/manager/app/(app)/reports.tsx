import { useQuery } from "@tanstack/react-query";
import { useState, type ReactNode } from "react";
import { useT } from "../../src/i18n";
import { qk } from "../../src/queryKeys";
import { groupOpenProductReports, openUserReports } from "../../src/rules/reports";
import { trustApi } from "../../src/services";
import { PostCard, ProductGroup, ReviewReportCard, UserReport } from "../../src/screens/ReportCards";
import { SectionScreen } from "../../src/ui/Gate";
import { Tabs } from "../../src/ui/Kit";
import { Paged, usePaged } from "../../src/ui/Paged";
import { Empty, QueryView } from "../../src/ui/States";

type Tab = "products" | "users" | "reviews" | "posts";

/** A-07 product reports, member reports, review reports and A-20 community reports in one place. */
export default function Reports() {
  const { t } = useT();
  const [tab, setTab] = useState<Tab>("products");
  const trust = useQuery({ queryKey: qk.trustReports, queryFn: trustApi.trustReports });
  const reviews = usePaged(qk.reviewReports, trustApi.reviewReports, tab === "reviews");
  const posts = useQuery({
    queryKey: qk.postReports,
    queryFn: trustApi.communityReports,
    enabled: tab === "posts",
  });
  const tabs = [
    {
      key: "products" as const,
      label: t("reports.products"),
      count: trust.data ? groupOpenProductReports(trust.data).length : undefined,
    },
    {
      key: "users" as const,
      label: t("reports.users"),
      count: trust.data ? openUserReports(trust.data).length : undefined,
    },
    { key: "reviews" as const, label: t("reports.reviews") },
    { key: "posts" as const, label: t("reports.posts") },
  ];
  const refetch = () =>
    void (tab === "reviews" ? reviews.refetch() : tab === "posts" ? posts.refetch() : trust.refetch());
  return (
    <SectionScreen
      section="reports"
      title={t("sec.reports")}
      header={<Tabs tabs={tabs} value={tab} onChange={setTab} />}
      onRefresh={refetch}
    >
      {tab === "products" ? (
        <QueryView q={trust}>
          {(rows) =>
            list(groupOpenProductReports(rows), (g) => <ProductGroup key={g.targetPublicId} g={g} />)
          }
        </QueryView>
      ) : tab === "users" ? (
        <QueryView q={trust}>
          {(rows) => list(openUserReports(rows), (r) => <UserReport key={r.id} r={r} />)}
        </QueryView>
      ) : tab === "reviews" ? (
        <Paged
          q={reviews}
          filter={(r) => r.status === "OPEN"}
          render={(r) => <ReviewReportCard key={r.id} r={r} />}
        />
      ) : (
        <QueryView q={posts}>
          {(rows) =>
            list(
              rows.filter((p) => p.status !== "DELETED"),
              (p) => <PostCard key={p.postId} p={p} />,
            )
          }
        </QueryView>
      )}
    </SectionScreen>
  );
}

const list = <T,>(rows: T[], render: (row: T) => ReactNode) =>
  rows.length === 0 ? <Empty /> : <>{rows.map(render)}</>;
