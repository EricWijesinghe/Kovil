package com.kovil.settlement.api;

import static com.kovil.settlement.api.SettlementPermissions.FEE_POLICY_MANAGE;
import static com.kovil.settlement.api.SettlementPermissions.FINANCE_SETTLEMENT_READ;
import static com.kovil.settlement.api.SettlementPermissions.PAYMENT_FEE_MANAGE;

import com.kovil.settlement.api.FeePolicyDtos.CommissionChangeRequest;
import com.kovil.settlement.api.FeePolicyDtos.FeeChangeResult;
import com.kovil.settlement.api.FeePolicyDtos.FeeVersionView;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeChangeRequest;
import com.kovil.settlement.api.FeePolicyDtos.PaymentFeeView;
import com.kovil.settlement.api.FeePolicyDtos.PgContractRateChangeRequest;
import com.kovil.settlement.api.FeePolicyDtos.PgContractRateView;
import com.kovil.settlement.internal.FeePolicyAdminService;
import com.kovil.shared.security.Actor;
import com.kovil.shared.security.StepUpVerifier;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Fee rate screens: reads need finance read; changes are versioned. Category commission and the PG
 * contract rate are ADMIN-only; payment fee rates are also open to FINANCE (SP 2.8 결제수수료).
 */
@RestController
@RequestMapping("/v1/admin/fee-policies")
public class AdminFeePolicyController {

  private static final String READ = "hasAuthority('" + FINANCE_SETTLEMENT_READ + "')";
  private static final String MANAGE = "hasAuthority('" + FEE_POLICY_MANAGE + "')";
  private static final String MANAGE_PAYMENT_FEE =
      "hasAnyAuthority('" + FEE_POLICY_MANAGE + "', '" + PAYMENT_FEE_MANAGE + "')";

  private final FeePolicyAdminService fees;

  AdminFeePolicyController(FeePolicyAdminService fees) {
    this.fees = fees;
  }

  @GetMapping("/commission")
  @PreAuthorize(READ)
  public List<FeeVersionView> commission() {
    return fees.commissionHistory();
  }

  @PostMapping("/commission")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(MANAGE)
  public FeeChangeResult changeCommission(
      Authentication authentication,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @Valid @RequestBody CommissionChangeRequest request) {
    return fees.changeCommission(Actor.from(authentication), request, stepUpToken);
  }

  @GetMapping("/payment-methods")
  @PreAuthorize(READ)
  public List<PaymentFeeView> paymentMethods() {
    return fees.paymentHistory();
  }

  @PostMapping("/payment-methods")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize(MANAGE_PAYMENT_FEE)
  public FeeChangeResult changePaymentMethod(
      Authentication authentication,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @Valid @RequestBody PaymentFeeChangeRequest request) {
    return fees.changePaymentFee(Actor.from(authentication), request, stepUpToken);
  }

  @GetMapping("/pg-contract-rate")
  @PreAuthorize(READ)
  public PgContractRateView pgContractRate() {
    return fees.pgContractRate();
  }

  @PutMapping("/pg-contract-rate")
  @PreAuthorize(MANAGE)
  public PgContractRateView changePgContractRate(
      Authentication authentication,
      @RequestHeader(value = StepUpVerifier.HEADER, required = false) String stepUpToken,
      @Valid @RequestBody PgContractRateChangeRequest request) {
    return fees.changePgContractRate(Actor.from(authentication), request, stepUpToken);
  }
}
