import type { Metadata } from "next";
import Link from "next/link";
import { chatT } from "@/lib/chat/i18n";
import { listChatThreads } from "@/lib/chat/repository";
import type { ChatThread } from "@/lib/chat/types";
import { localeOrNotFound } from "@/lib/route";
import { pageMetadata } from "@/lib/metadata";

type Props = { params: Promise<{ locale: string }> };

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const locale = localeOrNotFound((await params).locale);
  return pageMetadata({ locale, path: "/chat", title: chatT(locale, "chat.title"), description: chatT(locale, "chat.empty.body") });
}

const FILTERS = ["chat.filter.all", "chat.filter.questions", "chat.filter.orderIssues"] as const;

const shortDate = (locale: string, iso: string): string =>
  new Intl.DateTimeFormat(locale, { month: "short", day: "numeric", timeZone: "Asia/Seoul" }).format(new Date(iso));

function ThreadRow({ locale, thread }: { locale: string; thread: ChatThread }) {
  return (
    <li>
      <Link className="k-glass k-chat-row" href={`/${locale}/chat/${thread.id}`}>
        <span className="k-chat-avatar" aria-hidden="true">{thread.seller.slice(0, 1)}</span>
        <span className="k-chat-row-body">
          <strong>
            {thread.seller}
            {thread.tag === "exchange" ? <span className="k-chat-tag">{chatT(locale, "chat.tag.exchange")}</span> : null}
          </strong>
          <span>{thread.lastMessage}</span>
        </span>
        <span className="k-chat-row-meta">
          <small>{shortDate(locale, thread.lastAt)}</small>
          {thread.unread ? <i className="k-chat-dot" role="img" aria-label={chatT(locale, "chat.unread")} /> : null}
        </span>
      </Link>
    </li>
  );
}

export default async function ChatListPage({ params }: Props) {
  const locale = localeOrNotFound((await params).locale);
  const threads = listChatThreads();
  return (
    <section className="k-section k-chat">
      <h1 className="k-chat-title">{chatT(locale, "chat.title")}</h1>
      <ul className="k-chips" aria-label={chatT(locale, "chat.list.aria")}>
        {FILTERS.map((key, index) => (
          <li key={key}>
            <span className="k-chip" aria-current={index === 0 ? "page" : undefined}>{chatT(locale, key)}</span>
          </li>
        ))}
      </ul>
      {threads.length === 0 ? (
        <div className="k-glass k-panel k-chat-empty">
          <h2>{chatT(locale, "chat.empty.title")}</h2>
          <p className="k-note">{chatT(locale, "chat.empty.body")}</p>
        </div>
      ) : (
        <ul className="k-chat-list" aria-label={chatT(locale, "chat.list.aria")}>
          {threads.map((thread) => (
            <ThreadRow key={thread.id} locale={locale} thread={thread} />
          ))}
        </ul>
      )}
    </section>
  );
}
