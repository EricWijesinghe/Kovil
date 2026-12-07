package com.kovil.supportassist.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class ConsentServiceTest {

  @Test
  void rejectsStaleDisclosureVersion() {
    ConsentRepository repo = mock(ConsentRepository.class);
    ConsentService service = new ConsentService(repo);

    assertThatThrownBy(() -> service.accept(1L, "support-ai-0")).isInstanceOf(ApiException.class);
    verify(repo, never()).insert(anyLong(), any());
  }

  @Test
  void acceptRecordsCurrentVersionAndReportsConsented() {
    ConsentRepository repo = mock(ConsentRepository.class);
    when(repo.exists(1L, ConsentService.CURRENT_VERSION)).thenReturn(true);
    ConsentService service = new ConsentService(repo);

    var status = service.accept(1L, ConsentService.CURRENT_VERSION);

    verify(repo).insert(1L, ConsentService.CURRENT_VERSION);
    assertThat(status.consented()).isTrue();
  }

  @Test
  void requireConsentBlocksWithoutRecord() {
    ConsentRepository repo = mock(ConsentRepository.class);
    ConsentService service = new ConsentService(repo);

    assertThatThrownBy(() -> service.requireConsent(1L)).isInstanceOf(ApiException.class);
  }
}
