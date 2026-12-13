/** Seller registration documents: the three slots an applicant fills before review (사업자등록증, 통신판매업 신고증, 통장 사본). */
export const DOC_TYPES = ["BUSINESS_REG", "SALES_REG", "BANK_BOOK"] as const;
export type DocType = (typeof DOC_TYPES)[number];

/** Client mirror of the upload contract: extension decides the contentType sent to POST /v1/media/uploads. */
const EXTENSION_CONTENT_TYPES: ReadonlyMap<string, DocContentType> = new Map([
  ["pdf", "application/pdf"],
  ["jpg", "image/jpeg"],
  ["jpeg", "image/jpeg"],
  ["png", "image/png"],
]);
export type DocContentType = "application/pdf" | "image/jpeg" | "image/png";

export const DOC_ACCEPT = ".pdf,.jpg,.jpeg,.png";
export const MAX_DOC_BYTES = 20 * 1024 * 1024;

export type DocFileError = "type" | "size" | "empty";

/** Error codes the UI can show: local file problems, upload-flow failures, and the server's problem codes. */
export const DOCUMENT_ERROR_CODES = [
  "type",
  "size",
  "empty",
  "network",
  "timeout",
  "rejected",
  "NO_OPEN_APPLICATION",
  "VALIDATION_FAILED",
  "AUTH_FORBIDDEN",
  "RATE_LIMITED",
] as const;

export type DocumentErrorCode = (typeof DOCUMENT_ERROR_CODES)[number];

/** Thrown by the upload flow for failures that have no server problem code. */
export class DocumentFailure extends Error {
  constructor(readonly code: DocumentErrorCode) {
    super(code);
    this.name = "DocumentFailure";
  }
}

export interface PickedFile {
  readonly name: string;
  readonly type: string;
  readonly size: number;
}

/** Content type for a picked file, or null when the extension is not accepted or the browser MIME disagrees. */
export function docContentType(file: Pick<PickedFile, "name" | "type">): DocContentType | null {
  const dot = file.name.lastIndexOf(".");
  if (dot < 0) return null;
  const derived = EXTENSION_CONTENT_TYPES.get(file.name.slice(dot + 1).toLowerCase());
  if (derived === undefined) return null;
  if (file.type !== "" && file.type !== derived) return null;
  return derived;
}

/** First problem with a picked file, or null when it may be uploaded. Mirrors the server's type and length bounds. */
export function checkDocFile(file: PickedFile): DocFileError | null {
  if (docContentType(file) === null) return "type";
  if (file.size < 1) return "empty";
  if (file.size > MAX_DOC_BYTES) return "size";
  return null;
}

/** Slots still without an attached document, in the order the form shows them. */
export const missingDocTypes = (attached: readonly DocType[]): readonly DocType[] =>
  DOC_TYPES.filter((docType) => !attached.includes(docType));

export type MediaPhase = "PENDING_UPLOAD" | "UPLOADED" | "PROCESSING" | "READY" | "REJECTED" | "FAILED";
export type PollOutcome = "READY" | "FAILED" | "TIMEOUT";

/** Media status poll: about one minute at two-second steps. Bounded so a stuck upload cannot spin forever. */
export const MEDIA_POLL = { intervalMs: 2000, maxAttempts: 30 } as const;

export async function pollUntilReady(
  readPhase: () => Promise<MediaPhase>,
  sleep: (ms: number) => Promise<void>,
  { intervalMs, maxAttempts }: { readonly intervalMs: number; readonly maxAttempts: number } = MEDIA_POLL,
): Promise<PollOutcome> {
  for (let attempt = 1; attempt <= maxAttempts; attempt += 1) {
    const phase = await readPhase();
    if (phase === "READY") return "READY";
    if (phase === "REJECTED" || phase === "FAILED") return "FAILED";
    if (attempt < maxAttempts) await sleep(intervalMs);
  }
  return "TIMEOUT";
}
