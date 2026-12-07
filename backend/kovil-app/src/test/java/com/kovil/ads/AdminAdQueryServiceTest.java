package com.kovil.ads;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.kovil.ads.AdsAdminQueries.Keyset;
import com.kovil.shared.error.ProblemException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AdminAdQueryServiceTest {

  private final AdminAdQueryService service =
      new AdminAdQueryService(mock(AdsRepository.class), mock(AdsAdminQueries.class));

  @Test
  void keysetCursorRoundTrips() {
    Instant at = Instant.parse("2026-12-07T10:15:30.123456Z");
    UUID id = UUID.randomUUID();

    String cursor = AdminAdQueryService.encodeKeyset(at, id);

    assertThat(AdminAdQueryService.decodeKeyset(cursor)).isEqualTo(new Keyset(at, id));
  }

  @Test
  void missingCursorMeansFirstPage() {
    assertThat(AdminAdQueryService.decodeKeyset(null)).isNull();
  }

  @Test
  void garbageCursorIsRejectedAsValidation() {
    assertThatThrownBy(() -> AdminAdQueryService.decodeKeyset("bm90LWEtY3Vyc29y"))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void unknownStatusFilterIsRejectedBeforeQuery() {
    assertThatThrownBy(() -> service.campaigns("SOLD", null, null, null, 20))
        .isInstanceOf(ProblemException.class);
  }

  @Test
  void unknownPlacementFilterIsRejected() {
    assertThatThrownBy(() -> service.campaigns(null, "SIDEBAR", null, null, 20))
        .isInstanceOf(ProblemException.class);
  }
}
