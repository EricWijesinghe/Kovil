package com.kovil.promo.api;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.catalog.api.CatalogPermissions;
import com.kovil.promo.internal.PeriodDiscountService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Cancel is scoped to the product in the path, so one product's URL cannot end another product's
 * discount.
 */
@WebMvcTest(SellerDiscountController.class)
@WithMockUser(username = "55", authorities = CatalogPermissions.PRODUCT_WRITE)
class SellerDiscountControllerTest {

  @Autowired private MockMvc mvc;

  @MockitoBean private PeriodDiscountService discounts;

  @Test
  void cancelPassesThePathProductToTheService() throws Exception {
    UUID product = UUID.randomUUID();
    UUID discount = UUID.randomUUID();

    mvc.perform(delete("/v1/seller/products/" + product + "/discounts/" + discount).with(csrf()))
        .andExpect(status().isOk());

    verify(discounts).cancel(55L, product, discount);
  }
}
