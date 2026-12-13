import { useNavigate } from "@tanstack/react-router";
import { useCallback, useEffect, useRef, useState, type ChangeEvent } from "react";
import { useAuth } from "../../../auth";
import { uploadProductImage } from "../../../registration/mediaApi";
import { imageProblem, MAX_PRODUCT_IMAGES, type ImageProblem } from "../../../registration/mediaRules";
import { useRegistration, type RegDraft } from "../../../registration/RegistrationContext";
import { useSaveDraft } from "../../../registration/useRegSave";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { Panel } from "../../../ui/Panel";
import { ImageTranslationList } from "./ImageTranslationList";
import { RegFooter, RegPage } from "./RegistrationLayout";

interface Tile {
  readonly id: string;
  readonly status: "uploading" | "ready" | "failed";
  readonly url?: string;
  readonly problem?: ImageProblem;
}

type SaveState = "saving" | "saved" | "error";

const readyUrls = (tiles: readonly Tile[]): readonly string[] =>
  tiles.flatMap((tile) => (tile.status === "ready" && tile.url !== undefined ? [tile.url] : []));

/**
 * Prototype s-reg-4: upload the photos, then compare each original with its English translation side by
 * side and retranslate or keep the original. Entering the step saves the draft (create once, PATCH after)
 * because the server translates on save; every change to the photo set saves again.
 */
export function ImagesStep() {
  const { t } = useT();
  const { session } = useAuth();
  const navigate = useNavigate();
  const { draft, update, sync } = useRegistration();
  const { save, ready, schema } = useSaveDraft();
  const [tiles, setTiles] = useState<readonly Tile[]>(() => draft.images.map((url) => ({ id: url, status: "ready", url })));
  const [nextId, setNextId] = useState(0);
  const [saveState, setSaveState] = useState<SaveState>("saving");
  const [savedImages, setSavedImages] = useState<readonly string[] | null>(null);
  // Only the newest queued save may report "saved", so A -> B -> A never looks synced early.
  const seqRef = useRef(0);

  /** Queues a save on the registration-wide queue (it outlives this step, so a quick Prev/Next cannot create twice). */
  const persist = useCallback(
    (snapshot: RegDraft) => {
      const seq = ++seqRef.current;
      sync.current.lastKey = snapshot.images.join("\n");
      setSaveState("saving");
      const run = sync.current.tail.then(async () => {
        try {
          const id = await save({ ...snapshot, productId: sync.current.id ?? snapshot.productId });
          sync.current.id = id;
          if (seq !== seqRef.current) return;
          setSavedImages(snapshot.images);
          setSaveState("saved");
        } catch {
          sync.current.lastKey = null;
          if (seq === seqRef.current) setSaveState("error");
        }
      });
      sync.current.tail = run;
      return run;
    },
    [save, sync],
  );

  const urls = readyUrls(tiles);
  const urlsKey = urls.join("\n");
  const uploading = tiles.some((tile) => tile.status === "uploading");

  // Save on entry and whenever the finished photo set changes (not while an upload is running).
  // Entry always saves, since steps 1-3 may have changed; later identical photo sets are skipped.
  const enteredRef = useRef(false);
  useEffect(() => {
    if (!ready || uploading) return;
    const first = !enteredRef.current;
    enteredRef.current = true;
    if (!first && sync.current.lastKey === urlsKey) return;
    const images = urlsKey === "" ? [] : urlsKey.split("\n");
    update({ images });
    void persist({ ...draft, images });
    // draft is read as of this photo set; later steps save again with their own changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [ready, uploading, urlsKey, persist, update, sync]);

  const patchTile = (id: string, patch: Partial<Tile>) =>
    setTiles((prev) => prev.map((tile) => (tile.id === id ? { ...tile, ...patch } : tile)));

  const onFiles = (e: ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files ?? []).slice(0, MAX_PRODUCT_IMAGES - tiles.length);
    e.target.value = "";
    if (session === null) return;
    files.forEach((file, index) => {
      const id = `new-${nextId + index}`;
      const problem = imageProblem(file);
      if (problem !== null) {
        setTiles((prev) => [...prev, { id, status: "failed", problem }]);
        return;
      }
      setTiles((prev) => [...prev, { id, status: "uploading" }]);
      uploadProductImage(session, file)
        .then((url) => patchTile(id, { status: "ready", url }))
        .catch(() => patchTile(id, { status: "failed" }));
    });
    setNextId((n) => n + files.length);
  };

  const remove = (id: string) => setTiles((prev) => prev.filter((tile) => tile.id !== id));
  const synced = saveState === "saved" && savedImages !== null && savedImages.join("\n") === urlsKey;
  const full = tiles.length >= MAX_PRODUCT_IMAGES;

  return (
    <RegPage step={3}>
      <Panel title={t("registration.images.title")}>
        <p className="mb-3 text-xs text-[#888888]">{t("registration.images.help", { max: MAX_PRODUCT_IMAGES })}</p>
        <div className="grid grid-cols-6 gap-3">
          {tiles.map((tile) => (
            <div key={tile.id} className="rounded-lg border border-rule p-2 text-xs">
              <div className="flex aspect-[3/4] items-center justify-center overflow-hidden rounded bg-[#f2f2f2]">
                {tile.url !== undefined ? <img src={tile.url} alt="" className="size-full object-cover" /> : <span className="text-[#888888]">{t(`registration.images.${tile.status}`)}</span>}
              </div>
              {tile.problem !== undefined && <p className="mt-1 text-[#D92D20]">{t(`registration.images.problem.${tile.problem}`)}</p>}
              {tile.status === "failed" && tile.problem === undefined && <p className="mt-1 text-[#D92D20]">{t("registration.images.failed")}</p>}
              <Button variant="outline" size="sm" className="mt-2 w-full" onClick={() => remove(tile.id)}>
                {t("registration.images.remove")}
              </Button>
            </div>
          ))}
          {!full && (
            <label className="flex aspect-[3/4] cursor-pointer flex-col items-center justify-center rounded-lg border border-dashed border-[#cccccc] text-sm text-[#666666]">
              {t("registration.images.add")}
              <input type="file" accept="image/jpeg,image/png,image/webp" multiple className="sr-only" onChange={onFiles} disabled={session === null} />
            </label>
          )}
        </div>
      </Panel>
      {schema.isError && (
        <div role="alert" className="mb-4 flex items-center gap-3 text-sm text-[#D92D20]">
          {t("registration.attributeError")}
          <Button variant="outline" size="sm" onClick={() => void schema.refetch()}>
            {t("common.retry")}
          </Button>
        </div>
      )}
      {saveState === "error" && (
        <div role="alert" className="mb-4 flex items-center gap-3 text-sm text-[#D92D20]">
          {t("registration.images.saveError")}
          <Button variant="outline" size="sm" onClick={() => void persist({ ...draft, images: urls })}>
            {t("common.retry")}
          </Button>
        </div>
      )}
      {draft.productId !== null && synced && urls.length > 0 && <ImageTranslationList productId={draft.productId} imagesKey={urlsKey} expected={urls.length} />}
      <p className="text-[13px] text-dim">{t("registration.images.reuseNote")}</p>
      <RegFooter onPrev={saveState === "saving" ? undefined : () => void navigate({ to: "/products/new/3" })} onNext={() => void navigate({ to: "/products/new/5" })} nextDisabled={uploading || !synced} />
    </RegPage>
  );
}
