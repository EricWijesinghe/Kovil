import type { PickedFile } from "../api/mediaUpload";

/** Picks up to `max` photos from the device library. */
export type PickPhotos = (max: number) => Promise<PickedFile[]>;

/** Maps a browser File to the upload shape; the blob URL is what the uploader reads. */
export function pickedFileOf(file: { name: string; type: string; size: number }, uri: string): PickedFile {
  return { uri, name: file.name, mimeType: file.type, size: file.size };
}

/** Web: a hidden file input. Resolves to [] when the user cancels. */
function pickWithFileInput(max: number): Promise<PickedFile[]> {
  return new Promise((resolve) => {
    const input = document.createElement("input");
    input.type = "file";
    input.accept = "image/*";
    input.multiple = max > 1;
    input.onchange = () => {
      const files = Array.from(input.files ?? []).slice(0, max);
      resolve(files.map((f) => pickedFileOf(f, URL.createObjectURL(f))));
    };
    input.oncancel = () => resolve([]);
    input.click();
  });
}

// shortcut: native (iOS/Android) picker not installed; expo-image-picker needs its own lockfile PR. Attach stays disabled there.
export const PICK_PHOTOS: PickPhotos | undefined = typeof document !== "undefined" ? pickWithFileInput : undefined;
