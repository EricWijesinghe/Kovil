package com.kovil.user.api;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.SupportLookupDtos.SupportUserView;
import com.kovil.user.api.SupportLookupDtos.UserSearchHit;
import com.kovil.user.internal.SupportLookupRepository;
import com.kovil.user.internal.SupportLookupRepository.SearchRow;
import com.kovil.user.internal.UserRepository;
import com.kovil.user.internal.UserRepository.EncryptedContacts;
import com.kovil.user.internal.UserRow;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Support lookup: search and a support view. Every personal field leaves this class masked. */
@Service
public class SupportLookupService {

  static final int MIN_QUERY = 2;
  static final int SEARCH_MAX = 50;
  static final int SECTION_LIMIT = 20;

  private final UserRepository users;
  private final SupportLookupRepository lookup;
  private final UserAccounts accounts;
  private final FieldCipher cipher;

  public SupportLookupService(
      UserRepository users,
      SupportLookupRepository lookup,
      UserAccounts accounts,
      FieldCipher cipher) {
    this.users = users;
    this.lookup = lookup;
    this.accounts = accounts;
    this.cipher = cipher;
  }

  /** Name substring, or an exact email or E.164 phone match. Contacts are masked in the result. */
  @Transactional(readOnly = true)
  public List<UserSearchHit> search(String query, int limit) {
    String term = query == null ? "" : query.trim();
    if (term.length() < MIN_QUERY) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          ErrorCode.VALIDATION_FAILED,
          "Query needs at least 2 characters");
    }
    int size = Math.clamp(limit, 1, SEARCH_MAX);
    String emailBidx = term.contains("@") ? accounts.emailIndex(term) : "";
    String phoneBidx = term.startsWith("+") ? accounts.phoneIndex(term) : "";
    return lookup.search("%" + escapeLike(term) + "%", emailBidx, phoneBidx, size).stream()
        .map(this::hit)
        .toList();
  }

  @Transactional(readOnly = true)
  public SupportUserView view(UUID publicId) {
    UserRow row =
        users
            .findByPublicId(publicId)
            .orElseThrow(() -> ProblemException.notFound("User not found"));
    EncryptedContacts contacts =
        users
            .findEncryptedContactsById(row.id())
            .orElseThrow(() -> ProblemException.notFound("User not found"));
    List<String> roles = users.roles(row.id()).stream().map(Role::name).toList();
    return new SupportUserView(
        publicId,
        PiiMask.name(row.displayName()),
        PiiMask.phone(decrypt(contacts.phoneEnc())),
        PiiMask.email(decrypt(contacts.emailEnc())),
        roles,
        row.status(),
        lookup.orders(row.id(), SECTION_LIMIT),
        lookup.tickets(row.id(), SECTION_LIMIT),
        lookup.sanctions(row.id(), SECTION_LIMIT),
        lookup.consents(row.id()));
  }

  private UserSearchHit hit(SearchRow row) {
    return new UserSearchHit(
        row.publicId(),
        PiiMask.name(row.displayName()),
        PiiMask.email(decrypt(row.emailEnc())),
        PiiMask.phone(decrypt(row.phoneEnc())),
        row.joinedAt(),
        row.orderCount());
  }

  private String decrypt(byte[] envelope) {
    return envelope == null ? null : cipher.decrypt(envelope);
  }

  static String escapeLike(String term) {
    return term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
