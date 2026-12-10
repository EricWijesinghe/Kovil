import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { communityApi } from "./communityApi";
import type { OperatorPostDraft } from "../../api/community";
import { errorMessage } from "../../api/errors";
import { Button, Field, Muted, Panel, TextArea } from "../../ui/primitives";
import { t } from "../../i18n/useT";
import { canPublishSeed, parseProductIds } from "./communityRules";
import { readSeedPhoto, uploadSeedPhoto, type SeedPhoto } from "./seedPhoto";
import { client } from "../../api/instance";

export const PINNED_KEY = ["community-operator-pinned"];

/** A-21: Kovil operator posts that seed an empty community. Left writes, right lists the pinned ones. */
export function OperatorSeedPanel() {
  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <SeedForm />
      <PinnedPanel />
    </div>
  );
}

function SeedForm() {
  const qc = useQueryClient();
  const [kind, setKind] = useState<OperatorPostDraft["kind"]>("OOTD");
  const [body, setBody] = useState("");
  const [productText, setProductText] = useState("");
  const [pinned, setPinned] = useState(true);
  const [photo, setPhoto] = useState<SeedPhoto | null>(null);
  const productIds = parseProductIds(productText);
  const upload = useMutation({
    mutationFn: (file: File) => uploadSeedPhoto(client, file),
    onSuccess: setPhoto,
  });
  const recheck = useMutation({
    mutationFn: (id: string) => readSeedPhoto(client, id),
    onSuccess: setPhoto,
  });
  const publish = useMutation({
    mutationFn: (draft: OperatorPostDraft) => communityApi.createOperatorPost(draft),
    onSuccess: () => {
      setBody("");
      setProductText("");
      setPhoto(null);
      void qc.invalidateQueries({ queryKey: PINNED_KEY });
    },
  });
  const photoApproved = photo?.moderationStatus === "APPROVED";
  const canPublish = canPublishSeed({ kind, body, productIds, photoApproved }) && !publish.isPending;
  return (
    <Panel className="flex flex-col gap-3">
      <p className="font-medium text-ink">{t("cmod.seed.newPost")}</p>
      <label className="flex flex-col gap-1 text-sm text-ink">
        {t("cmod.seed.kind")}
        <select
          value={kind}
          onChange={(e) => setKind(e.target.value as OperatorPostDraft["kind"])}
          className="rounded-lg border border-hairline bg-canvas px-3 py-2"
        >
          <option value="OOTD">{t("cmod.kind.OOTD")}</option>
          <option value="QUESTION">{t("cmod.kind.QUESTION")}</option>
        </select>
      </label>
      <label className="flex flex-col gap-1 text-sm text-ink">
        {t("cmod.seed.photo")}
        <input
          type="file"
          accept="image/*"
          disabled={upload.isPending}
          onChange={(e) => {
            const file = e.target.files?.[0];
            if (file) upload.mutate(file);
          }}
          className="text-sm text-ink"
        />
      </label>
      <Muted>{t("cmod.seed.photoHint")}</Muted>
      {upload.isPending ? <Muted>{t("cmod.seed.photoUploading")}</Muted> : null}
      {photo ? <Muted>{photoStatusLabel(photo)}</Muted> : null}
      {photo ? (
        <div className="flex justify-end">
          <Button variant="ghost" className="h-8 px-3 text-xs" disabled={recheck.isPending} onClick={() => recheck.mutate(photo.id)}>
            {t("cmod.seed.photoCheck")}
          </Button>
        </div>
      ) : null}
      {upload.isError ? (
        <p role="alert" className="text-sm text-danger">
          {errorMessage(upload.error)}
        </p>
      ) : null}
      <TextArea label={t("cmod.seed.body")} rows={4} value={body} onChange={(e) => setBody(e.target.value)} />
      <Field
        label={t("cmod.seed.products")}
        hint={productIds === null ? t("cmod.seed.productsInvalid") : t("cmod.seed.productsHint")}
        value={productText}
        onChange={(e) => setProductText(e.target.value)}
      />
      <label className="flex items-center gap-2 text-sm text-ink">
        <input type="checkbox" checked={pinned} onChange={(e) => setPinned(e.target.checked)} />
        {t("cmod.seed.pin")}
      </label>
      {publish.isError ? (
        <p role="alert" className="text-sm text-danger">
          {errorMessage(publish.error)}
        </p>
      ) : null}
      <div className="flex justify-start">
        <Button
          disabled={!canPublish}
          onClick={() =>
            productIds && publish.mutate({ kind, body: body.trim(), productIds, photoMediaId: photo?.id ?? null, pinned })
          }
        >
          {t("cmod.seed.publish")}
        </Button>
      </div>
    </Panel>
  );
}

/** Upload state in words: the owner must wait for a moderator before the photo can be published. */
function photoStatusLabel(photo: SeedPhoto): string {
  if (photo.status === "REJECTED" || photo.moderationStatus === "REJECTED") return t("cmod.seed.photoRejected");
  if (photo.moderationStatus === "APPROVED") return t("cmod.seed.photoApproved");
  return t("cmod.seed.photoPending");
}

function PinnedPanel() {
  const qc = useQueryClient();
  const q = useQuery({ queryKey: PINNED_KEY, queryFn: () => communityApi.pinnedOperatorPosts() });
  const unpin = useMutation({
    mutationFn: (postId: string) => communityApi.unpinOperatorPost(postId),
    onSuccess: () => qc.invalidateQueries({ queryKey: PINNED_KEY }),
  });
  return (
    <Panel className="flex flex-col gap-3">
      <p className="font-medium text-ink">{t("cmod.seed.pinnedTitle")}</p>
      {unpin.isError ? (
        <p role="alert" className="text-sm text-danger">
          {errorMessage(unpin.error)}
        </p>
      ) : null}
      {q.isError ? (
        <p role="alert" className="text-sm text-danger">
          {errorMessage(q.error)}
        </p>
      ) : null}
      {q.data && q.data.length === 0 ? <Muted>{t("cmod.seed.pinnedEmpty")}</Muted> : null}
      <table className="w-full text-sm">
        <thead className="text-left text-dim">
          <tr>
            <th className="py-2 font-medium">{t("cmod.seed.colBody")}</th>
            <th className="py-2 font-medium">{t("cmod.seed.colLikes")}</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {q.data?.map((post) => (
            <tr key={post.postId} className="border-t border-hairline">
              <td className="max-w-xs truncate py-2.5 text-ink">{post.body}</td>
              <td className="py-2.5 tabular-nums text-ink">{post.likeCount.toLocaleString()}</td>
              <td className="py-2.5 text-right">
                <Button
                  variant="ghost"
                  className="h-8 px-3 text-xs"
                  disabled={unpin.isPending}
                  onClick={() => unpin.mutate(post.postId)}
                >
                  {t("cmod.seed.unpin")}
                </Button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </Panel>
  );
}
