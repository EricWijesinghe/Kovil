import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../../../auth";
import { listImageTranslations, retranslateImage, skipImageTranslation } from "../../../registration/translationApi";
import { anyPending, imageStatusKey, replaceImage, shownTranslation, type ImageStatusKey, type ImageTranslation } from "../../../registration/translationRules";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { StatusDot, type Tone } from "../../../ui/StatusDot";

/** While the worker is still translating, the list refreshes on this interval. */
const PENDING_REFRESH_MS = 3000;

const TONE: Readonly<Record<ImageStatusKey, Tone>> = { done: "green", needsCheck: "amber", skipped: "grey", pending: "grey" };

/** Prototype s-reg-4 `.imgcmp`: one row per image, original left, English right, then 다시 번역 / 번역 안 함. */
export function ImageTranslationList({ productId, imagesKey }: { readonly productId: string; readonly imagesKey: string }) {
  const { t } = useT();
  const { session } = useAuth();
  const queryClient = useQueryClient();
  const key = ["seller", "image-translations", productId, imagesKey] as const;

  const list = useQuery({
    queryKey: key,
    queryFn: () => listImageTranslations(session!, productId),
    enabled: session !== null,
    refetchInterval: (query) => (anyPending(query.state.data ?? []) ? PENDING_REFRESH_MS : false),
  });

  const act = useMutation({
    mutationFn: ({ imageId, action }: { readonly imageId: number; readonly action: "retranslate" | "skip" }) =>
      action === "retranslate" ? retranslateImage(session!, productId, imageId) : skipImageTranslation(session!, productId, imageId),
    onSuccess: (next) => queryClient.setQueryData<readonly ImageTranslation[]>(key, (prev) => replaceImage(prev ?? [], next)),
  });

  if (list.isError) {
    return (
      <div role="alert" className="mb-4 flex items-center gap-3 text-sm text-[#D92D20]">
        {t("registration.images.translationError")}
        <Button variant="outline" size="sm" onClick={() => void list.refetch()}>
          {t("common.retry")}
        </Button>
      </div>
    );
  }
  if (list.data === undefined) return <p className="mb-4 text-sm text-dim">{t("common.loading")}</p>;

  return (
    <div className="mb-4 flex flex-col gap-4">
      {list.data.map((item) => {
        const status = imageStatusKey(item);
        const busy = act.isPending && act.variables?.imageId === item.imageId;
        return (
          <div key={item.imageId} className="grid grid-cols-[1fr_1fr_auto] items-start gap-4 rounded-xl border border-rule bg-canvas p-4">
            <figure className="m-0">
              <figcaption className="mb-1.5 text-xs text-dim">{t("registration.images.original")}</figcaption>
              <img src={item.sourceUrl} alt="" className="aspect-[3/4] w-full rounded object-cover" />
            </figure>
            <figure className="m-0">
              <figcaption className="mb-1.5 flex items-center gap-2 text-xs text-dim">
                {t("registration.images.translated")}
                <StatusDot tone={TONE[status]}>{t(`registration.images.status.${status}`)}</StatusDot>
              </figcaption>
              <img src={shownTranslation(item)} alt="" className="aspect-[3/4] w-full rounded object-cover" />
            </figure>
            <div className="flex flex-col gap-2">
              <Button variant="outline" size="sm" disabled={busy} onClick={() => act.mutate({ imageId: item.imageId, action: "retranslate" })}>
                {t("registration.images.retranslate")}
              </Button>
              <Button variant="outline" size="sm" disabled={busy || item.status === "SKIPPED"} onClick={() => act.mutate({ imageId: item.imageId, action: "skip" })}>
                {t("registration.images.skip")}
              </Button>
            </div>
          </div>
        );
      })}
      {act.isError && (
        <p role="alert" className="text-sm text-[#D92D20]">
          {t("registration.images.actionError")}
        </p>
      )}
    </div>
  );
}
