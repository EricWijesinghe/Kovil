import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createMediaApi, MEDIA_STATUSES, type MediaItem, type MediaStatus } from "../api/media";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Loading, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";
import { canApproveMedia, canDecideMedia, hasText } from "../trust/trustRules";

const mediaApi = createMediaApi(createApiClient(env, navigator.language));

export function MediaModerationScreen() {
  return <Gate min="STAFF">{() => <MediaModerationView />}</Gate>;
}

function MediaModerationView() {
  const [status, setStatus] = useState<MediaStatus>("PENDING");
  const [selected, setSelected] = useState<string | null>(null);
  const queue = useQuery({ queryKey: ["media-queue", status], queryFn: () => mediaApi.queue(status) });

  return (
    <>
      <PageTitle>{t("media.title")}</PageTitle>
      <label className="mb-4 flex flex-col text-sm">
        {t("media.filterStatus")}
        <select aria-label={t("media.filterStatus")} value={status} onChange={(e) => setStatus(e.target.value as MediaStatus)} className="rounded bg-black/[0.05] p-2">
          {MEDIA_STATUSES.map((s) => <option key={s} value={s}>{t(`media.status.${s}`)}</option>)}
        </select>
      </label>
      {queue.isPending ? <Loading label={t("c.loading")} /> : null}
      {queue.isError ? <Failed message={errorMessage(queue.error)} retryLabel={t("c.retry")} onRetry={() => void queue.refetch()} /> : null}
      {queue.data?.length === 0 ? <Muted>{t("media.empty")}</Muted> : null}
      <ul className="flex flex-col gap-2">
        {(queue.data ?? []).map((m) => (
          <li key={m.id}>
            <Button variant="ghost" className="flex w-full items-center justify-between gap-3" aria-pressed={selected === m.id} onClick={() => setSelected(m.id)}>
              <span className="tabular-nums">{m.id.slice(0, 8)} · {t("media.listing", { id: m.listingId.slice(0, 8) })}</span>
              <span className="shrink-0 leading-none"><Badge label={t(`media.status.${m.status}`)} /></span>
            </Button>
          </li>
        ))}
      </ul>
      {selected ? <MediaDetail key={selected} id={selected} /> : null}
    </>
  );
}

function MediaDetail({ id }: { id: string }) {
  const item = useQuery({ queryKey: ["media-item", id], queryFn: () => mediaApi.item(id) });
  if (item.isPending) return <Loading label={t("c.loading")} />;
  if (item.isError) return <Failed message={errorMessage(item.error)} retryLabel={t("c.retry")} onRetry={() => void item.refetch()} />;
  return <MediaDecisionPanel item={item.data} />;
}

function MediaDecisionPanel({ item }: { item: MediaItem }) {
  const [reason, setReason] = useState("");
  const qc = useQueryClient();
  const decide = useMutation({
    mutationFn: (decision: "APPROVE" | "REJECT") => mediaApi.decide(item.id, decision, reason.trim()),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["media-queue"] }),
  });
  const open = canDecideMedia(item.status);

  return (
    <Panel className="mt-6 flex flex-col gap-4">
      <h2 className="font-semibold">{t("media.detail", { id: item.id.slice(0, 8) })}</h2>
      <ul className="flex flex-wrap gap-3">
        {item.variants.map((v) => (
          <li key={v.name} className="flex flex-col gap-1 text-xs">
            <img src={v.url} alt={t("media.variantAlt", { name: v.name })} loading="lazy" className="max-h-64 rounded-xl" />
            <span className="tabular-nums">{v.name} · {v.width}×{v.height}</span>
            {v.exifStripped ? null : <Badge label={t("media.exifPresent")} tone="danger" />}
          </li>
        ))}
      </ul>
      {item.variants.length === 0 ? <Muted>{t("media.noVariants")}</Muted> : null}
      {open ? (
        <>
          <TextArea label={t("media.reason")} value={reason} onChange={(e) => setReason(e.target.value)} />
          <div className="flex gap-2">
            <Button disabled={decide.isPending || !canApproveMedia(item)} onClick={() => decide.mutate("APPROVE")}>
              {t("media.approve")}
            </Button>
            <Button variant="danger" disabled={decide.isPending || !hasText(reason)} onClick={() => decide.mutate("REJECT")}>
              {t("media.reject")}
            </Button>
          </div>
        </>
      ) : null}
      {decide.isError ? <Failed message={errorMessage(decide.error)} retryLabel={t("c.retry")} onRetry={() => decide.reset()} /> : null}
    </Panel>
  );
}
