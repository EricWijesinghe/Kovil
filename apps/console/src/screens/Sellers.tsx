import { Link } from "@tanstack/react-router";
import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import type { KycStatus, SellerStatusFilter } from "../api/types";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, PageTitle, Panel, TabBar } from "../ui/primitives";
import { t } from "../i18n/useT";
import { ApplicationsPane } from "./SellerApplications";

type Tab = "applications" | "active" | "restricted" | "suspended";
const TABS: Tab[] = ["applications", "active", "restricted", "suspended"];
const FILTER: Record<Exclude<Tab, "applications">, SellerStatusFilter> = {
  active: "ACTIVE",
  restricted: "RESTRICTED",
  suspended: "SUSPENDED",
};

const KYC_TONE: Record<KycStatus, "neutral" | "danger" | "trust"> = {
  NONE: "neutral", L1: "trust", PENDING_L2: "trust", L2_APPROVED: "trust", L2_REJECTED: "danger",
};

/** Prototype a-sellers: tabs with counts; 입점 심사 is the split pane, the others list sellers by derived status. */
export function SellersScreen() {
  return (
    <Gate min="STAFF">{() => <SellersView />}</Gate>
  );
}

function SellersView() {
  const [tab, setTab] = useState<Tab>("applications");
  const counts = useQuery({ queryKey: ["seller-counts"], queryFn: () => api.sellerCounts() });
  const countOf = (key: Tab): string => (counts.data ? ` ${counts.data[key].toLocaleString()}` : "");
  return (
    <>
      <PageTitle>{t("o.sellers")}</PageTitle>
      <TabBar
        label={t("o.sellers")}
        value={tab}
        onChange={setTab}
        items={TABS.map((k) => ({ key: k, text: `${t(`sellers.tab.${k}`)}${countOf(k)}` }))}
      />
      {tab === "applications" ? <ApplicationsPane /> : <SellerList key={tab} status={FILTER[tab]} />}
    </>
  );
}

function SellerList({ status }: { status: SellerStatusFilter }) {
  return (
    <>
      <div className="grid grid-cols-[1fr_9rem_9rem_6rem] gap-3 px-3 text-xs text-faint">
        <span>{t("sellers.col.shop")}</span>
        <span>{t("cn.kycTitle")}</span>
        <span>{t("sellers.col.solution")}</span>
        <span className="text-right">{t("sellers.col.status")}</span>
      </div>
      <CursorList
        queryKey={["sellers", status]}
        fetchPage={(cursor) => api.sellers(cursor, status)}
        emptyLabel={t("o.queueEmpty")}
        renderItem={(s) => (
          <Link to="/sellers/$id" params={{ id: s.id }} className="block">
            <Panel className="grid grid-cols-[1fr_9rem_9rem_6rem] items-center gap-3">
              <span className="truncate font-medium">{s.shopName}</span>
              <span>
                <Badge label={t(`cn.kyc.${s.kyc}`)} tone={KYC_TONE[s.kyc]} />
              </span>
              <span className="truncate text-sm text-dim">{s.solutionName ?? t("sellers.solutionNone")}</span>
              <span className="text-right">
                {s.sellerStatus === "ACTIVE" ? null : <Badge label={t(`sellers.status.${s.sellerStatus}`)} tone="danger" />}
              </span>
            </Panel>
          </Link>
        )}
      />
    </>
  );
}
