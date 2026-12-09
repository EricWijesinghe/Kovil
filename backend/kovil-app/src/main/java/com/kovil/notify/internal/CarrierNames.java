package com.kovil.notify.internal;

import java.util.Map;

/**
 * English carrier names for buyer copy. Kept here rather than read from the carrier enum because
 * notify must not depend on integration (ModulithTest cycle); a test keeps the codes in step.
 */
final class CarrierNames {

  private static final Map<String, String> ENGLISH =
      Map.ofEntries(
          Map.entry("CJ_LOGISTICS", "CJ Logistics"),
          Map.entry("HANJIN", "Hanjin"),
          Map.entry("LOTTE", "Lotte Global Logistics"),
          Map.entry("EPOST", "Korea Post"),
          Map.entry("LOGEN", "Logen"),
          Map.entry("KDEXP", "Kyungdong Express"),
          Map.entry("DAESIN", "Daesin Express"),
          Map.entry("ILYANG", "Ilyang Logistics"));

  private CarrierNames() {}

  /** English name for a carrier code; the raw code when it is not a known carrier. */
  static String englishName(String carrierCode) {
    return ENGLISH.getOrDefault(carrierCode, carrierCode);
  }
}
