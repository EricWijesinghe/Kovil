package com.kovil.media.internal;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Test double for the object store. Presigned URLs are synthetic strings, never fetched. */
final class InMemoryObjectStorage implements ObjectStorage {

  record Entry(byte[] bytes, String contentType) {}

  final Map<String, Entry> objects = new ConcurrentHashMap<>();

  @Override
  public boolean enabled() {
    return true;
  }

  @Override
  public String presignPut(String key, String contentType, long contentLength, Duration ttl) {
    return "https://fake.test/put/" + key + "?len=" + contentLength;
  }

  @Override
  public String presignGet(String key, Duration ttl) {
    return "https://fake.test/get/" + key;
  }

  @Override
  public String presignGetNoStore(String key, Duration ttl) {
    return "https://fake.test/get/" + key + "?no-store";
  }

  @Override
  public Optional<StoredObject> head(String key) {
    return Optional.ofNullable(objects.get(key))
        .map(e -> new StoredObject(e.bytes().length, e.contentType()));
  }

  @Override
  public byte[] read(String key) {
    return objects.get(key).bytes();
  }

  @Override
  public void write(String key, byte[] bytes, String contentType) {
    objects.put(key, new Entry(bytes, contentType));
  }

  @Override
  public void delete(String key) {
    objects.remove(key);
  }
}
