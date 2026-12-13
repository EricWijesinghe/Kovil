import { SellerApiError } from "../api";
import type { SellerSession } from "../session";
import { attachSellerDocument, completeMediaUpload, createSellerDocUpload, getMediaPhase, putToPresignedUrl } from "./documentApi";
import {
  DOCUMENT_ERROR_CODES,
  DocumentFailure,
  checkDocFile,
  docContentType,
  pollUntilReady,
  type DocType,
} from "./documentRules";

export type UploadStage = { readonly phase: "uploading"; readonly fraction: number } | { readonly phase: "processing" };

const sleep = (ms: number): Promise<void> => new Promise((resolve) => setTimeout(resolve, ms));

/**
 * Upload, wait for READY, then attach to the open application. Each step reports its stage; failures
 * throw DocumentFailure or SellerApiError, which documentErrorKey maps to a message.
 */
export async function uploadSellerDocument(
  session: SellerSession,
  docType: DocType,
  file: File,
  onStage: (stage: UploadStage) => void,
): Promise<void> {
  const problem = checkDocFile(file);
  const contentType = docContentType(file);
  if (problem !== null || contentType === null) throw new DocumentFailure(problem ?? "type");

  onStage({ phase: "uploading", fraction: 0 });
  const ticket = await createSellerDocUpload(session, contentType, file.size);
  await putToPresignedUrl(ticket, file, (fraction) => onStage({ phase: "uploading", fraction }));
  await completeMediaUpload(session, ticket.id);

  onStage({ phase: "processing" });
  const outcome = await pollUntilReady(() => getMediaPhase(session, ticket.id), sleep);
  if (outcome !== "READY") throw new DocumentFailure(outcome === "FAILED" ? "rejected" : "timeout");
  await attachSellerDocument(session, docType, ticket.id);
}

/** i18n key suffix for a thrown upload error. Unknown codes fall back to "generic". */
export function documentErrorKey(error: unknown): string {
  const code = error instanceof DocumentFailure || error instanceof SellerApiError ? error.code : "";
  return (DOCUMENT_ERROR_CODES as readonly string[]).includes(code) ? code : "generic";
}
