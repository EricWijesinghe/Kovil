import { useNavigate } from "@tanstack/react-router";
import { useState, type ChangeEvent } from "react";
import { useAuth } from "../../../auth";
import { uploadProductImage } from "../../../registration/mediaApi";
import { imageProblem, MAX_PRODUCT_IMAGES, type ImageProblem } from "../../../registration/mediaRules";
import { useRegistration } from "../../../registration/RegistrationContext";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { Panel } from "../../../ui/Panel";
import { RegFooter, RegPage } from "./RegistrationLayout";

interface Tile {
  readonly id: string;
  readonly status: "uploading" | "ready" | "failed";
  readonly url?: string;
  readonly problem?: ImageProblem;
}

/** Prototype s-reg-4. Upload runs per file; only READY images go onto the draft. Translated image text is not returned before save, so only the original is shown. */
export function ImagesStep() {
  const { t } = useT();
  const { session } = useAuth();
  const navigate = useNavigate();
  const { draft, update } = useRegistration();
  const [tiles, setTiles] = useState<readonly Tile[]>(() => draft.images.map((url) => ({ id: url, status: "ready", url })));
  const [nextId, setNextId] = useState(0);

  const busy = tiles.some((tile) => tile.status === "uploading");
  const full = tiles.length >= MAX_PRODUCT_IMAGES;

  const patchTile = (id: string, patch: Partial<Tile>) =>
    setTiles((prev) => prev.map((tile) => (tile.id === id ? { ...tile, ...patch } : tile)));

  const startUpload = (file: File, id: string) => {
    uploadProductImage(session!, file)
      .then((url) => patchTile(id, { status: "ready", url }))
      .catch(() => patchTile(id, { status: "failed" }));
  };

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
      startUpload(file, id);
    });
    setNextId((n) => n + files.length);
  };

  const remove = (id: string) => setTiles((prev) => prev.filter((tile) => tile.id !== id));

  const next = () => {
    if (busy) return;
    update({ images: tiles.flatMap((tile) => (tile.status === "ready" && tile.url !== undefined ? [tile.url] : [])) });
    void navigate({ to: "/products/new/5" });
  };

  return (
    <RegPage step={3}>
      <Panel title={t("registration.images.title")}>
        <p className="mb-3 text-xs text-[#888888]">{t("registration.images.help", { max: MAX_PRODUCT_IMAGES })}</p>
        <div className="grid grid-cols-4 gap-3">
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
        <p className="mt-3 text-xs text-[#888888]">{t("registration.images.translationLater")}</p>
      </Panel>
      <RegFooter
        onPrev={() => void navigate({ to: "/products/new/3" })}
        onNext={next}
        nextDisabled={busy}
      />
    </RegPage>
  );
}
