package com.kovil.user.api;

import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.error.ProblemException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.internal.MemberMask;
import com.kovil.user.internal.MemberRow;
import com.kovil.user.internal.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Member search for staff (A-22). Matches a member id, an exact email or phone, or a name fragment.
 * Results never carry unmasked contacts; those come only from {@link PiiRevealService}.
 */
@Service
public class MemberSearchService {

  static final int MIN_QUERY = 2;
  static final int LIMIT = 20;
  private static final Pattern PHONE = Pattern.compile("\\+?[0-9][0-9 -]{6,19}");

  private final UserRepository users;
  private final UserAccounts accounts;
  private final FieldCipher cipher;

  public MemberSearchService(UserRepository users, UserAccounts accounts, FieldCipher cipher) {
    this.users = users;
    this.accounts = accounts;
    this.cipher = cipher;
  }

  @Transactional(readOnly = true)
  public List<MaskedMember> search(String raw) {
    String q = raw == null ? "" : raw.strip();
    if (q.length() < MIN_QUERY) {
      throw new ProblemException(
          HttpStatus.BAD_REQUEST,
          ErrorCode.VALIDATION_FAILED,
          "Search needs at least " + MIN_QUERY + " characters");
    }
    return matches(q).stream().map(this::masked).toList();
  }

  private List<MemberRow> matches(String q) {
    Optional<UUID> id = parseUuid(q);
    if (id.isPresent()) {
      return users.findMember(id.get()).stream().toList();
    }
    if (q.contains("@")) {
      return accounts.findByEmail(q).flatMap(a -> users.findMember(a.publicId())).stream().toList();
    }
    if (PHONE.matcher(q).matches()) {
      return accounts.findByPhone(q).flatMap(a -> users.findMember(a.publicId())).stream().toList();
    }
    return users.searchMembersByName("%" + escapeLike(q) + "%", LIMIT);
  }

  private MaskedMember masked(MemberRow row) {
    return new MaskedMember(
        row.publicId(),
        MemberMask.name(row.displayName()),
        MemberMask.email(decrypt(row.emailEnc())),
        MemberMask.phone(decrypt(row.phoneEnc())),
        row.status(),
        row.createdAt());
  }

  private String decrypt(byte[] envelope) {
    return envelope == null ? null : cipher.decrypt(envelope);
  }

  private static Optional<UUID> parseUuid(String q) {
    try {
      return Optional.of(UUID.fromString(q));
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  /** Escapes LIKE wildcards so the typed text matches literally (backslash is the escape). */
  static String escapeLike(String text) {
    return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
