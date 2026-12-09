import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { createApiClient } from "../api/client";
import { createCommunityOpsApi, type OperatorPost } from "../api/community";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, EmptyState, Failed, Loading, Muted, PageTitle, Panel, TextArea, Field } from "../ui/primitives";
import { canPublishSeed, parseProductIds } from "./seedRules";

const api = createCommunityOpsApi(createApiClient(env, navigator.language));
/** Operator posts are written in English; the server machine-translates them for each viewer. */
const SEED_LANG = "en";
const QUERY_KEY = ["seed-posts"];

export function SeedPostsScreen() {
  return <Gate min="ADMIN">{() => <SeedPostsView />}</Gate>;
}

function SeedPostsView() {
  const qc = useQueryClient();
  const [body, setBody] = useState("");
  const [products, setProducts] = useState("");
  const [pinned, setPinned] = useState(false);
  const list = useQuery({ queryKey: QUERY_KEY, queryFn: () => api.list() });
  const refresh = () => qc.invalidateQueries({ queryKey: QUERY_KEY });

  const publish = useMutation({
    mutationFn: () =>
      api.create({ kind: "OOTD", body: body.trim(), lang: SEED_LANG, productIds: parseProductIds(products), pinned }),
    onSuccess: () => {
      setBody("");
      setProducts("");
      setPinned(false);
      void refresh();
    },
  });
  const togglePin = useMutation({
    mutationFn: (post: OperatorPost) => api.setPinned(post.id, !post.pinned),
    onSuccess: () => void refresh(),
  });

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (canPublishSeed(body, parseProductIds(products))) publish.mutate();
  };

  return (
    <>
      <PageTitle>{t("seed.title")}</PageTitle>
      <Panel className="mb-6">
        <form onSubmit={submit} className="flex flex-col gap-3">
          <Field label={t("seed.kind")} value="OOTD" readOnly />
          <TextArea label={t("seed.body")} value={body} onChange={(e) => setBody(e.target.value)} />
          <Muted>{t("seed.translateNote")}</Muted>
          <Field label={t("seed.products")} hint={t("seed.productsHint")} value={products} onChange={(e) => setProducts(e.target.value)} />
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" checked={pinned} onChange={(e) => setPinned(e.target.checked)} />
            {t("seed.pinOnPublish")}
          </label>
          <Button type="submit" className="self-start" disabled={!canPublishSeed(body, parseProductIds(products)) || publish.isPending}>
            {t("seed.publish")}
          </Button>
          {publish.isError ? <Failed message={errorMessage(publish.error)} retryLabel={t("c.retry")} onRetry={() => publish.reset()} /> : null}
        </form>
      </Panel>
      <h2 className="mb-2 font-semibold">{t("seed.listTitle")}</h2>
      {list.isPending ? <Loading label={t("c.loading")} /> : null}
      {list.isError ? <Failed message={errorMessage(list.error)} retryLabel={t("c.retry")} onRetry={() => void list.refetch()} /> : null}
      {list.data && list.data.items.length === 0 ? <EmptyState label={t("seed.empty")} /> : null}
      <ul className="flex flex-col gap-2">
        {(list.data?.items ?? []).map((post) => (
          <li key={post.id}>
            <Panel className="flex items-start justify-between gap-3">
              <div className="flex min-w-0 flex-col gap-1">
                <p className="line-clamp-2 text-sm">{post.body}</p>
                <span className="text-xs text-dim tabular-nums">
                  {post.createdAt.slice(0, 10)} · {t("seed.productCount", { count: post.products.length })}
                </span>
              </div>
              <div className="flex shrink-0 items-center gap-2">
                {post.pinned ? <Badge label={t("seed.pinned")} tone="neutral" /> : null}
                <Button variant="ghost" aria-pressed={post.pinned} disabled={togglePin.isPending} onClick={() => togglePin.mutate(post)}>
                  {post.pinned ? t("seed.unpin") : t("seed.pin")}
                </Button>
              </div>
            </Panel>
          </li>
        ))}
      </ul>
    </>
  );
}
