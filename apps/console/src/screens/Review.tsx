import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useParams, Link } from "@tanstack/react-router";
import { useState } from "react";
import { api } from "../api/instance";
import type { ReviewItem } from "../api/types";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, Failed, Loading, Muted, Panel, PageTitle, TextArea } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";
import { CategorySuggestion } from "../ui/CategorySuggestion";
import { DeleteProductButton } from "../ops/DeleteProductButton";
import { localDay } from "../ops/productDeleteRules";
import { ReportedProductsTab } from "../trust/ReportedProductsTab";

type QueueTab = "registered" | "edited" | "reported";
const QUEUE_TABS: QueueTab[] = ["registered", "edited", "reported"];

export function ReviewQueueScreen() {
  const [tab, setTab] = useState<QueueTab>("registered");
  const [day, setDay] = useState(() => localDay(new Date()));
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle>{t("o.reviewQueue")}</PageTitle>
        <div role="tablist" className="mb-4 flex flex-wrap gap-2">
          {QUEUE_TABS.map((key) => (
            <Button key={key} role="tab" aria-selected={tab === key} variant={tab === key ? "primary" : "ghost"} onClick={() => setTab(key)}>
              {t(`review.tab${key === "registered" ? "Registered" : key === "edited" ? "Edited" : "Reported"}`)}
            </Button>
          ))}
        </div>
        {tab === "reported" ? <ReportedProductsTab /> : (
          <>
            <div className="mb-4 flex flex-wrap items-end gap-2">
              <label className="flex flex-col text-sm">
                {t("o.registeredOn")}
                <input type="date" aria-label={t("o.registeredOn")} value={day} onChange={(e) => setDay(e.target.value)} className="rounded bg-black/[0.05] p-2" />
              </label>
              <Button variant="ghost" onClick={() => setDay(localDay(new Date()))}>{t("o.today")}</Button>
            </div>
            <CursorList
              queryKey={["review", "queue", tab, day]}
              fetchPage={(cursor) => api.reviewQueue(cursor, day, tab === "edited")}
              emptyLabel={t(tab === "edited" ? "review.editedEmpty" : "o.noneOnDate")}
              renderItem={(item) => <QueueCard item={item} />}
            />
          </>
        )}
      </>
    )}</Gate>
  );
}

function QueueCard({ item }: { item: ReviewItem }) {
  return (
    <div className="flex flex-col gap-2">
      <Link to="/review/$id" params={{ id: item.id }} className="block">
        <Panel className="flex flex-wrap items-center justify-between gap-2">
          <span className="flex items-center gap-3">
            {item.thumbnailUrl ? <img src={item.thumbnailUrl} alt="" loading="lazy" className="size-12 rounded object-cover" /> : null}
            <span>
              <span className="font-medium">{item.title}</span>{" "}
              <span className="text-sm text-dim">{item.shopName}</span>
              <span className="block text-xs text-dim">
                {item.categoryName ?? ""} · {item.sourceLocale.toUpperCase()}
              </span>
            </span>
          </span>
          <span className="flex items-center gap-3">
            <span className="tabular-nums text-action-text">{formatKrw(item.priceKrw)}</span>
            <Badge label={t(`st.${item.status}`)} />
          </span>
        </Panel>
      </Link>
      <DeleteProductButton productId={item.id} />
    </div>
  );
}

export function ReviewDetailScreen() {
  return <Gate min="STAFF">{() => <ReviewDetail />}</Gate>;
}

function ReviewDetail() {
  const { id = "" } = useParams({ strict: false });
  const qc = useQueryClient();
  const q = useQuery({ queryKey: ["review", id], queryFn: () => api.reviewDetail(id), enabled: id !== "" });
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string>();
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const p = q.data;
  const act = async (fn: () => Promise<void>) => {
    setBusy(true);
    setError(undefined);
    try {
      await fn();
      await qc.invalidateQueries({ queryKey: ["review"] });
      await qc.invalidateQueries({ queryKey: ["dashboard"] });
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };
  return (
    <>
      <PageTitle>{p.title}</PageTitle>
      <div className="grid gap-4 lg:grid-cols-2">
        <div className="flex flex-col gap-3">
          {p.images.map((src) => (
            <img key={src} src={src} alt={p.title} loading="lazy" className="glass aspect-square w-full object-cover" />
          ))}
        </div>
        <Panel strong className="flex flex-col gap-3">
          <Badge label={t(`st.${p.status}`)} />
          <p className="text-2xl tabular-nums text-action-text">{formatKrw(p.priceKrw)}</p>
          <Muted>{p.shopName} · {p.sourceLocale}</Muted>
          <CategorySuggestion productId={p.id} suggestion={p.categorySuggestion} />
          <p className="whitespace-pre-wrap text-ink">{p.description}</p>
          <Muted>{t("cn.reviewChecklist")}</Muted>
          <TextArea label={t("o.rejectReason")} maxLength={1000} value={reason} onChange={(e) => setReason(e.target.value)} />
          {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
          {p.status !== "TAKEN_DOWN" ? <DeleteProductButton productId={p.id} /> : null}
          {p.status === "PENDING_REVIEW" ? (
            <div className="flex flex-wrap gap-2">
              <Button disabled={busy} onClick={() => void act(() => api.approve(p.id, p.updatedAt))}>{t("o.approve")}</Button>
              <Button variant="danger" disabled={busy || !reason.trim()} onClick={() => void act(() => api.reject(p.id, reason.trim()))}>
                {t("o.reject")}
              </Button>
            </div>
          ) : null}
          {reason.trim() === "" && p.status === "PENDING_REVIEW" ? <Muted>{t("cn.rejectRequired")}</Muted> : null}
        </Panel>
      </div>
    </>
  );
}
