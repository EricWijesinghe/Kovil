import * as ImagePicker from "expo-image-picker";

export interface PickedPhoto {
  uri: string;
  mimeType: string | null;
}

/** Opens the system photo library for one image. Null when the buyer cancels. */
export async function pickReturnPhoto(): Promise<PickedPhoto | null> {
  const result = await ImagePicker.launchImageLibraryAsync({
    mediaTypes: ["images"],
    allowsMultipleSelection: false,
    quality: 0.8,
  });
  const asset = result.canceled ? undefined : result.assets[0];
  return asset ? { uri: asset.uri, mimeType: asset.mimeType ?? null } : null;
}
