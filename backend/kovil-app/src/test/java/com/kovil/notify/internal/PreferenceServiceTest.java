package com.kovil.notify.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.notify.api.NotifyDtos.NotificationPreferences;
import com.kovil.notify.api.NotifyDtos.NotificationPreferencesPatch;
import com.kovil.notify.internal.Preferences.Toggles;
import com.kovil.notify.internal.Preferences.Topics;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PreferenceServiceTest {

  private static final long USER = 7L;
  private static final Toggles ALL = new Toggles(true, true, true);
  private static final Toggles NONE = new Toggles(false, false, false);

  private final PreferenceRepository preferences = mock(PreferenceRepository.class);
  private final ConsentRegistry consents = mock(ConsentRegistry.class);
  private final PreferenceService service = new PreferenceService(preferences, consents);

  @Test
  void chatToggleOffIsSavedAndCommunityStaysOn() {
    when(preferences.get(USER)).thenReturn(new Preferences(ALL, NONE, new Topics(true, true)));

    NotificationPreferences view =
        service.update(USER, new NotificationPreferencesPatch(null, null, false, null));

    ArgumentCaptor<Preferences> saved = ArgumentCaptor.forClass(Preferences.class);
    verify(preferences).save(eq(USER), saved.capture());
    assertThat(saved.getValue().topics()).isEqualTo(new Topics(false, true));
    assertThat(view.chatEnabled()).isFalse();
    assertThat(view.communityEnabled()).isTrue();
  }

  @Test
  void nullTopicPatchLeavesBothTopicsUnchanged() {
    when(preferences.get(USER)).thenReturn(new Preferences(ALL, NONE, new Topics(false, true)));

    NotificationPreferences view =
        service.update(USER, new NotificationPreferencesPatch(null, null, null, null));

    assertThat(view.chatEnabled()).isFalse();
    assertThat(view.communityEnabled()).isTrue();
  }

  @Test
  void communityToggleDoesNotTouchChannelToggles() {
    when(preferences.get(USER)).thenReturn(new Preferences(ALL, NONE, new Topics(true, true)));

    service.update(USER, new NotificationPreferencesPatch(null, null, null, false));

    ArgumentCaptor<Preferences> saved = ArgumentCaptor.forClass(Preferences.class);
    verify(preferences).save(eq(USER), saved.capture());
    assertThat(saved.getValue().topics()).isEqualTo(new Topics(true, false));
    assertThat(saved.getValue().service()).isEqualTo(ALL);
    assertThat(saved.getValue().marketing()).isEqualTo(NONE);
  }

  @Test
  void viewReportsTopicsFromStoredPreferences() {
    when(preferences.get(USER)).thenReturn(new Preferences(ALL, NONE, new Topics(false, false)));
    when(consents.marketingGranted(anyLong())).thenReturn(false);

    NotificationPreferences view = service.preferences(USER);

    assertThat(view.chatEnabled()).isFalse();
    assertThat(view.communityEnabled()).isFalse();
    assertThat(view.marketingConsented()).isFalse();
  }
}
