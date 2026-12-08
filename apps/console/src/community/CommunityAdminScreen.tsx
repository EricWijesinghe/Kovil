import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { createApiClient } from "../api/client";
import { createCommunityAdminApi, type ReportedPost, type SanctionKind, type SeedPost } from "../api/community";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { validateSanction, validateSeed, type SeedError } from "./communityRules";

const communityApi = createCommunityAdminApi(createApiClient(env, navigator.language));
type Tab = "reports" | "seed" | "sanctions";

/** Reports, moderation, sanctions and operator seed posts (A-20, A-21). Reads need STAFF; writes need ADMIN. */
export function CommunityAdminScreen() {
  return <Gate min="STAFF">{() => <CommunityAdmin />}</Gate>;
}

function CommunityAdmin() {
  const [tab, setTab] = useState<Tab>("reports");
  const tabs: Tab[] = ["reports", "seed", "sanctions"];
  return (
    <>
      <PageTitle>{t("community.admin.title")}</PageTitle>
      <div role="tablist" className="mb-4 flex gap-2">
        {tabs.map((k) => (
          <Button key={k} variant={tab === k ? "primary" : "ghost"} role="tab" aria-selected={tab === k} onClick={() => setTab(k)}>
            {t(`community.admin.tabs.${k}`)}
          </Button>
        ))}
      </div>
      {tab === "reports" ? <ReportsPanel /> : null}
      {tab === "seed" ? <SeedPanel /> : null}
      {tab === "sanctions" ? <SanctionPanel /> : null}
    </>
  );
}

function ReportsPanel() {
  const qc = useQueryClient();
  const reports = useQuery({ queryKey: ["community", "reports"], queryFn: () => communityApi.reports() });
  const act = useMutation({
    mutationFn: (args: { id: string; action: "hide" | "restore" | "remove" }) => communityApi[args.action](args.id),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["community"] }),
  });
  return (
    <div className="flex flex-col gap-2">
      {reports.isPending ? <Loading label={t("c.loading")} /> : null}
      {reports.isError ? <Failed message={errorMessage(reports.error)} retryLabel={t("c.retry")} onRetry={() => void reports.refetch()} /> : null}
      {reports.data?.length === 0 ? <Muted>{t("community.admin.reports.empty")}</Muted> : null}
      {(reports.data ?? []).map((p) => (
        <ReportRow key={p.id} post={p} busy={act.isPending} onAct={(action) => act.mutate({ id: p.id, action })} />
      ))}
      {act.isError ? <Failed message={errorMessage(act.error)} retryLabel={t("c.retry")} onRetry={() => act.reset()} /> : null}
    </div>
  );
}

function ReportRow({ post, busy, onAct }: { post: ReportedPost; busy: boolean; onAct: (a: "hide" | "restore" | "remove") => void }) {
  return (
    <Panel className="flex flex-col gap-2 text-sm">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span>{post.excerpt}</span>
        <Badge label={t(`community.admin.status.${post.status}`)} />
      </div>
      <Muted>
        {t("community.admin.reports.meta", { count: String(post.reportCount), author: String(post.authorId) })}
        {post.reasons ? ` · ${post.reasons}` : ""}
      </Muted>
      <Muted>{t("community.admin.reports.reclaimNote")}</Muted>
      <div className="flex flex-wrap gap-2">
        <Gate min="ADMIN">
          {() => (
            <>
              {post.status === "VISIBLE" ? <Button variant="danger" disabled={busy} onClick={() => onAct("hide")}>{t("community.admin.action.hide")}</Button> : null}
              {post.status === "HIDDEN" ? <Button variant="ghost" disabled={busy} onClick={() => onAct("restore")}>{t("community.admin.action.restore")}</Button> : null}
              {post.status !== "DELETED" ? <Button variant="danger" disabled={busy} onClick={() => onAct("remove")}>{t("community.admin.action.delete")}</Button> : null}
            </>
          )}
        </Gate>
      </div>
    </Panel>
  );
}

function SeedPanel() {
  const qc = useQueryClient();
  const seeds = useQuery({ queryKey: ["community", "seeds"], queryFn: () => communityApi.seeds() });
  const pin = useMutation({
    mutationFn: (args: { id: string; pinned: boolean }) => (args.pinned ? communityApi.unpin(args.id) : communityApi.pin(args.id)),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["community", "seeds"] }),
  });
  return (
    <div className="flex flex-col gap-4">
      <Gate min="ADMIN">{() => <SeedForm />}</Gate>
      {seeds.isPending ? <Loading label={t("c.loading")} /> : null}
      {seeds.isError ? <Failed message={errorMessage(seeds.error)} retryLabel={t("c.retry")} onRetry={() => void seeds.refetch()} /> : null}
      {(seeds.data ?? []).map((s: SeedPost) => (
        <Panel key={s.id} className="flex flex-wrap items-center justify-between gap-2 text-sm">
          <span>{s.body}</span>
          <Gate min="ADMIN">
            {() => (
              <Button variant="ghost" disabled={pin.isPending} onClick={() => pin.mutate({ id: s.id, pinned: s.pinned })}>
                {s.pinned ? t("community.admin.seed.unpin") : t("community.admin.seed.pin")}
              </Button>
            )}
          </Gate>
        </Panel>
      ))}
    </div>
  );
}

