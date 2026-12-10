package com.kovil.notify.internal;

import com.kovil.notify.api.InboxKind;
import com.kovil.notify.api.KindPreferenceDtos.KindPreference;
import com.kovil.notify.api.KindPreferenceDtos.KindPreferenceList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Per-kind on/off switches. Callers check {@link #enabled} before queuing or posting a kind. */
@Service
public class KindPreferenceService {

  private final KindPreferenceRepository repository;

  KindPreferenceService(KindPreferenceRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public boolean enabled(long userId, InboxKind kind) {
    return !repository.disabledKinds(userId).contains(kind);
  }

  @Transactional(readOnly = true)
  public KindPreferenceList list(long userId) {
    Set<InboxKind> off = repository.disabledKinds(userId);
    List<KindPreference> items =
        Arrays.stream(InboxKind.values())
            .map(kind -> new KindPreference(kind, !off.contains(kind)))
            .toList();
    return new KindPreferenceList(items);
  }

  @Transactional
  public KindPreference set(long userId, InboxKind kind, boolean enabled) {
    repository.save(userId, kind, enabled);
    return new KindPreference(kind, enabled);
  }
}
