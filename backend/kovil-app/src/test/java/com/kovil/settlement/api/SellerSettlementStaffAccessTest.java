package com.kovil.settlement.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.rbac.SellerAccess;
import com.kovil.rbac.SellerAccessStubs;
import com.kovil.rbac.SellerStaffRole;
import com.kovil.rbac.api.SellerAccessGuard;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** S-04: settlement and balance need seller:settlement:read; the payout account is owner-only. */
@WebMvcTest({SellerSettlementController.class, SellerPayoutController.class})
@Import({
  MethodSecurityConfig.class,
  SellerAccessGuard.class,
  SellerSettlementStaffAccessTest.Clocks.class
})
class SellerSettlementStaffAccessTest {

  private static final long STORE = 55L;
  private static final long STAFF = 77L;

  @Autowired private MockMvc mvc;
  @MockitoBean private SellerAccess access;
  @MockitoBean private SellerSettlementQuery query;
  @MockitoBean private com.kovil.settlement.internal.SellerBalanceService balances;
  @MockitoBean private com.kovil.settlement.internal.PayoutAccountService accounts;
  @MockitoBean private com.kovil.settlement.internal.PayoutService payouts;

  @Test
  void representativeStaffReadsTheStoresSettlementAndBalance() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.REPRESENTATIVE);

    mvc.perform(get("/v1/seller/settlements").with(as(STAFF))).andExpect(status().isOk());
    mvc.perform(get("/v1/seller/balance").with(as(STAFF))).andExpect(status().isOk());
    mvc.perform(get("/v1/seller/payouts").with(as(STAFF))).andExpect(status().isOk());

    verify(query).statement(eq(STORE), any(), any(), anyInt());
    verify(balances).balance(STORE);
    verify(payouts).listForSeller(STORE);
  }

  @Test
  void ordersOrProductsStaffCannotSeeMoney() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.ORDERS_CS);
    SellerAccessStubs.staff(access, STAFF + 1, STORE, SellerStaffRole.PRODUCTS);

    for (long staff : new long[] {STAFF, STAFF + 1}) {
      mvc.perform(get("/v1/seller/settlements").with(as(staff))).andExpect(status().isForbidden());
      mvc.perform(get("/v1/seller/balance").with(as(staff))).andExpect(status().isForbidden());
      mvc.perform(get("/v1/seller/payouts").with(as(staff))).andExpect(status().isForbidden());
    }

    verifyNoInteractions(query, balances, payouts);
  }

  @Test
  void payoutAccountStaysOwnerOnlyEvenForRepresentativeStaff() throws Exception {
    SellerAccessStubs.staff(access, STAFF, STORE, SellerStaffRole.REPRESENTATIVE);

    mvc.perform(get("/v1/seller/payout-account").with(as(STAFF))).andExpect(status().isForbidden());
    mvc.perform(
            put("/v1/seller/payout-account")
                .with(as(STAFF))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bankCode\":\"004\",\"accountNo\":\"12345678\"}"))
        .andExpect(status().isForbidden());

    verifyNoInteractions(accounts);
  }

  @Test
  void ownerReadsOwnBalance() throws Exception {
    mvc.perform(get("/v1/seller/balance").with(as(STORE, "ROLE_SELLER", "seller:balance:read")))
        .andExpect(status().isOk());

    verify(balances).balance(STORE);
  }

  @TestConfiguration
  static class Clocks {
    @Bean
    Clock clock() {
      return Clock.systemUTC();
    }
  }

  private static RequestPostProcessor as(long id, String... authorities) {
    return user(String.valueOf(id)).authorities(AuthorityUtils.createAuthorityList(authorities));
  }
}
