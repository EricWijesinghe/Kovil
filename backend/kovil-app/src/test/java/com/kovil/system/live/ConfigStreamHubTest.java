package com.kovil.system.live;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConfigStreamHubTest {

  private final ConfigStreamHub hub = new ConfigStreamHub();

  @Test
  void customerAudienceNeverReceivesConsoleOnlyKeys() {
    List<LiveEvent> customer = new ArrayList<>();
    List<LiveEvent> console = new ArrayList<>();
    hub.subscribe(LiveAudience.CUSTOMER, ConfigStreamHub.NO_REPLAY, customer::add);
    hub.subscribe(LiveAudience.CONSOLE, ConfigStreamHub.NO_REPLAY, console::add);

    hub.publish(new Epoch(1, "refund.staffLimitKrw"));

    assertThat(customer).isEmpty();
    assertThat(console).containsExactly(new LiveEvent("refund.staffLimitKrw", 1));
  }

  @Test
  void reconnectWithLastEventIdReplaysNewerVersion() {
    hub.publish(new Epoch(3, "home.heroMessage"));
    List<LiveEvent> received = new ArrayList<>();

    hub.subscribe(LiveAudience.CUSTOMER, 2, received::add);

    assertThat(received).containsExactly(new LiveEvent("home.heroMessage", 3));
  }

  @Test
  void freshConnectDoesNotReplay() {
    hub.publish(new Epoch(3, "home.heroMessage"));
    List<LiveEvent> received = new ArrayList<>();

    hub.subscribe(LiveAudience.CUSTOMER, ConfigStreamHub.NO_REPLAY, received::add);

    assertThat(received).isEmpty();
  }

  @Test
  void unsubscribeStopsDeliveryAndIsIdempotent() {
    List<LiveEvent> received = new ArrayList<>();
    Runnable unsubscribe =
        hub.subscribe(LiveAudience.CUSTOMER, ConfigStreamHub.NO_REPLAY, received::add);

    unsubscribe.run();
    unsubscribe.run();
    hub.publish(new Epoch(1, "home.heroMessage"));

    assertThat(received).isEmpty();
    assertThat(hub.subscriberCount()).isZero();
  }

  @Test
  void throwingSubscriberIsDroppedAndOthersStillReceive() {
    List<LiveEvent> healthy = new ArrayList<>();
    hub.subscribe(
        LiveAudience.CUSTOMER,
        ConfigStreamHub.NO_REPLAY,
        event -> {
          throw new IllegalStateException("emitter closed");
        });
    hub.subscribe(LiveAudience.CUSTOMER, ConfigStreamHub.NO_REPLAY, healthy::add);

    hub.publish(new Epoch(1, "home.heroMessage"));

    assertThat(healthy).hasSize(1);
    assertThat(hub.subscriberCount()).isEqualTo(1);
  }
}
