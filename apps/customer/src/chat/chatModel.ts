import type { ChatMessageView, ChatThreadView } from "../api/sellerChat";

export interface BubbleText {
  /** Text shown now: the translated copy unless the reader asked for the original. */
  shown: string;
  original: string;
  /** Only the other side's messages with a real translation can flip to the original. */
  canToggle: boolean;
}

/** Buyer bubble text. Own messages are never translated for the sender; the other side's copy is used when present. */
export function bubbleText(message: Pick<ChatMessageView, "body" | "translatedBody">, isOwn: boolean, showOriginal: boolean): BubbleText {
  const copy = message.translatedBody;
  const canToggle = !isOwn && copy !== null && copy !== message.body;
  const shown = canToggle && !showOriginal ? copy : message.body;
  return { shown, original: message.body, canToggle };
}

/** Thread title in the list and the room header. */
export function threadTitle(thread: Pick<ChatThreadView, "sellerName">, fallback: string): string {
  const name = thread.sellerName?.trim();
  return name ? name : fallback;
}

/** One-letter avatar for a shop name, upper-cased; empty names get a neutral dot. */
export function avatarLetter(name: string): string {
  const first = Array.from(name.trim())[0];
  return first ? first.toUpperCase() : "•";
}
