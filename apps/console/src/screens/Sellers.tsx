import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { api } from "../api/instance";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { isAboveSoldOutLimit, sellerSortCompare, sellerTabFilter, type SellerSort, type SellerTab } from "../ops/sellerRules";
import type { KycStatus, SellerItem } from "../api/types";

const KYC_TONE: Record<KycStatus, "neutral" | "danger" | "trust"> = {
  NONE: "neutral", L1: "trust", PENDING_L2: "trust", L2_APPROVED: "trust", L2_REJECTED: "danger",
};

export function SellersScreen() {
  const [tab, setTab] = useState<SellerTab>("ALL");
  const [sort, setSort] = useState<SellerSort>("NONE");
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle>{t("o.sellers")}</PageTitle>
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
          <div role="tablist" aria-label={t("ops.sellers.list.tabs")} className="flex gap-2">
            <TabButton active={tab === "ALL"} onClick={() => setTab("ALL")}>{t("ops.sellers.list.all")}</TabButton>
            <TabButton active={tab === "PENDING"} onClick={() => setTab("PENDING")}>{t("ops.sellers.list.pendingReview")}</TabButton>
          </div>
          <label className="flex items-center gap-2 text-sm">
            {t("ops.sellers.list.sortLabel")}
            <select aria-label={t("ops.sellers.list.sortLabel")} value={sort} onChange={(e) => setSort(e.target.value as SellerSort)} className="rounded bg-black/[0.05] p-2">
              <option value="NONE">{t("ops.sellers.list.sortNone")}</option>
              <option value="SOLD_OUT_DESC">{t("ops.sellers.list.sortSoldOut")}</option>
            </select>
          </label>
        </div>
        <CursorList
          queryKey={["sellers"]}
          fetchPage={(cursor) => api.sellers(cursor)}
          emptyLabel={t("o.queueEmpty")}
          filter={sellerTabFilter(tab)}
          sort={sellerSortCompare(sort)}
          renderItem={(s) => <SellerRow seller={s} />}
        />
      </>
    )}</Gate>
  );
}

function TabButton({ active, onClick, children }: { active: boolean; onClick: () => void; children: string }) {
  return (
    <Button variant={active ? "primary" : "ghost"} aria-selected={active} role="tab" onClick={onClick}>
      {children}
    </Button>
  );
}

function SellerRow({ seller: s }: { seller: SellerItem }) {
  const over = isAboveSoldOutLimit(s.soldOutRatePercent);
  return (
    <Link to="/sellers/$id" params={{ id: s.id }} className="block">
      <Panel className="flex flex-wrap items-center justify-between gap-2">
        <span className="font-medium">{s.shopName}</span>
        <span className="flex flex-wrap items-center gap-3 text-sm text-ink">
          <span className={over ? "tabular-nums text-danger" : "tabular-nums"}>
            {t("ops.sellers.list.soldOutRate")}: {s.soldOutRatePercent.toFixed(1)}%
          </span>
          {t("cn.kycTitle")}: <Badge label={t(`cn.kyc.${s.kyc}`)} tone={KYC_TONE[s.kyc]} />
        </span>
      </Panel>
    </Link>
  );
}
