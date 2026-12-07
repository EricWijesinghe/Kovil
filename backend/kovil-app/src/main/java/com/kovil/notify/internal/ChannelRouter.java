package com.kovil.notify.internal;

import com.kovil.notify.api.NotifyCategory;
import com.kovil.notify.api.NotifyChannel;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds the ordered channel chain for one message. The dispatcher walks it and stops at the first
 * accepted send, so SMS and email are fallbacks after push. Ads get SMS only with explicit opt-in.
 */
final class ChannelRouter {

  private ChannelRouter() {}

  static List<NotifyChannel> chain(NotifyCategory category, Preferences prefs) {
    Preferences.Toggles toggles =
        category == NotifyCategory.SERVICE ? prefs.service() : prefs.marketing();
    List<NotifyChannel> chain = new ArrayList<>(NotifyChannel.values().length);
    if (toggles.push()) {
      chain.add(NotifyChannel.PUSH);
    }
    if (toggles.sms()) {
      chain.add(NotifyChannel.SMS);
    }
    if (toggles.email()) {
      chain.add(NotifyChannel.EMAIL);
    }
    return List.copyOf(chain);
  }
}
