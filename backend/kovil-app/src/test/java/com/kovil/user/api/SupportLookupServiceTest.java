package com.kovil.user.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.kovil.shared.web.ApiException;
import org.junit.jupiter.api.Test;

class SupportLookupServiceTest {

  @Test
  void likeWildcardsInTheQueryAreEscaped() {
    assertThat(SupportLookupService.escapeLike("50%_off\\")).isEqualTo("50\\%\\_off\\\\");
  }

  @Test
  void queryShorterThanTwoCharactersIsRejectedBeforeAnySearch() {
    SupportLookupService service = new SupportLookupService(null, null, null, null);

    assertThatThrownBy(() -> service.search("a", 20)).isInstanceOf(ApiException.class);
    assertThatThrownBy(() -> service.search(null, 20)).isInstanceOf(ApiException.class);
  }
}
