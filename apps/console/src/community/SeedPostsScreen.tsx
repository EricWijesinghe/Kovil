import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createSeedPostApi, type SeedPostKind } from "../api/seedPosts";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";
import { isValidSeedBody, parseProductIds, SEED_BODY_MAX } from "./seedRules";

const seedApi = createSeedPostApi(createApiClient(env, navigator.language));
const KINDS: SeedPostKind[] = ["OOTD", "QUESTION"];

export function SeedPostsScreen() {
  return <Gate min="STAFF">{() => <SeedPostsView />}</Gate>;
}

function SeedPostsView() {
  const qc = useQueryClient();
  const [kind, setKind] = useState<SeedPostKind>("OOTD");
  const [body, setBody] = useState("");
  const [products, setProducts] = useState("");
  const [pin, setPin] = useState(true);
  const [notice, setNotice] = useState<string>();
  const parsed = parseProductIds(products);
  const list = useQuery({ queryKey: ["seed-posts"], queryFn: () => seedApi.list() });

  const create = useMutation({
    mutationFn: () => seedApi.create({ kind, body: body.trim(), productIds: parsed ?? [], pinned: pin }),
    onSuccess: async () => {
      setBody("");
      setProducts("");
      setNotice(t("seedPosts.saved"));
      await qc.invalidateQueries({ queryKey: ["seed-posts"] });
    },
  });
  const pinToggle = useMutation({
    mutationFn: (v: { id: string; pinned: boolean }) => seedApi.setPinned(v.id, v.pinned),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["seed-posts"] }),
  });

  const ready = isValidSeedBody(body) && parsed !== null;

  return (
    <>
      <PageTitle>{t("seedPosts.title")}</PageTitle>
      <div className="grid gap-4 md:grid-cols-2">
        <Panel className="flex flex-col gap-3">
          <h2 className="font-semibold">{t("seedPosts.newPost")}</h2>
          <label className="flex flex-col gap-1 text-sm">
            {t("seedPosts.kind")}
            <select className="rounded-lg border border-black/10 p-2" value={kind} onChange={(e) => setKind(e.target.value as SeedPostKind)}>
              {KINDS.map((k) => (
                <option key={k} value={k}>{t(k === "OOTD" ? "seedPosts.kindOotd" : "seedPosts.kindQuestion")}</option>
              ))}
            </select>
          </label>
          <TextArea label={t("seedPosts.body")} maxLength={SEED_BODY_MAX} value={body} onChange={(e) => setBody(e.target.value)} />
          <Field label={t("seedPosts.products")} value={products} onChange={(e) => setProducts(e.target.value)} />
          {products.trim() !== "" && parsed === null ? <Muted>{t("seedPosts.invalidProducts")}</Muted> : null}
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" checked={pin} onChange={(e) => setPin(e.target.checked)} />
            {t("seedPosts.pin")}
          </label>
          {create.isError ? <Failed message={errorMessage(create.error)} retryLabel={t("c.retry")} onRetry={() => create.reset()} /> : null}
          {notice && !create.isPending ? <Muted>{notice}</Muted> : null}
          <div className="flex justify-end">
            <Button disabled={!ready || create.isPending} onClick={() => create.mutate()}>{t("seedPosts.post")}</Button>
          </div>
        </Panel>
        <Panel className="flex flex-col gap-3">
          <h2 className="font-semibold">{t("seedPosts.pinned")}</h2>
          {list.isPending ? <Loading label={t("c.loading")} /> : null}
          {list.isError ? <Failed message={errorMessage(list.error)} retryLabel={t("c.retry")} onRetry={() => void list.refetch()} /> : null}
          {list.data?.length === 0 ? <Muted>{t("seedPosts.empty")}</Muted> : null}
          <ul className="flex flex-col gap-2">
            {(list.data ?? []).map((p) => (
              <li key={p.id} className="flex items-center justify-between gap-2 text-sm">
                <span className="flex items-center gap-2">
                  <Badge label={t("seedPosts.badge")} />
                  <span className="line-clamp-2">{p.body}</span>
                </span>
                <Button variant="ghost" disabled={pinToggle.isPending} onClick={() => pinToggle.mutate({ id: p.id, pinned: !p.pinned })}>
                  {t(p.pinned ? "seedPosts.unpin" : "seedPosts.pinAction")}
                </Button>
              </li>
            ))}
          </ul>
          {pinToggle.isError ? <Failed message={errorMessage(pinToggle.error)} retryLabel={t("c.retry")} onRetry={() => pinToggle.reset()} /> : null}
        </Panel>
      </div>
    </>
  );
}
