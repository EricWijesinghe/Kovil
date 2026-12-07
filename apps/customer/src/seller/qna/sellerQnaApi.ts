import { apiRequest } from "../../api/client";
import type { CursorPage } from "../../api/commerceTypes";
import type { QuestionView } from "../../api/qna";
import { USE_MOCK } from "../../api/config";

const pageQuery = (unansweredOnly: boolean, cursor?: string) =>
  `?limit=20&unansweredOnly=${unansweredOnly}${cursor ? `&cursor=${encodeURIComponent(cursor)}` : ""}`;

/** Questions on my products, newest first. shortcut: mock mode returns an empty inbox. */
export async function listSellerQuestions(token: string, unansweredOnly: boolean, cursor?: string): Promise<CursorPage<QuestionView>> {
  if (USE_MOCK) return { items: [], nextCursor: null };
  return apiRequest<CursorPage<QuestionView>>(`/v1/seller/product-questions${pageQuery(unansweredOnly, cursor)}`, { token });
}

export const answerSellerQuestion = (token: string, questionId: string, body: string) =>
  apiRequest<QuestionView>(`/v1/seller/product-questions/${encodeURIComponent(questionId)}/answer`, { method: "PUT", token, body: { body } });
