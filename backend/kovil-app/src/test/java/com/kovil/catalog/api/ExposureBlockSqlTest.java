package com.kovil.catalog.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ExposureBlockSqlTest {

  @Test
  void hidesOnlyProductsCreatedSinceAnUnexpiredBlockOfTheirSeller() {
    String sql = ExposureBlockSql.notHidden("p");

    assertThat(sql)
        .startsWith(" AND NOT EXISTS (")
        .contains("seller_penalty")
        .contains("kind = 'EXPOSURE_BLOCK'")
        .contains("seller_user_id = p.seller_id")
        .contains("expires_at > now()")
        .contains("p.created_at >= ");
  }

  @Test
  void usesTheGivenAlias() {
    assertThat(ExposureBlockSql.notHidden("prod")).contains("prod.seller_id").doesNotContain(" p.");
  }

  @Test
  void rejectsAnAliasThatIsNotAPlainIdentifier() {
    assertThatThrownBy(() -> ExposureBlockSql.notHidden("p; DROP TABLE x"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> ExposureBlockSql.notHidden(""))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
