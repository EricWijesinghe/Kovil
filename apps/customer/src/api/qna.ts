import { apiRequest } from "./client";
import type { CursorPage } from "./commerceTypes";
import { USE_MOCK } from "./config";

export type QuestionStatus = "OPEN" | "ANSWERED" | "HIDDEN";

/** body and answer are null for a secret question read anonymously. */
export interface QuestionView {
  id: string;
  productId: string;
  body: string | null;
  secret: boolean;
  status: QuestionStatus;
  answer: string | null;
  answeredAt: string | null;
  createdAt: string;
}

export interface AskRequest { body: string; secret: boolean }

const pageQuery = (cursor?: string) => `?limit=20${cursor ? `&cursor=${encodeURIComponent(cursor)}` : ""}`;

// shortcut: mock mode (no EXPO_PUBLIC_API_URL, dev only) returns an empty feed and no writes, so the UI renders its empty state.
export async function listProductQuestions(productId: string, cursor?: string, locale?: string): Promise<CursorPage<QuestionView>> {
  if (USE_MOCK) return { items: [], nextCursor: null };
  return apiRequest<CursorPage<QuestionView>>(`/v1/products/${encodeURIComponent(productId)}/questions${pageQuery(cursor)}`, { locale });
}

export const askProductQuestion = (token: string, productId: string, body: AskRequest) =>
  apiRequest<QuestionView>(`/v1/products/${encodeURIComponent(productId)}/questions`, { method: "POST", token, body });
