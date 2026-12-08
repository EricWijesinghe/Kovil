import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { chatT } from "@/lib/chat/i18n";
import { findChatThread } from "@/lib/chat/repository";
import { localeOrNotFound } from "@/lib/route";
import { pageMetadata } from "@/lib/metadata";
import { ChatBubble } from "../_components/ChatBubble";

type Props = { params: Promise<{ locale: string; threadId: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { locale: raw, threadId } = await params;
  const locale = localeOrNotFound(raw);
  const thread = findChatThread(threadId);
  return pageMetadata({ locale, path: `/chat/${threadId}`, title: thread?.seller ?? chatT(locale, "chat.title"), description: chatT(locale, "chat.title") });
}

export default async function ChatRoomPage({ params }: Props) {
  const { locale: raw, threadId } = await params;
  const locale = localeOrNotFound(raw);
  const thread = findChatThread(threadId);
  if (!thread) notFound();
  return (
    <section className="k-section k-chat k-chat-room" aria-label={chatT(locale, "chat.room.aria")}>
      <header className="k-glass k-chat-head">
        <Link className="k-chat-back" href={`/${locale}/chat`}>{chatT(locale, "chat.room.back")}</Link>
        <strong>{thread.seller}</strong>
      </header>
      {thread.product ? (
        <div className="k-glass k-chat-product">
          <span>{thread.product.brand}</span>
          <strong>{thread.product.name}</strong>
          <span>{thread.product.price}</span>
        </div>
      ) : null}
      <ol className="k-chat-msgs" aria-label={chatT(locale, "chat.room.aria")}>
        <li className="k-chat-sys">{chatT(locale, "chat.room.system")}</li>
        {thread.messages.map((message) => (
          <li key={message.id} className={`k-chat-msg k-chat-${message.side}`}>
            <ChatBubble
              message={message}
              labels={{ seeOriginal: chatT(locale, "chat.room.seeOriginal"), hideOriginal: chatT(locale, "chat.room.hideOriginal"), translated: chatT(locale, "chat.room.translated"), originalLabel: chatT(locale, "chat.room.originalLabel") }}
            />
          </li>
        ))}
      </ol>
      <form className="k-glass k-chat-compose" aria-label={chatT(locale, "chat.room.composeLabel")}>
        <label className="k-sr-only" htmlFor="chat-compose">{chatT(locale, "chat.room.composeLabel")}</label>
        <input id="chat-compose" name="message" type="text" placeholder={chatT(locale, "chat.room.composePlaceholder")} disabled />
        {/* shortcut: send is disabled until chat-core-backend POST endpoint exists */}
        <button type="submit" className="k-cta k-primary" disabled>{chatT(locale, "chat.room.send")}</button>
      </form>
    </section>
  );
}
