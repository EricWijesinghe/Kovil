package com.kovil.notice.internal;

import com.kovil.notice.api.NoticeAudience;
import java.time.Instant;
import java.util.UUID;

/** A stored notice. Internal ids never leave this module. */
record NoticeRow(
    UUID id,
    NoticeAudience audience,
    String titleKo,
    String bodyKo,
    String titleEn,
    String bodyEn,
    Instant publishedAt) {}
