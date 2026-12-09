package com.kovil.returns.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.shared.web.ApiException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AdminReturnServiceTest {

  @Test
  void listClampsLimitToMaximum() {
    ReturnRepository repo = mock(ReturnRepository.class);
    when(repo.listForAdmin(any(), any(), anyBoolean(), eq(100))).thenReturn(List.of());

    new AdminReturnService(repo).list(null, null, null, 5000);

    verify(repo).listForAdmin(null, null, false, 100);
  }

  @Test
  void listUsesDefaultLimitWhenAbsent() {
    ReturnRepository repo = mock(ReturnRepository.class);
    when(repo.listForAdmin(any(), any(), anyBoolean(), eq(50))).thenReturn(List.of());

    assertThat(new AdminReturnService(repo).list(null, null, null, null)).isEmpty();
  }

  @Test
  void helpFilterIsPassedToRepository() {
    ReturnRepository repo = mock(ReturnRepository.class);
    when(repo.listForAdmin(any(), any(), eq(true), eq(50))).thenReturn(List.of());

    new AdminReturnService(repo).list(null, null, true, null);

    verify(repo).listForAdmin(null, null, true, 50);
  }

  @Test
  void getUnknownIdIsNotFound() {
    ReturnRepository repo = mock(ReturnRepository.class);
    when(repo.findById(any())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> new AdminReturnService(repo).get(UUID.randomUUID()))
        .isInstanceOf(ApiException.class);
  }
}
