package com.kovil.shared.web;

/**
 * Builds a Cloudflare Image Resizing URL for a stored image: {@code /cdn-cgi/image/...} in front of
 * the source. Sources are an absolute https URL or a same-zone path starting with a single slash.
 */
public final class ImageResizeUrl {

  static final int MIN_WIDTH = 16;
  static final int MAX_WIDTH = 2048;
  private static final String PREFIX = "/cdn-cgi/image/";

  private ImageResizeUrl() {}

  /**
   * @throws IllegalArgumentException for an unsupported width or source.
   */
  public static String resize(String source, int width) {
    if (width < MIN_WIDTH || width > MAX_WIDTH) {
      throw new IllegalArgumentException("width out of range: " + width);
    }
    if (!isSupported(source)) {
      throw new IllegalArgumentException("unsupported image source");
    }
    String separator = source.startsWith("/") ? "" : "/";
    return PREFIX + "width=" + width + ",format=auto" + separator + source;
  }

  private static boolean isSupported(String source) {
    if (source == null || source.isBlank() || source.chars().anyMatch(Character::isWhitespace)) {
      return false;
    }
    if (source.startsWith("https://")) {
      return true;
    }
    return source.startsWith("/") && !source.startsWith("//");
  }
}
