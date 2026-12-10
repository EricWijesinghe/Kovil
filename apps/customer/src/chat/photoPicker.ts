import * as ImagePicker from "expo-image-picker";
import type { PickedFile } from "../api/mediaUpload";

/** Picks up to `max` photos from the device library. */
export type PickPhotos = (max: number) => Promise<PickedFile[]>;

/** Device library picker shared by chat, returns and community. Cancelling returns no files. */
export const PICK_PHOTOS: PickPhotos = async (max) => {
  const result = await ImagePicker.launchImageLibraryAsync({
    mediaTypes: ["images"],
    allowsMultipleSelection: max > 1,
    selectionLimit: max,
    quality: 0.9,
  });
  if (result.canceled) return [];
  return result.assets.map((asset) => ({
    uri: asset.uri,
    name: asset.fileName ?? "photo.jpg",
    mimeType: asset.mimeType ?? "image/jpeg",
    size: asset.fileSize ?? 0,
  }));
};
