import { Directory, File, Paths } from "expo-file-system";
import * as Sharing from "expo-sharing";
import { API_BASE_URL } from "../api/config";
import { cancelCertificatePath } from "./refundModel";

/** Downloads the buyer's cancellation certificate with the bearer token, then opens the share sheet. */
export async function shareCancelCertificate(token: string, orderId: string): Promise<void> {
  const file = await File.downloadFileAsync(
    `${API_BASE_URL}${cancelCertificatePath(orderId)}`,
    new Directory(Paths.cache),
    {
      headers: { Authorization: `Bearer ${token}`, Accept: "application/pdf" },
    },
  );
  await Sharing.shareAsync(file.uri, { mimeType: "application/pdf", UTI: "com.adobe.pdf" });
}
