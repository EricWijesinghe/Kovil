import * as DocumentPicker from "expo-document-picker";
import type { PickedDocument } from "./sellerDocuments";

/** Content types the backend accepts for a SELLER_DOC upload (MediaPolicy, V10394). */
export const DOCUMENT_TYPES = ["application/pdf", "image/jpeg", "image/png", "image/webp"] as const;

/** Mirrors MediaPolicy.MAX_DOCUMENT_BYTES so an oversized file is refused before upload. */
export const MAX_DOCUMENT_BYTES = 20 * 1024 * 1024;

const PDF = "application/pdf";

export type DocumentProblem = "type" | "size";

/** Why a picked file cannot be sent as a seller document, or null when it can. */
export function documentProblem(file: PickedDocument): DocumentProblem | null {
  if (!(DOCUMENT_TYPES as readonly string[]).includes(file.mimeType)) return "type";
  if (file.size > MAX_DOCUMENT_BYTES) return "size";
  return null;
}

function mimeOf(name: string, mimeType: string | undefined): string {
  if (mimeType) return mimeType;
  return name.toLowerCase().endsWith(".pdf") ? PDF : "application/octet-stream";
}

/** Picks one business document (PDF or photo). A cancel returns null; a failed pick throws. */
export async function PICK_DOCUMENT(): Promise<PickedDocument | null> {
  const result = await DocumentPicker.getDocumentAsync({
    type: [...DOCUMENT_TYPES],
    multiple: false,
    copyToCacheDirectory: true,
    base64: false,
  });
  if (result.canceled) return null;
  const [asset] = result.assets;
  if (!asset) return null;
  if (asset.size === undefined) throw new Error("document size unknown");
  return { uri: asset.uri, name: asset.name, mimeType: mimeOf(asset.name, asset.mimeType), size: asset.size };
}
