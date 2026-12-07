package com.kovil.shared.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;

class ProcessedMessageRepositoryTest {

  @Test
  void claimReturnsTrueWhenInsertWroteRow() {
    JdbcClient jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
    when(jdbc.sql(anyString()).param(anyString(), any()).param(anyString(), any()).update())
        .thenReturn(1);

    assertThat(new ProcessedMessageRepository(jdbc).markIfNew("billing", UUID.randomUUID()))
        .isTrue();
  }

  @Test
  void claimReturnsFalseWhenAlreadyProcessed() {
    JdbcClient jdbc = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
    when(jdbc.sql(anyString()).param(anyString(), any()).param(anyString(), any()).update())
        .thenReturn(0);

    assertThat(new ProcessedMessageRepository(jdbc).markIfNew("billing", UUID.randomUUID()))
        .isFalse();
  }
}
