package com.kovil.qna.internal;

import com.kovil.qna.api.QnaDtos.QuestionView;

/** Maps rows to wire shapes. Only the public feed masks secret questions. */
final class QnaViews {

  private QnaViews() {}

  /** Full view for the asker, the answering seller and staff. */
  static QuestionView full(QnaRow row) {
    return new QuestionView(
        row.publicId(),
        row.productPublicId(),
        row.body(),
        row.secret(),
        row.status(),
        row.answer(),
        row.answeredAt(),
        row.createdAt());
  }

  /** Anonymous view: a secret question shows its status but neither body nor answer. */
  static QuestionView publicView(QnaRow row) {
    if (!row.secret()) {
      return full(row);
    }
    return new QuestionView(
        row.publicId(),
        row.productPublicId(),
        null,
        true,
        row.status(),
        null,
        row.answeredAt(),
        row.createdAt());
  }
}
