package com.kovil.integration.carrier.api;

/** Supported domestic carriers. Stored by enum name; display name is for UI and receipts. */
public enum CarrierCode {
  CJ_LOGISTICS("CJ대한통운"),
  HANJIN("한진"),
  LOTTE("롯데"),
  EPOST("우체국"),
  LOGEN("로젠"),
  KDEXP("경동택배"),
  DAESIN("대신택배"),
  ILYANG("일양로지스");

  private final String displayName;

  CarrierCode(String displayName) {
    this.displayName = displayName;
  }

  public String displayName() {
    return displayName;
  }
}
