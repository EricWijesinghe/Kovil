package com.kovil.media.internal;

/** Bounding-box sizes in pixels. Aspect ratio is kept and images are never upscaled. */
enum ImageVariant {
  THUMBNAIL("thumbnail", 320),
  MEDIUM("medium", 960),
  LARGE("large", 1600);

  private final String label;
  private final int maxEdge;

  ImageVariant(String label, int maxEdge) {
    this.label = label;
    this.maxEdge = maxEdge;
  }

  String label() {
    return label;
  }

  int maxEdge() {
    return maxEdge;
  }

  String fileName() {
    return label + ".webp";
  }
}
