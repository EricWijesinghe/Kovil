import type { ChatThread } from "./types";

// shortcut: no chat thread API yet, so the public site shows no threads. Swap to an HTTP client behind apiBase() when chat-core-backend ships.
export const listChatThreads = (): readonly ChatThread[] => [];

export const findChatThread = (_id: string): ChatThread | undefined => undefined;
