package com.kovil.supportassist.internal;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Live FAQ pages from the CMS. shortcut: FAQs are LANDING pages with slug prefix "faq-" because
 * content_page has no FAQ kind; add a kind when the CMS owner allows it.
 */
@Repository
class FaqRepository {

  /** One published FAQ with its locale text flattened for matching. */
  record FaqPage(String slug, String title, String bodyText) {}

  private final JdbcClient jdbc;

  FaqRepository(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  List<FaqPage> published(String locale, int limit) {
    return jdbc.sql(
            """
            SELECT p.slug,
                   COALESCE(p.title ->> :locale, p.title ->> 'ko') AS title,
                   COALESCE((SELECT string_agg(b ->> 'text', ' ')
                               FROM jsonb_array_elements(COALESCE(p.body -> :locale, p.body -> 'ko')) b),
                            '') AS body_text
              FROM content_page p
             WHERE p.kind = 'LANDING' AND p.status = 'PUBLISHED' AND p.slug LIKE 'faq-%'
               AND (p.publish_at IS NULL OR p.publish_at <= now())
             ORDER BY p.slug
             LIMIT :limit
            """)
        .param("locale", locale)
        .param("limit", limit)
        .query(
            (rs, n) ->
                new FaqPage(rs.getString("slug"), rs.getString("title"), rs.getString("body_text")))
        .list();
  }
}
