import type { PickedFile } from "../api/mediaUpload";

/** Picks up to `max` photos from the device library. */
export type PickPhotos = (max: number) => Promise<PickedFile[]>;

// shortcut: no native picker is installed; expo-image-picker needs its own lockfile PR. Attach stays disabled until one is set here.
export const PICK_PHOTOS: PickPhotos | undefined = undefined;
