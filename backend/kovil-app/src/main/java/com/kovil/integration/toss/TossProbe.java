package com.kovil.integration.toss;

import com.kovil.payment.api.PaymentGateway;
import com.kovil.payment.api.PaymentGatewayUnavailableException;
import com.kovil.payment.api.PaymentRejectedException;
import com.kovil.system.api.IntegrationCredentials;
import com.kovil.system.api.IntegrationProbe;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Test connection for Toss. A lookup of a random order id is harmless: NOT_FOUND proves the key is
 * accepted, while an auth rejection means the key is wrong.
 */
@Component
class TossProbe implements IntegrationProbe {

  private static final String VENDOR = "toss";
  private static final String SECRET_KEY = "integrations.toss.secret_key";

  private final PaymentGateway gateway;
  private final TossProperties properties;
  private final IntegrationCredentials credentials;

  TossProbe(PaymentGateway gateway, TossProperties properties, IntegrationCredentials credentials) {
    this.gateway = gateway;
    this.properties = properties;
    this.credentials = credentials;
  }

  @Override
  public String vendor() {
    return VENDOR;
  }

  @Override
  public boolean configured() {
    return credentials.enabled(VENDOR)
        && (credentials.secret(SECRET_KEY).isPresent() || !properties.secretKey().isEmpty());
  }

  @Override
  public ProbeResult probe() {
    if (!configured()) {
      return ProbeResult.notConfigured();
    }
    try {
      gateway.fetchByOrderId(UUID.randomUUID());
      return ProbeResult.passed();
    } catch (PaymentRejectedException e) {
      return e.code() != null
              && (e.code().startsWith("UNAUTHORIZED") || e.code().startsWith("FORBIDDEN"))
          ? ProbeResult.rejected()
          : new ProbeResult(false, "provider rejected the request");
    } catch (PaymentGatewayUnavailableException e) {
      return ProbeResult.unreachable();
    }
  }
}
