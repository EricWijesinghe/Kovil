import * as ImagePicker from "expo-image-picker";
import type { PickedFile } from "../api/mediaUpload";

/** Picks up to `max` photos from the device library. */
export type PickPhotos = (max: number) => Promise<PickedFile[]>;

const JPEG = "image/jpeg";

/** Device library picker shared by chat, returns and community (C-33). A denied permission or a cancel returns no photos; a failed pick throws. */
export const PICK_PHOTOS: PickPhotos = async (max) => {
  if (max <= 0) return [];
  const permission = await ImagePicker.requestMediaLibraryPermissionsAsync();
  if (!permission.granted) return [];
  const result = await ImagePicker.launchImageLibraryAsync({
    mediaTypes: ["images"],
    allowsMultipleSelection: max > 1,
    selectionLimit: max,
    quality: 0.9,
  });
  if (result.canceled) return [];
  return result.assets.map((asset, index) => {
    // The upload contract needs the exact byte size; without it the photo cannot be sent.
    if (asset.fileSize === undefined) throw new Error("photo size unknown");
    return {
      uri: asset.uri,
      name: asset.fileName ?? `photo-${index + 1}.jpg`,
      mimeType: asset.mimeType ?? JPEG,
      size: asset.fileSize,
    };
  });
};

/** Camera capture for chat photos (c-chat-photo). A denied permission or a cancel returns no photo. */
export const TAKE_PHOTO = async (): Promise<PickedFile[]> => {
  const permission = await ImagePicker.requestCameraPermissionsAsync();
  if (!permission.granted) return [];
  const result = await ImagePicker.launchCameraAsync({ mediaTypes: ["images"], quality: 0.9 });
  if (result.canceled) return [];
  return result.assets.map((asset, index) => {
    if (asset.fileSize === undefined) throw new Error("photo size unknown");
    return { uri: asset.uri, name: asset.fileName ?? `camera-${index + 1}.jpg`, mimeType: asset.mimeType ?? JPEG, size: asset.fileSize };
  });
};
