package com.kovil.solution.internal;

import static com.kovil.shared.security.Permissions.SELLER_PRODUCTS_WRITE;

import com.kovil.rbac.api.SellerAccessGuard;
import com.kovil.shared.error.ProblemException;
import com.kovil.solution.api.SolutionDtos.IntegrationView;
import com.kovil.solution.api.SolutionDtos.IssuedApiKey;
import com.kovil.solution.api.SolutionDtos.SyncErrorView;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Seller ERP connection. Owner and product managers only (seller:products:write, checked via rbac).
 * Live ERP sync is not wired yet: counters and errors are read-only here.
 */
@Service
public class SolutionIntegrationService {

  static final int MAX_NAME_LENGTH = 80;
  static final int ERROR_LIMIT = 50;

  private final SolutionIntegrationRepository repo;
  private final SellerAccessGuard access;

  SolutionIntegrationService(SolutionIntegrationRepository repo, SellerAccessGuard access) {
    this.repo = repo;
    this.access = access;
  }

  public IntegrationView status(long actorId) {
    long sellerId = access.requireSeller(actorId, SELLER_PRODUCTS_WRITE);
    return repo.find(sellerId).orElse(IntegrationView.NOT_CONNECTED);
  }

  /**
   * Issues the first key or rotates an existing one. The plaintext is never stored or shown again.
   */
  public IssuedApiKey issueApiKey(long actorId, String solutionName) {
    long sellerId = access.requireSeller(actorId, SELLER_PRODUCTS_WRITE);
    String name = validName(solutionName);
    String key = SolutionKeys.generate();
    String prefix = SolutionKeys.displayPrefix(key);
    repo.upsertConnected(sellerId, name, SolutionKeys.hash(key), prefix);
    return new IssuedApiKey(key, prefix);
  }

  public void disconnect(long actorId) {
    long sellerId = access.requireSeller(actorId, SELLER_PRODUCTS_WRITE);
    if (!repo.disconnect(sellerId)) {
      throw ProblemException.notFound("no active solution connection");
    }
  }

  public List<SyncErrorView> errors(long actorId) {
    long sellerId = access.requireSeller(actorId, SELLER_PRODUCTS_WRITE);
    return repo.recentErrors(sellerId, ERROR_LIMIT);
  }

  private static String validName(String raw) {
    String name = raw == null ? "" : raw.trim();
    if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "solutionName must be 1-80 characters");
    }
    return name;
  }
}
