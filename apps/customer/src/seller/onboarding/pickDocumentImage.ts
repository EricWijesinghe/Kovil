import * as ImagePicker from "expo-image-picker";
import type { PickedFile } from "../../api/mediaUpload";

const JPEG = "image/jpeg";

/**
 * Picks one photo or scan of a registration document from the device library. A denied permission or
 * a cancel resolves null; an asset without a byte size throws because the upload contract needs it.
 */
export async function pickDocumentImage(): Promise<PickedFile | null> {
  const permission = await ImagePicker.requestMediaLibraryPermissionsAsync();
  if (!permission.granted) return null;
  const result = await ImagePicker.launchImageLibraryAsync({ mediaTypes: ["images"], allowsMultipleSelection: false, quality: 1 });
  const asset = result.canceled ? undefined : result.assets[0];
  if (!asset) return null;
  if (asset.fileSize === undefined) throw new Error("document size unknown");
  return { uri: asset.uri, name: asset.fileName ?? "document.jpg", mimeType: asset.mimeType ?? JPEG, size: asset.fileSize };
}
