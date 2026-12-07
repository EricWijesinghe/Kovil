package com.kovil.qna.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.qna.api.QnaDtos.QuestionStatus;
import com.kovil.qna.api.QnaDtos.QuestionView;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QnaViewsTest {

  @Test
  void publicViewMasksSecretBodyAndAnswer() {
    QuestionView view = QnaViews.publicView(row(true));

    assertThat(view.body()).isNull();
    assertThat(view.answer()).isNull();
    assertThat(view.secret()).isTrue();
    assertThat(view.status()).isEqualTo(QuestionStatus.ANSWERED);
  }

  @Test
  void publicViewKeepsOpenQuestionContent() {
    QuestionView view = QnaViews.publicView(row(false));

    assertThat(view.body()).isEqualTo("Is it big?");
    assertThat(view.answer()).isEqualTo("Yes");
  }

  private static QnaRow row(boolean secret) {
    return new QnaRow(
        1L,
        UUID.randomUUID(),
        UUID.randomUUID(),
        "Tee",
        9L,
        42L,
        secret,
        "Is it big?",
        QuestionStatus.ANSWERED,
        "Yes",
        Instant.now(),
        Instant.now());
  }
}
