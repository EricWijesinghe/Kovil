import type { ChatMessage } from "./types";

/** Text a bubble shows: the seller-language original when requested and available, else the translation. */
export function bubbleText(message: ChatMessage, showOriginal: boolean): string {
  return showOriginal && message.original ? message.original.text : message.text;
}

export const isTranslated = (message: ChatMessage): boolean =>
  message.original !== undefined && message.original.text !== message.text;
