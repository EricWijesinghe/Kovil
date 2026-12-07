package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.NotifyChannel;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChannelRouterTest {

  private static final Preferences.Toggles ALL = new Preferences.Toggles(true, true, true);
  private static final Preferences.Toggles NONE = new Preferences.Toggles(false, false, false);

  @Test
  void pushFirstThenAlimtalkThenSmsThenEmail() {
    Preferences prefs = new Preferences(ALL, NONE);

    assertThat(ChannelRouter.chain(NotifyCategory.SERVICE, prefs))
        .containsExactly(
            NotifyChannel.PUSH, NotifyChannel.ALIMTALK, NotifyChannel.SMS, NotifyChannel.EMAIL);
  }

  @Test
  void alimtalkNeverCarriesMarketing() {
    Preferences prefs = new Preferences(NONE, ALL);

    assertThat(ChannelRouter.chain(NotifyCategory.MARKETING, prefs))
        .doesNotContain(NotifyChannel.ALIMTALK);
  }

  @Test
  void marketingUsesItsOwnToggles() {
    Preferences prefs = new Preferences(NONE, new Preferences.Toggles(false, false, true));

    assertThat(ChannelRouter.chain(NotifyCategory.MARKETING, prefs))
        .containsExactly(NotifyChannel.EMAIL);
  }

  @Test
  void marketingNeverFallsBackToSmsByDefault() {
    Preferences defaults = new Preferences(ALL, new Preferences.Toggles(false, false, false));

    List<NotifyChannel> chain = ChannelRouter.chain(NotifyCategory.MARKETING, defaults);

    assertThat(chain).doesNotContain(NotifyChannel.SMS);
  }
}
