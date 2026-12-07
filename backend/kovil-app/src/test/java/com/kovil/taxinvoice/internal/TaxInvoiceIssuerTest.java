package com.kovil.taxinvoice.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.kovil.taxinvoice.api.TaxInvoiceProvider;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class TaxInvoiceIssuerTest {

  private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");
  private static final TaxInvoiceProperties PROPS =
      new TaxInvoiceProperties("1234567890", "KOVIL", "CEO");

  private final TaxInvoiceRepository repo = mock(TaxInvoiceRepository.class);
  private final TaxInvoiceProvider provider = mock(TaxInvoiceProvider.class);
  private final UUID id = UUID.randomUUID();

  private TaxInvoiceIssuer issuer(TaxInvoiceProperties props) {
    @SuppressWarnings("unchecked")
    ObjectProvider<TaxInvoiceProvider> providers = mock(ObjectProvider.class);
    when(providers.getIfAvailable()).thenReturn(provider);
    @SuppressWarnings("unchecked")
    ObjectProvider<com.kovil.taxinvoice.api.CashReceiptProvider> receipts =
        mock(ObjectProvider.class);
    Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    return new TaxInvoiceIssuer(repo, providers, receipts, props, clock);
  }

  private InvoiceRow pending(int attempts) {
    return new InvoiceRow(
        id,
        "B2B_BUYER",
        "order",
        1L,
        "1234567890",
        "Buyer",
        null,
        null,
        10_000,
        1_000,
        LocalDate.of(2026, 12, 8),
        "PENDING",
        attempts,
        NOW,
        null,
        null);
  }

  @Test
  void marksIssuedWithProviderRef() {
    when(repo.lockDueInvoice(id, NOW)).thenReturn(Optional.of(pending(0)));
    when(provider.issue(any())).thenReturn(new TaxInvoiceProvider.IssueResult("INV-1"));

    issuer(PROPS).issueInvoice(id);

    verify(repo)
        .saveInvoice(
            org.mockito.ArgumentMatchers.argThat(
                r -> "ISSUED".equals(r.status()) && "INV-1".equals(r.providerRef())));
  }

  @Test
  void keepsPendingWithBackoffOnFailure() {
    when(repo.lockDueInvoice(id, NOW)).thenReturn(Optional.of(pending(1)));
    when(provider.issue(any())).thenThrow(new IllegalStateException("timeout"));

    issuer(PROPS).issueInvoice(id);

    verify(repo)
        .saveInvoice(
            org.mockito.ArgumentMatchers.argThat(
                r ->
                    "PENDING".equals(r.status())
                        && r.attempts() == 2
                        && r.lastError().contains("timeout")));
  }

  @Test
  void marksFailedAfterMaxAttempts() {
    when(repo.lockDueInvoice(id, NOW))
        .thenReturn(Optional.of(pending(IssueRetryPolicy.MAX_ATTEMPTS - 1)));
    when(provider.issue(any())).thenThrow(new IllegalStateException("down"));

    issuer(PROPS).issueInvoice(id);

    verify(repo)
        .saveInvoice(org.mockito.ArgumentMatchers.argThat(r -> "FAILED".equals(r.status())));
  }

  @Test
  void leavesRowUntouchedWhenSupplierNotConfigured() {
    issuer(new TaxInvoiceProperties("", "", "")).issueInvoice(id);

    verify(repo, never()).lockDueInvoice(any(), any());
    verify(repo, never()).saveInvoice(any());
  }
}
