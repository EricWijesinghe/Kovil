/** Mirrors openapi TranslationView: Korean source, machine text and the seller's edit. */
export interface TranslationView {
  readonly lang: string;
  readonly titleSource: string;
  readonly titleAuto: string | null;
  readonly titleEdited: string | null;
  readonly descriptionSource: string | null;
  readonly descriptionAuto: string | null;
  readonly descriptionEdited: string | null;
}

/** Mirrors openapi ImageTranslation. `status` null means not translated yet. */
export interface ImageTranslation {
  readonly imageId: number;
  readonly sourceUrl: string;
  readonly translatedUrl?: string | null;
  readonly status?: "TRANSLATED" | "UNAVAILABLE" | "SKIPPED" | null;
}

/** The English name the buyer sees: the seller edit, else the machine text, else Korean. */
export function displayedTitle(view: Pick<TranslationView, "titleSource" | "titleAuto" | "titleEdited">): string {
  return view.titleEdited ?? view.titleAuto ?? view.titleSource;
}

/** English description preview: seller edit, else machine text, else Korean. */
export function displayedDescription(view: Pick<TranslationView, "descriptionSource" | "descriptionAuto" | "descriptionEdited">): string {
  return view.descriptionEdited ?? view.descriptionAuto ?? view.descriptionSource ?? "";
}

/**
 * The PATCH title for the seller's input, or null when nothing changed. Clearing the box, or typing the
 * machine text back, sends "" so the server drops the edit and the machine text shows again.
 */
export function titlePatch(view: Pick<TranslationView, "titleAuto" | "titleEdited">, input: string): string | null {
  const typed = input.trim();
  const wanted = typed === "" || typed === view.titleAuto ? "" : typed;
  return wanted === (view.titleEdited ?? "") ? null : wanted;
}

export type ImageStatusKey = "done" | "needsCheck" | "skipped" | "pending";

/** i18n suffix for one image's status chip (prototype: 완료 green, 확인 필요 amber). */
export function imageStatusKey(item: Pick<ImageTranslation, "status">): ImageStatusKey {
  switch (item.status) {
    case "TRANSLATED":
      return "done";
    case "UNAVAILABLE":
      return "needsCheck";
    case "SKIPPED":
      return "skipped";
    default:
      return "pending";
  }
}

/** The picture in the translated column: the translated image, else the original (what the buyer would see). */
export function shownTranslation(item: Pick<ImageTranslation, "sourceUrl" | "translatedUrl">): string {
  return item.translatedUrl ?? item.sourceUrl;
}

/** Replaces one image after a retranslate or skip answer; the list is not mutated. */
export function replaceImage(list: readonly ImageTranslation[], next: ImageTranslation): readonly ImageTranslation[] {
  return list.map((item) => (item.imageId === next.imageId ? next : item));
}

/** True while any image still waits for the translation worker, or rows for some saved images are missing. */
export function anyPending(list: readonly ImageTranslation[], expected: number = list.length): boolean {
  return list.length < expected || list.some((item) => item.status === null || item.status === undefined);
}

/** Refresh cadence while the worker is busy, and the most refreshes before the screen stops asking. */
export const WORKER_REFRESH_MS = 3000;
export const WORKER_REFRESH_LIMIT = 60;

/** Next refresh delay, or false once nothing is pending or the refresh budget is spent. */
export function workerRefresh(pending: boolean, refreshes: number): number | false {
  return pending && refreshes < WORKER_REFRESH_LIMIT ? WORKER_REFRESH_MS : false;
}
