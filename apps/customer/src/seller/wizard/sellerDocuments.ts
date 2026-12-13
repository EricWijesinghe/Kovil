import { apiRequest } from "../../api/client";
import { uploadMediaAsset, type PickedFile } from "../../api/mediaUpload";

export type SellerDocType = "BUSINESS_REG" | "SALES_REG" | "BANK_BOOK";

/** A file the user picked on device. The picker supplies uri, name, mimeType and size. */
export type PickedDocument = PickedFile;

export { waitForReady } from "../../api/mediaUpload";

/** Upload a seller document (SELLER_DOC purpose), then point the document type at the media id. */
export async function uploadSellerDocument(
  token: string | undefined,
  docType: SellerDocType,
  file: PickedDocument,
  sleep?: (ms: number) => Promise<void>,
): Promise<void> {
  const mediaId = await uploadMediaAsset(token, "SELLER_DOC", file, sleep);
  await apiRequest("/v1/seller-applications/me/documents", { method: "POST", token, body: { docType, mediaId } });
}
