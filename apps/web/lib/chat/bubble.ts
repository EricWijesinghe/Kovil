import type { ChatMessage } from "./types";

/** A translated bubble offers the seller-language original; untranslated bubbles have no toggle. */
export const isTranslated = (message: ChatMessage): boolean =>
  message.original !== undefined && message.original.text !== message.text;
