package com.kovil.translation.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class PlaceholderMaskerTest {

  @Test
  void masksPersonalDataBeforeProviderSeesIt() {
    var masked =
        PlaceholderMasker.mask("Mail kim@example.com or call 010-1234-5678, acct 110-234-567890");

    assertThat(masked.text()).doesNotContain("kim@example.com", "010-1234-5678", "110-234-567890");
    assertThat(masked.originals())
        .containsExactly("kim@example.com", "010-1234-5678", "110-234-567890");
  }

  @Test
  void protectsAmountsAndProductCodes() {
    var masked = PlaceholderMasker.mask("SKU KV2024A costs ₩19,000 or 15% off, 2 pcs");

    assertThat(masked.originals()).containsExactly("KV2024A", "₩19,000", "15%", "2");
    assertThat(masked.text()).doesNotContain("KV2024A", "19,000", "15%");
  }

  @Test
  void restoreReturnsOriginalValuesWhenPlaceholdersSurvive() {
    var masked = PlaceholderMasker.mask("Call 010-1234-5678 for KV2024A");
    String translated = "전화 " + PlaceholderMasker.token(0) + " 문의 " + PlaceholderMasker.token(1);

    assertThat(masked.restore(translated)).contains("전화 010-1234-5678 문의 KV2024A");
  }

  @Test
  void restoreFailsWhenProviderDropsAPlaceholder() {
    var masked = PlaceholderMasker.mask("Price 19,000 won");

    assertThat(masked.restore("Price won")).isEqualTo(Optional.empty());
  }

  @Test
  void restoreFailsWhenProviderDuplicatesAPlaceholder() {
    var masked = PlaceholderMasker.mask("Size 42");
    String token = PlaceholderMasker.token(0);

    assertThat(masked.restore(token + " " + token)).isEqualTo(Optional.empty());
  }

  @Test
  void plainTextPassesThroughUnchanged() {
    var masked = PlaceholderMasker.mask("Soft cotton shirt");

    assertThat(masked.text()).isEqualTo("Soft cotton shirt");
    assertThat(masked.originals()).isEmpty();
    assertThat(masked.restore("Soft cotton shirt")).contains("Soft cotton shirt");
  }
}
