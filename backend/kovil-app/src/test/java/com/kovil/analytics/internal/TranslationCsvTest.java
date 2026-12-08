package com.kovil.analytics.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.analytics.api.AnalyticsDtos.ReviewEntry;
import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TranslationCsvTest {

  private static final Set<String> KNOWN = Set.of("rm.cancel", "rm.reasonLabel");

  @Test
  void exportThenUploadRoundTripsCommasQuotesAndNewlines() {
    Map<String, String> source =
        Map.of("rm.cancel", "Cancel, really", "rm.reasonLabel", "Say \"why\"\nthen go");
    String csv = TranslationCsv.write(source);

    List<String[]> rows = TranslationCsv.parse(csv);

    assertThat(rows.get(0)).containsExactly("key", "source", "translation");
    assertThat(rows.get(1)).containsExactly("rm.cancel", "Cancel, really", "");
    assertThat(rows.get(2)).containsExactly("rm.reasonLabel", "Say \"why\"\nthen go", "");
  }

  @Test
  void uploadKeepsOnlyRowsWithTranslations() {
    String csv =
        "key,source,translation\r\n"
            + "rm.cancel,Cancel,취소\r\n"
            + "rm.reasonLabel,Reason,\"사유, 필수\"\r\n";
    List<ReviewEntry> entries = TranslationCsv.parseUpload(csv, KNOWN);

    assertThat(entries)
        .containsExactly(
            new ReviewEntry("rm.cancel", "취소"), new ReviewEntry("rm.reasonLabel", "사유, 필수"));
  }

  @Test
  void blankTranslationIsSkippedNotStored() {
    String csv = "key,source,translation\nrm.cancel,Cancel,\n";

    assertThat(TranslationCsv.parseUpload(csv, KNOWN)).isEmpty();
  }

  @Test
  void wrongHeaderIsRejected() {
    assertInvalid("key,english,korean\nrm.cancel,Cancel,취소\n");
  }

  @Test
  void unknownKeyIsRejected() {
    assertInvalid("key,source,translation\nrm.delete,Delete,삭제\n");
  }

  @Test
  void duplicateKeyIsRejected() {
    assertInvalid("key,source,translation\nrm.cancel,Cancel,취소\nrm.cancel,Cancel,중지\n");
  }

  @Test
  void rowWithWrongColumnCountIsRejected() {
    assertInvalid("key,source,translation\nrm.cancel,취소\n");
  }

  @Test
  void unterminatedQuoteIsRejected() {
    assertInvalid("key,source,translation\nrm.cancel,\"Cancel,취소\n");
  }

  @Test
  void emptyUploadIsRejected() {
    assertInvalid("");
  }

  private static void assertInvalid(String csv) {
    assertThatThrownBy(() -> TranslationCsv.parseUpload(csv, KNOWN))
        .isInstanceOfSatisfying(
            ApiException.class, e -> assertThat(e.code()).isEqualTo(TranslationCsv.INVALID));
  }
}
