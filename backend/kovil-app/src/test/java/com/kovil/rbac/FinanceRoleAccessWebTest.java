package com.kovil.rbac;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.kovil.payment.api.AdminRefundController;
import com.kovil.payment.internal.PaymentRefundAdminService;
import com.kovil.returns.api.AdminDiscretionaryRefundController;
import com.kovil.returns.internal.DiscretionaryRefundService;
import com.kovil.settlement.api.AdminFeePolicyController;
import com.kovil.settlement.api.AdminSettlementController;
import com.kovil.settlement.internal.FeePolicyAdminService;
import com.kovil.settlement.internal.ReconciliationService;
import com.kovil.settlement.internal.WeeklyStatementService;
import com.kovil.shared.security.Role;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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
 * together. Category commission and the PG contract rate stay ADMIN; STAFF gains nothing.
 */
@WebMvcTest({
  AdminFeePolicyController.class,
  AdminSettlementController.class,
  AdminDiscretionaryRefundController.class,
  AdminRefundController.class
})
@Import(MethodSecurityConfig.class)
class FinanceRoleAccessWebTest {

  private static final String PAYMENT_FEE = "{\"method\":\"DOMESTIC_CARD\",\"rateBp\":200}";
  private static final String COMMISSION = "{\"categoryId\":null,\"rateBp\":300}";
  private static final String PG_RATE = "{\"rateBp\":200}";
  private static final LocalDate WEEK = LocalDate.of(2026, 12, 7);

  @Autowired private MockMvc mvc;
  @MockitoBean private FeePolicyAdminService fees;
  @MockitoBean private ReconciliationService reconciliation;
  @MockitoBean private WeeklyStatementService weekly;
  @MockitoBean private DiscretionaryRefundService discretionary;
  @MockitoBean private PaymentRefundAdminService refunds;
  @MockitoBean private Clock clock;

  private static RequestPostProcessor as(Role role) {
    List<String> authorities = new ArrayList<>(MigrationSeeds.grants().get(role));
    authorities.add("ROLE_" + role.name());
    return user("7").authorities(
        authorities.stream()
            .map(SimpleGrantedAuthority::new)
            .toList());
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
  void financeApprovesDiscretionaryRefunds() throws Exception {
    UUID id = UUID.randomUUID();
    mvc.perform(get("/v1/admin/discretionary-refunds").with(as(Role.FINANCE)))
        .andExpect(status().isOk());
    mvc.perform(
            post("/v1/admin/discretionary-refunds/" + id + "/approve")
                .with(as(Role.FINANCE))
                .with(csrf()))
        .andExpect(status().isOk());
    verify(discretionary).approve(eq(7L), eq(id), any());
  }

  @Test
  void financeLooksUpRefundsAndResendsCertificate() throws Exception {
    UUID orderId = UUID.randomUUID();
    UUID paymentId = UUID.randomUUID();
    mvc.perform(get("/v1/admin/refunds").param("orderId", orderId.toString()).with(as(Role.FINANCE)))
        .andExpect(status().isOk());
    verify(refunds).lookup(eq(orderId), anyBoolean());
    mvc.perform(
            post("/v1/admin/refunds/" + paymentId + "/resend-certificate")
                .with(as(Role.FINANCE))
                .with(csrf()))
        .andExpect(status().isAccepted());
    verify(refunds).resendCertificate(any(), eq(paymentId));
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
    mvc.perform(
            post("/v1/admin/discretionary-refunds/" + UUID.randomUUID() + "/approve")
                .with(as(Role.STAFF))
                .with(csrf()))
        .andExpect(status().isForbidden());
    verifyNoInteractions(fees, weekly, discretionary);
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
