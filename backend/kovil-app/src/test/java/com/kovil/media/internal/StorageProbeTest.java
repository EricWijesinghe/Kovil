package com.kovil.media.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovil.integration.FakeIntegrationCredentials;
import com.kovil.media.api.MediaPurpose;
import com.kovil.media.api.StorageHealth;
import com.kovil.media.internal.MediaRepository.MediaRow;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.model.S3Exception;

class StorageProbeTest {

  private final ObjectStorage storage = mock(ObjectStorage.class);
  private final FakeIntegrationCredentials credentials = new FakeIntegrationCredentials();

  @Test
  void unconfiguredStoreIsDormant() {
    when(storage.enabled()).thenReturn(false);

    StorageProbe probe = new StorageProbe(storage);

    assertThat(probe.configured()).isFalse();
    assertThat(probe.check()).isEqualTo(StorageHealth.Result.NOT_CONFIGURED);
  }

  @Test
  void headAnswerPassesAndForbiddenIsRejected() {
    when(storage.enabled()).thenReturn(true);
    when(storage.head(StorageProbe.PROBE_KEY)).thenReturn(Optional.empty());
    StorageProbe probe = new StorageProbe(storage);
    assertThat(probe.check()).isEqualTo(StorageHealth.Result.OK);

    when(storage.head(StorageProbe.PROBE_KEY))
        .thenThrow(S3Exception.builder().statusCode(403).message("denied").build());
    assertThat(probe.check()).isEqualTo(StorageHealth.Result.REJECTED);
  }

  @Test
  void consoleCdnBaseOverridesTheEnvBase() {
    MediaProperties props =
        new MediaProperties(
            "s3",
            "b",
            "ap-northeast-2",
            null,
            "https://env.example/",
            Duration.ofMinutes(15),
            Duration.ofMinutes(5));
    credentials.text(MediaViews.PUBLIC_BASE_URL, "https://cdn.kovil.example/");
    MediaViews views = new MediaViews(storage, props, Clock.systemUTC(), credentials);
    UUID id = UUID.randomUUID();
    MediaRow row =
        new MediaRow(id, 1L, MediaPurpose.PRODUCT, "image/jpeg", 10, "READY", "APPROVED", 1, 1);

    assertThat(views.publicView(row).largeUrl()).startsWith("https://cdn.kovil.example/product/");
  }
}
