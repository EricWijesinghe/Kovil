import { useState, type FormEvent } from "react";
import { useQuery } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { api } from "../api/instance";
import type { TrackingAnomalyType } from "../api/types";
import { Gate } from "../ui/Gate";
import { Button, Field, PageTitle, TabBar } from "../ui/primitives";
import { t } from "../i18n/useT";
import { AnomalyList } from "../orders/AnomalyList";
import { DASH } from "../orders/orderDrawerRules";

const ANOMALY_TYPES: TrackingAnomalyType[] = ["MISSING_ENTRY", "NOT_COLLECTED_48H", "DELIVERED_NO_COLLECTION", "DUPLICATE_TRACKING"];

/** Staff invoice monitor (STAFF+, A-14): four anomaly tabs with counts and a jump to order search. */
export function OrdersScreen() {
  return <Gate min="STAFF">{() => <InvoiceMonitor />}</Gate>;
}

function InvoiceMonitor() {
  const navigate = useNavigate();
  const [tab, setTab] = useState<TrackingAnomalyType>("MISSING_ENTRY");
  const [query, setQuery] = useState("");
  const counts = useQuery({ queryKey: ["order-anomaly-counts"], queryFn: () => api.anomalyCounts() });

  const submit = (e: FormEvent) => {
    e.preventDefault();
    const q = query.trim();
    void navigate({ to: "/orders/search", search: q === "" ? {} : { q } });
  };

  return (
    <>
      <PageTitle>{t("aNav.invoice")}</PageTitle>
      <form className="mb-4 flex flex-wrap items-end gap-3" onSubmit={submit} role="search">
        <div className="min-w-[260px] flex-1">
          <Field label={t("ao.invoice.searchLabel")} placeholder={t("ao.invoice.searchPlaceholder")} value={query} onChange={(e) => setQuery(e.target.value)} />
        </div>
        <Button type="submit">{t("ao.search")}</Button>
      </form>
      <TabBar
        label={t("aNav.invoice")}
        value={tab}
        onChange={setTab}
        items={ANOMALY_TYPES.map((k) => ({ key: k, text: `${t(`ao.tab.${k}`)} ${counts.data ? counts.data[k] : DASH}` }))}
      />
      <AnomalyList type={tab} />
      <p className="mt-4 text-sm text-dim">{t("ao.invoice.footnote")}</p>
    </>
  );
}
