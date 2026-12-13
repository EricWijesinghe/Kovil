package com.kovil.settlement.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.rbac.MethodSecurityConfig;
import com.kovil.rbac.MigrationSeeds;
import com.kovil.settlement.api.SettlementDtos.WeeklyStatement;
import com.kovil.settlement.internal.FeePolicyAdminService;
import com.kovil.settlement.internal.ReconciliationService;
import com.kovil.settlement.internal.WeeklyStatementService;
import com.kovil.settlement.internal.WeeklyStatementService.Created;
import com.kovil.shared.security.Role;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * TG-B5 / SP 2.8: the 재무 (FINANCE) role processes refunds, payouts and payment fees. Each request
 * carries exactly the grants the migrations give the role, so this pins seed and annotation
 * together (refunds: AdminRefundControllerFinanceRoleTest, approvals:
 * AdminDiscretionaryRefundFinanceRoleTest). Category commission and the PG contract rate stay
 * ADMIN; STAFF gains nothing.
 */
@WebMvcTest({AdminFeePolicyController.class, AdminSettlementController.class})
@Import(MethodSecurityConfig.class)
class FinanceRoleSettlementAccessWebTest {

  private static final String PAYMENT_FEE = "{\"method\":\"DOMESTIC_CARD\",\"rateBp\":200}";
  private static final String COMMISSION = "{\"categoryId\":null,\"rateBp\":300}";
  private static final String PG_RATE = "{\"rateBp\":200}";
  private static final LocalDate WEEK = LocalDate.of(2026, 12, 7);

  @Autowired private MockMvc mvc;
  @MockitoBean private FeePolicyAdminService fees;
  @MockitoBean private ReconciliationService reconciliation;
  @MockitoBean private WeeklyStatementService weekly;
  @MockitoBean private Clock clock;

  private static RequestPostProcessor as(Role role) {
    List<String> authorities = new ArrayList<>(MigrationSeeds.grants().get(role));
    authorities.add("ROLE_" + role.name());
    return user("7").authorities(authorities.stream().map(SimpleGrantedAuthority::new).toList());
  }

  @Test
  void financeChangesPaymentFees() throws Exception {
    mvc.perform(
            post("/v1/admin/fee-policies/payment-methods")
                .with(as(Role.FINANCE))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(PAYMENT_FEE))
        .andExpect(status().isCreated());
    verify(fees).changePaymentFee(any(), any(), any());
  }

  @Test
  void financeReadsAllFeeTabs() throws Exception {
    mvc.perform(get("/v1/admin/fee-policies/commission").with(as(Role.FINANCE)))
        .andExpect(status().isOk());
    mvc.perform(get("/v1/admin/fee-policies/payment-methods").with(as(Role.FINANCE)))
        .andExpect(status().isOk());
    mvc.perform(get("/v1/admin/fee-policies/pg-contract-rate").with(as(Role.FINANCE)))
        .andExpect(status().isOk());
  }

  @Test
  void financeCannotChangeCommissionOrPgRate() throws Exception {
    mvc.perform(
            post("/v1/admin/fee-policies/commission")
                .with(as(Role.FINANCE))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(COMMISSION))
        .andExpect(status().isForbidden());
    mvc.perform(
            put("/v1/admin/fee-policies/pg-contract-rate")
                .with(as(Role.FINANCE))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(PG_RATE))
        .andExpect(status().isForbidden());
    verifyNoInteractions(fees);
  }

  @Test
  void financeSavesWeeklyStatementAndProposesItsPayout() throws Exception {
    WeeklyStatement saved =
        new WeeklyStatement(WEEK, WEEK.plusDays(7), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, null, true);
    when(weekly.create(any(), eq(WEEK))).thenReturn(new Created(saved, true));
    mvc.perform(
            post("/v1/admin/settlement/weekly")
                .param("date", WEEK.toString())
                .with(as(Role.FINANCE))
                .with(csrf()))
        .andExpect(status().is2xxSuccessful());
    verify(weekly).create(any(), eq(WEEK));
    mvc.perform(
            post("/v1/admin/settlement/weekly/" + WEEK + "/payout-batch")
                .with(as(Role.FINANCE))
                .with(csrf()))
        .andExpect(status().isCreated());
    verify(weekly).proposePayout(any(), eq(WEEK));
  }

  @Test
  void staffGetsNoFinanceWrites() throws Exception {
    mvc.perform(
            post("/v1/admin/fee-policies/payment-methods")
                .with(as(Role.STAFF))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(PAYMENT_FEE))
        .andExpect(status().isForbidden());
    mvc.perform(
            post("/v1/admin/settlement/weekly/" + WEEK + "/payout-batch")
                .with(as(Role.STAFF))
                .with(csrf()))
        .andExpect(status().isForbidden());
    verifyNoInteractions(fees, weekly);
  }

  @Test
  void adminStillChangesCommission() throws Exception {
    mvc.perform(
            post("/v1/admin/fee-policies/commission")
                .with(user("8").authorities(new SimpleGrantedAuthority("settlement:fee:manage")))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(COMMISSION))
        .andExpect(status().isCreated());
    mvc.perform(
            post("/v1/admin/fee-policies/payment-methods")
                .with(user("8").authorities(new SimpleGrantedAuthority("settlement:fee:manage")))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(PAYMENT_FEE))
        .andExpect(status().isCreated());
    verify(fees).changeCommission(any(), any(), any());
    verify(fees).changePaymentFee(any(), any(), any());
  }
}
