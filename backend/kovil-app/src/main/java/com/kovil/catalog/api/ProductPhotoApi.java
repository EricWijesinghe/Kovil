package com.kovil.catalog.api;

import java.util.Optional;
import java.util.UUID;

/** First product photo for other modules that show a product thumbnail (inbox deal rows). */
public interface ProductPhotoApi {

  /** The first photo in sort order, or empty when the product has none. */
  Optional<String> firstPhoto(UUID productPublicId);
}
