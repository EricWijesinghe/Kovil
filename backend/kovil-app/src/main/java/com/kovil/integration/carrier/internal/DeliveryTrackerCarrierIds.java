package com.kovil.integration.carrier.internal;

import com.kovil.integration.carrier.api.CarrierCode;

/** Delivery Tracker carrier ids (UNVERIFIED: format kr.<name>, confirm against carriers query). */
final class DeliveryTrackerCarrierIds {

  private DeliveryTrackerCarrierIds() {}

  static String of(CarrierCode carrier) {
    return switch (carrier) {
      case CJ_LOGISTICS -> "kr.cjlogistics";
      case HANJIN -> "kr.hanjin";
      case LOTTE -> "kr.lotte";
      case EPOST -> "kr.epost";
      case LOGEN -> "kr.logen";
      case KDEXP -> "kr.kdexp";
      case DAESIN -> "kr.daesin";
      case ILYANG -> "kr.ilyang";
    };
  }
}
