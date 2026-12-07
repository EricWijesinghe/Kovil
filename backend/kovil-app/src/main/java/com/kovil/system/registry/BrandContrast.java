package com.kovil.system.registry;

/**
 * WCAG 2.2 AA gate for the brand colours (spec 2.1, ADR-030): primary text on white, white text on
 * primary, and ink text on the action colour each need at least 4.5:1.
 */
public final class BrandContrast {

  static final double AA_TEXT = 4.5;
  static final String WHITE = "#FFFFFF";
  static final String INK = "#1D1D1F";

  private BrandContrast() {}

  /** Throws IllegalArgumentException naming the failing pair. Inputs must be #RRGGBB. */
  public static void check(String primary, String action) {
    requireAA("brand.primary_color on white", primary, WHITE);
    requireAA("white on brand.primary_color", WHITE, primary);
    requireAA("ink on brand.action_color", INK, action);
  }

  private static void requireAA(String label, String fg, String bg) {
    double ratio = ratio(fg, bg);
    if (ratio < AA_TEXT) {
      throw new IllegalArgumentException(
          String.format("%s: contrast %.2f:1 below %.1f:1", label, ratio, AA_TEXT));
    }
  }

  static double ratio(String fgHex, String bgHex) {
    double a = luminance(fgHex);
    double b = luminance(bgHex);
    return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
  }

  static double luminance(String hex) {
    if (!hex.matches("#[0-9A-Fa-f]{6}")) {
      throw new IllegalArgumentException("colour must be #RRGGBB: " + hex);
    }
    int rgb = Integer.parseInt(hex.substring(1), 16);
    return 0.2126 * channel((rgb >> 16) & 0xFF)
        + 0.7152 * channel((rgb >> 8) & 0xFF)
        + 0.0722 * channel(rgb & 0xFF);
  }

  private static double channel(int v) {
    double c = v / 255.0;
    return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
  }
}
