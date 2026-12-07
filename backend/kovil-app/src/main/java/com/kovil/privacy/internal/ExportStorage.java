package com.kovil.privacy.internal;

/**
 * Object store for export files. Only the local adapter exists; prod has none, so exports fail
 * closed.
 */
public interface ExportStorage {

  void put(String key, byte[] body);

  byte[] get(String key);
}
