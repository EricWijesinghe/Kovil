package com.kovil.shipping.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.kovil.integration.carrier.api.CarrierCode;
import java.util.List;
import org.junit.jupiter.api.Test;

class SellerCarrierControllerTest {

  private final SellerCarrierController controller = new SellerCarrierController();

  @Test
  void listsEverySupportedCarrierWithWireCodeAndBothLabels() {
    List<CarrierOption> options = controller.list();

    assertThat(options).hasSize(CarrierCode.values().length);
    assertThat(options.get(0))
        .isEqualTo(new CarrierOption("cj_logistics", "CJ대한통운", "CJ Logistics"));
    assertThat(options)
        .extracting(CarrierOption::code)
        .containsExactly(
            "cj_logistics", "hanjin", "lotte", "epost", "logen", "kdexp", "daesin", "ilyang");
  }

  @Test
  void everyListedCodeIsAcceptedByTheShipRules() {
    assertThat(controller.list())
        .allSatisfy(o -> assertThat(CarrierCode.parse(o.code())).isPresent());
  }
}