function SeedForm() {
  const qc = useQueryClient();
  const [kind, setKind] = useState<"OOTD" | "QUESTION">("QUESTION");
  const [body, setBody] = useState("");
  const [photoKey, setPhotoKey] = useState("");
  const [products, setProducts] = useState("");
  const [pinned, setPinned] = useState(false);
  const [error, setError] = useState<SeedError | null>(null);
  const create = useMutation({
    mutationFn: (v: { productIds: string[] }) => communityApi.createSeed({ kind, body: body.trim(), photoKey: photoKey.trim() || null, productIds: v.productIds, pinned }),
    onSuccess: () => {
      setBody("");
      setPhotoKey("");
      setProducts("");
      setPinned(false);
      void qc.invalidateQueries({ queryKey: ["community", "seeds"] });
    },
  });
  const submit = (e: FormEvent) => {
    e.preventDefault();
    const v = validateSeed(kind, body, photoKey, products);
    if (!v.ok) return setError(v.error);
    setError(null);
    create.mutate({ productIds: v.productIds });
  };
  return (
    <form onSubmit={submit} className="flex flex-col gap-2">
      <label className="flex flex-col gap-1.5 text-sm">
        {t("community.admin.seed.kind")}
        <select value={kind} onChange={(e) => setKind(e.target.value as "OOTD" | "QUESTION")} className="glass min-h-11 px-3">
          <option value="QUESTION">{t("community.admin.seed.kindQuestion")}</option>
          <option value="OOTD">{t("community.admin.seed.kindOotd")}</option>
        </select>
      </label>
      <Field label={t("community.admin.seed.body")} value={body} onChange={(e) => setBody(e.target.value)} />
      <Field label={t("community.admin.seed.photo")} value={photoKey} onChange={(e) => setPhotoKey(e.target.value)} />
      <Field label={t("community.admin.seed.products")} value={products} onChange={(e) => setProducts(e.target.value)} />
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" checked={pinned} onChange={(e) => setPinned(e.target.checked)} />
        {t("community.admin.seed.pinNow")}
      </label>
      {error ? <Muted>{t(`community.admin.seed.error.${error}`)}</Muted> : null}
      {create.isError ? <Failed message={errorMessage(create.error)} retryLabel={t("c.retry")} onRetry={() => create.reset()} /> : null}
      <Button type="submit" disabled={create.isPending}>{t("community.admin.seed.post")}</Button>
    </form>
  );
}

function SanctionPanel() {
  const [member, setMember] = useState("");
  const [reason, setReason] = useState("");
  const [kind, setKind] = useState<SanctionKind>("POSTING_RESTRICTION");
  const [error, setError] = useState<"member" | "reason" | null>(null);
  const [target, setTarget] = useState<number | null>(null);
  const qc = useQueryClient();
  const list = useQuery({
    queryKey: ["community", "sanctions", target],
    queryFn: () => communityApi.sanctions(target ?? 0),
    enabled: target !== null,
  });
  const issue = useMutation({
    mutationFn: (v: { userId: number; reason: string }) => communityApi.restrict(v.userId, kind, v.reason),
    onSuccess: () => {
      setReason("");
      void qc.invalidateQueries({ queryKey: ["community", "sanctions"] });
    },
  });
  const lift = useMutation({
    mutationFn: (id: string) => communityApi.lift(id),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["community", "sanctions"] }),
  });
  const submit = (e: FormEvent) => {
    e.preventDefault();
    const v = validateSanction(member, reason);
    if (!v.ok) return setError(v.error);
    setError(null);
    setTarget(v.userId);
    issue.mutate({ userId: v.userId, reason: v.reason });
  };
  return (
    <div className="flex flex-col gap-4">
      <form onSubmit={submit} className="flex flex-col gap-2">
        <Field label={t("community.admin.sanction.member")} inputMode="numeric" value={member} onChange={(e) => setMember(e.target.value)} />
        <label className="flex flex-col gap-1.5 text-sm">
          {t("community.admin.sanction.kind")}
          <select value={kind} onChange={(e) => setKind(e.target.value as SanctionKind)} className="glass min-h-11 px-3">
            <option value="POSTING_RESTRICTION">{t("community.admin.sanction.kindRestriction")}</option>
            <option value="SUSPENSION">{t("community.admin.sanction.kindSuspension")}</option>
          </select>
        </label>
        <Field label={t("community.admin.sanction.reason")} value={reason} onChange={(e) => setReason(e.target.value)} />
        {error ? <Muted>{t(`community.admin.sanction.error.${error}`)}</Muted> : null}
        <Gate min="ADMIN">{() => <Button type="submit" variant="danger" disabled={issue.isPending}>{t("community.admin.sanction.issue")}</Button>}</Gate>
        {issue.isError ? <Failed message={errorMessage(issue.error)} retryLabel={t("c.retry")} onRetry={() => issue.reset()} /> : null}
      </form>
      {list.data?.map((s) => (
        <Panel key={s.id} className="flex flex-wrap items-center justify-between gap-2 text-sm">
          <span>{t(`community.admin.sanction.kind.${s.kind}`)} · {s.reason} · {s.expiresAt ?? t("community.admin.sanction.untilLifted")}</span>
          {s.liftedAt === null ? (
            <Gate min="ADMIN">{() => <Button variant="ghost" disabled={lift.isPending} onClick={() => lift.mutate(s.id)}>{t("community.admin.sanction.lift")}</Button>}</Gate>
          ) : (
            <Badge label={t("community.admin.sanction.lifted")} />
          )}
        </Panel>
      ))}
    </div>
  );
}
