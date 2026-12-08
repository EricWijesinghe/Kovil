import type { ChatThread } from "./types";

// shortcut: fixture data until chat-core-backend exposes the thread/message API, then swap to an HTTP client behind apiBase()
const THREADS: readonly ChatThread[] = [
  {
    id: "thr-mixxo",
    seller: "MIXXO",
    lastMessage: "Yes, the black one is restocked on Dec 12.",
    lastAt: "2026-12-08T14:20:00+09:00",
    unread: true,
    product: { name: "Wide knit coat", brand: "MIXXO", price: "₩84,720" },
    messages: [
      {
        id: "m1",
        side: "buyer",
        sentAt: "2026-12-08T13:58:00+09:00",
        text: "Hi! Is the black one coming back in US 4–6? I'm 163cm, will it cover my hips?",
      },
      {
        id: "m2",
        side: "seller",
        sentAt: "2026-12-08T14:20:00+09:00",
        text: "Hello! Yes, the black one is restocked on Dec 12. Total length is 76cm, so it covers the hips at 163cm.",
        original: {
          locale: "ko",
          text: "안녕하세요! 블랙은 12월 12일 재입고 예정이에요. 총장이 76cm라 163cm시면 힙을 덮어요.",
        },
      },
      { id: "m3", side: "buyer", sentAt: "2026-12-08T14:22:00+09:00", text: "Similar fit to this one?" },
    ],
  },
  {
    id: "thr-studio-s",
    seller: "STUDIO S",
    lastMessage: "Thank you for your order!",
    lastAt: "2026-11-24T10:00:00+09:00",
    unread: false,
    messages: [{ id: "m1", side: "seller", sentAt: "2026-11-24T10:00:00+09:00", text: "Thank you for your order!" }],
  },
];

export const listChatThreads = (): readonly ChatThread[] => THREADS;

export const findChatThread = (id: string): ChatThread | undefined => THREADS.find((thread) => thread.id === id);
