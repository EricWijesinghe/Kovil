package com.kovil.media.internal;

import java.time.Duration;
import java.util.Optional;

/** Port over the object store. S3 in every deployed environment; MinIO via endpoint locally. */
interface ObjectStorage {

  /** False when no real store is configured. The worker then idles instead of failing. */
  boolean enabled();

  /** Presigned PUT. The signature binds the content type and exact length. */
  String presignPut(String key, String contentType, long contentLength, Duration ttl);

  String presignGet(String key, Duration ttl);

  /** Presigned GET that tells the browser and any cache not to store the object. */
  String presignGetNoStore(String key, Duration ttl);

  Optional<StoredObject> head(String key);

  byte[] read(String key);

  void write(String key, byte[] bytes, String contentType);

  void delete(String key);

  record StoredObject(long size, String contentType) {}
}
