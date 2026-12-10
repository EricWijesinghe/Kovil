package com.kovil.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.security.Role;
import com.kovil.system.live.ConfigEpoch;
import com.kovil.system.registry.SettingJson;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** The PG contract rate write goes through SettingWriter, which must leave one audit row. */
class PgContractRateAuditTest {

  private static final String KEY = "fees.pg.tossContractRateBp";

  private final AuditWriter audit = mock(AuditWriter.class);
  private final SettingWriter writer =
      new SettingWriter(
          mock(SettingsRepository.class),
          mock(SettingHistoryRepository.class),
          audit,
          mock(ConfigEpoch.class));

  @Test
  void rateChangeWritesOneSettingsUpdateAuditRow() {
    // Arrange
    var write =
        new SettingWrite(
            KEY, "integrations", SettingJson.of(""), SettingJson.of("30"), "fee change", null);

    // Act
    int version = writer.write(7L, Role.ADMIN, write);

    // Assert
    ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(audit).append(captor.capture());
    AuditEvent row = captor.getValue();
    assertThat(version).isZero();
    assertThat(row.action()).isEqualTo(SettingWriter.UPDATED);
    assertThat(row.targetType()).isEqualTo(SettingWriter.TARGET_TYPE);
    assertThat(row.targetId()).isEqualTo(KEY);
    assertThat(row.actorId()).isEqualTo(7L);
    assertThat(row.after()).contains("\"30\"");
  }
}
