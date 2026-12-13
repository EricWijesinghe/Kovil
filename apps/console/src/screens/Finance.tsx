import { useNavigate, useSearch } from "@tanstack/react-router";
import { useState } from "react";
import { t } from "../i18n/useT";
import { DiscretionaryApprovals } from "../claims/DiscretionaryApprovals";
import { Gate } from "../ui/Gate";
import { PageTitle, Panel } from "../ui/primitives";
import { ExceptionQueuePanel, VirtualAccountPanel } from "./FinancePayments";
import { RefundLookupPanel } from "./RefundTable";
import { claimApi, FinanceTabs, type FinanceTab } from "./FinanceTabs";

export function FinanceScreen() {
  return <Gate min="ADMIN">{() => <FinanceView />}</Gate>;
}

function FinanceView() {
  const navigate = useNavigate();
  // The `?tab=` search param lets the settlement screen land on the discretionary approvals tab.
  const search = useSearch({ strict: false }) as { tab?: string };
  const [tab, setTab] = useState<FinanceTab>(search.tab === "discretionary" ? "discretionary" : "refunds");
  const select = (next: FinanceTab) => {
    if (next === "settlement") void navigate({ to: "/settlement" });
    else setTab(next);
  };
  return (
    <>
      <PageTitle>{t("finance.pageTitle")}</PageTitle>
      <FinanceTabs active={tab} onSelect={select} />
      {tab === "refunds" ? (
        <div className="flex flex-col gap-6">
          <RefundLookupPanel />
          <VirtualAccountPanel />
          <ExceptionQueuePanel />
        </div>
      ) : (
        <DiscretionaryPanel />
      )}
    </>
  );
}

/** A-16 approvals: discretionary refunds CS requested on help-requested claims. */
function DiscretionaryPanel() {
  return (
    <Panel className="flex flex-col gap-3">
      <h2 className="font-medium">{t("finance.discretionary.title")}</h2>
      <DiscretionaryApprovals api={claimApi} />
    </Panel>
  );
}
