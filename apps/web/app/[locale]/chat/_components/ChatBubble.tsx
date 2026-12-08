"use client";

import { useState } from "react";
import { bubbleText, isTranslated } from "@/lib/chat/bubble";
import type { ChatMessage } from "@/lib/chat/types";

export type ChatBubbleLabels = {
  seeOriginal: string;
  hideOriginal: string;
  translated: string;
  originalLabel: string;
};

/** Seller/buyer bubble. A translated bubble toggles between the translation and the seller-language original. */
export function ChatBubble({ message, labels }: { message: ChatMessage; labels: ChatBubbleLabels }) {
  const [showOriginal, setShowOriginal] = useState(false);
  const translated = isTranslated(message);
  return (
    <div className="k-chat-bubble">
      <p>{bubbleText(message, showOriginal)}</p>
      {translated && message.original ? (
        <>
          {showOriginal ? (
            <div className="k-chat-original" lang={message.original.locale}>
              <small>{labels.originalLabel} · {message.original.locale}</small>
              <span>{message.original.text}</span>
            </div>
          ) : null}
          <small className="k-chat-meta">
            <span>{labels.translated}</span>
            {" · "}
            <button type="button" className="k-chat-toggle" aria-expanded={showOriginal} onClick={() => setShowOriginal((on) => !on)}>
              {showOriginal ? labels.hideOriginal : labels.seeOriginal}
            </button>
          </small>
        </>
      ) : null}
      <small className="k-chat-time">{message.sentAt.slice(11, 16)}</small>
    </div>
  );
}
