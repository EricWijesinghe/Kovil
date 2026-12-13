package com.kovil.integration.carrier.api;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Supported domestic carriers, the only values a waybill may name. Stored by enum name; clients
 * send the lowercase {@link #wireCode()} and show the Korean or English label.
 */
public enum CarrierCode {
  CJ_LOGISTICS("CJ대한통운", "CJ Logistics", "cj", "cjlogistics", "대한통운", "cj택배"),
  HANJIN("한진택배", "Hanjin Express", "한진"),
  LOTTE("롯데택배", "Lotte Global Logistics", "롯데", "lotteglobal", "롯데글로벌로지스"),
  EPOST("우체국택배", "Korea Post", "우체국", "koreapost", "post"),
  LOGEN("로젠택배", "Logen", "로젠"),
  KDEXP("경동택배", "Kyungdong Express", "경동", "kyungdong"),
  DAESIN("대신택배", "Daesin Logistics", "대신"),
  ILYANG("일양로지스", "Ilyang Logis", "일양", "일양택배");

  private static final Map<String, CarrierCode> BY_KEY =
      Arrays.stream(values())
          .flatMap(c -> c.keys().map(k -> Map.entry(k, c)))
          .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

  private final String labelKo;
  private final String labelEn;
  private final String[] aliases;

  CarrierCode(String labelKo, String labelEn, String... aliases) {
    this.labelKo = labelKo;
    this.labelEn = labelEn;
    this.aliases = aliases;
  }

  /** Code clients send and receive in the carrier list, e.g. {@code cj_logistics}. */
  public String wireCode() {
    return name().toLowerCase(Locale.ROOT);
  }

  public String labelKo() {
    return labelKo;
  }

  public String labelEn() {
    return labelEn;
  }

  /**
   * Resolves seller input: the enum name in any case, the Korean or English label, or a known alias
   * such as {@code cj}. Spaces, hyphens and underscores are ignored. Empty when the code is not a
   * supported carrier.
   */
  public static Optional<CarrierCode> parse(String raw) {
    if (raw == null) {
      return Optional.empty();
    }
    return Optional.ofNullable(BY_KEY.get(key(raw)));
  }

  private Stream<String> keys() {
    return Stream.concat(Stream.of(name(), labelKo, labelEn), Arrays.stream(aliases))
        .map(CarrierCode::key)
        .distinct();
  }

  private static String key(String value) {
    return value.replaceAll("[\\s_\\-]", "").toLowerCase(Locale.ROOT);
  }
}
