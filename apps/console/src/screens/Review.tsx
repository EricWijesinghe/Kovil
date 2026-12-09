import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useParams, Link } from "@tanstack/react-router";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, Failed, Loading, Muted, Panel, PageTitle, TextArea } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";
import { CategorySuggestion } from "../ui/CategorySuggestion";
import { DeleteProductButton } from "../ops/DeleteProductButton";
import { isOnDay, localDay } from "../ops/productDeleteRules";

export function ReviewQueueScreen() {
  const [day, setDay] = useState(() => localDay(new Date()));
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle>{t("o.reviewQueue")}</PageTitle>
        <div className="mb-4 flex flex-wrap items-end gap-2">
          <label className="flex flex-col text-sm">
            {t("o.registeredOn")}
            <input type="date" aria-label={t("o.registeredOn")} value={day} onChange={(e) => setDay(e.target.value)} className="rounded bg-black/[0.05] p-2" />
          </label>
          <Button variant="ghost" onClick={() => setDay(localDay(new Date()))}>{t("o.today")}</Button>
        </div>
        <CursorList
          queryKey={["review"]}
          fetchPage={(cursor) => api.reviewQueue(cursor)}
          emptyLabel={t("o.noneOnDate")}
          filter={(item) => isOnDay(item.submittedAt, day)}
          renderItem={(item) => (
            <div className="flex flex-col gap-2">
              <Link to="/review/$id" params={{ id: item.id }} className="block">
                <Panel className="flex flex-col gap-2">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-sm text-dim">{item.shopName}</span>
                    <span className="flex items-center gap-3">
                      <span className="tabular-nums text-action-text">{formatKrw(item.priceKrw)}</span>
                      <Badge label={t(`st.${item.status}`)} />
                    </span>
                  </div>
                  <dl className="grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-sm">
                    <dt className="text-dim">{t("o.originalName")}</dt>
                    <dd className="font-medium">{item.originalTitle}</dd>
                    <dt className="text-dim">{t("o.translatedName")}</dt>
                    <dd className="font-medium">{item.translatedTitle ?? "—"}</dd>
                    <dt className="text-dim">{t("o.sizeConversion")}</dt>
                    <dd className="tabular-nums">{item.sizeConversion || "—"}</dd>
                  </dl>
                </Panel>
              </Link>
              <DeleteProductButton productId={item.id} />
            </div>
          )}
        />
      </>
    )}</Gate>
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
      await qc.invalidateQueries({ queryKey: ["kpis"] });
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
