export type ChatSide = "buyer" | "seller" | "system";

export type ChatMessage = {
  id: string;
  side: ChatSide;
  sentAt: string;
  /** Text shown in the bubble (translated for the reader). */
  text: string;
  /** Seller-language original; present only when `text` is a translation. */
  original?: { locale: string; text: string };
};

export type ChatProduct = { name: string; brand: string; price: string };

export type ChatThread = {
  id: string;
  seller: string;
  lastMessage: string;
  lastAt: string;
  unread: boolean;
  tag?: "exchange";
  product?: ChatProduct;
  messages: ChatMessage[];
};
