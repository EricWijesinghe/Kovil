import type { ReactNode } from "react";
import type { Post } from "@/content/posts";
import type { Locale } from "@/lib/locales";
import { t } from "@/lib/messages";

export function PostArticle({ locale, post, children }: { locale: Locale; post: Post; children: ReactNode }) {
  return (
    <article>
      <h1>{post.title}</h1>
      <p>{t(locale, "w.post.publishedOn", { date: post.publishedAt })}</p>
      {children}
    </article>
  );
}
