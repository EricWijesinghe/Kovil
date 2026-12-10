package com.kovil.shared.carrier;

import java.util.Map;

/**
 * English carrier names for buyer copy. Kept in shared rather than read from the carrier enum
 * because notify and returns must not depend on integration (ModulithTest cycle); a test keeps the
 * codes in step with CarrierCode.
 */
public final class CarrierNames {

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
  public static String englishName(String carrierCode) {
    return ENGLISH.getOrDefault(carrierCode, carrierCode);
  }
}
