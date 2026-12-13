package com.kovil.user.api;

import com.kovil.audit.AuditEvent;
import com.kovil.audit.AuditWriter;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.ratelimit.RateLimiter;
import com.kovil.shared.ratelimit.RateRule;
import com.kovil.shared.security.Actor;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.CursorCodec;
import com.kovil.shared.web.CursorPage;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.api.UserLookupDtos.AdminUserDto;
import com.kovil.user.api.UserLookupDtos.SupportUserView;
import com.kovil.user.api.UserLookupDtos.UserSearchHit;
import com.kovil.user.internal.UserLookupRepository;
import com.kovil.user.internal.UserLookupRepository.NameRow;
import com.kovil.user.internal.UserLookupRepository.StaffRow;
import com.kovil.user.internal.UserRepository;
import com.kovil.user.internal.UserRepository.EncryptedContacts;
import com.kovil.user.internal.UserRow;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin user list, support search and support view. Every response masks name, phone and email; the
 * support view is audit-logged in the same transaction. Reveal stays on PiiRevealService.
 */
@Service
public class UserLookupService {

  static final RateRule SEARCH_RULE = new RateRule("admin.user-search", 30, Duration.ofMinutes(1));
  static final int SEARCH_MIN_CHARS = 2;
  static final int SEARCH_MAX_CHARS = 255;
  static final int SEARCH_MAX_PAGE = 20;
  static final String SUPPORT_VIEW_ACTION = "SUPPORT_VIEW";
  static final String CONTACT_LOOKUP_ACTION = "SUPPORT_CONTACT_LOOKUP";
  static final String TARGET_TYPE = "user";
  private static final int SUBJECT_CHARS = 80;
  private static final Pattern PHONE_LIKE = Pattern.compile("^\\+?[0-9][0-9 \\-]{5,19}$");

  private final UserRepository users;
  private final UserLookupRepository lookup;
  private final UserAccounts accounts;
  private final FieldCipher cipher;
  private final AuditWriter audit;
  private final RateLimiter limiter;

  public UserLookupService(
      UserRepository users,
      UserLookupRepository lookup,
      UserAccounts accounts,
      FieldCipher cipher,
      AuditWriter audit,
      RateLimiter limiter) {
    this.users = users;
    this.lookup = lookup;
    this.accounts = accounts;
    this.cipher = cipher;
    this.audit = audit;
    this.limiter = limiter;
  }

  /**
   * Accounts that hold a console role, masked, keyset-paged; an optional name fragment filters
   * them.
   */
  @Transactional(readOnly = true)
  public CursorPage<AdminUserDto> staffAccounts(String query, String cursor, int limit) {
    String pattern = null;
    if (query != null && !query.isBlank()) {
      String term = query.trim();
      if (term.length() < SEARCH_MIN_CHARS || term.length() > SEARCH_MAX_CHARS) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "query needs 2 to 255 characters");
      }
      pattern = likePattern(term);
    }
    List<StaffRow> rows = lookup.staffAccounts(afterId(cursor), limit + 1, pattern);
    CursorPage<StaffRow> page = CursorPage.of(rows, limit, r -> String.valueOf(r.id()));
    return new CursorPage<>(
        page.items().stream()
            .map(
                r ->
                    new AdminUserDto(
                        r.publicId(),
                        UserMasking.maskName(r.displayName()),
                        phoneMasked(r.phoneEnc()),
                        UserMasking.maskEmail(decrypt(r.emailEnc())),
                        r.roles(),
                        r.status(),
                        r.twoFactorEnabled(),
                        r.lastAction(),
                        r.lastActionAt(),
                        r.staffPreset()))
            .toList(),
        page.nextCursor());
  }

  /**
   * Support search by public id, exact email or phone (blind index), or a name fragment. Needs at
   * least two characters, is rate-limited per caller, and returns at most {@link #SEARCH_MAX_PAGE}
   * hits per page.
   */
  @Transactional
  public CursorPage<UserSearchHit> search(Actor actor, String query, String cursor, int limit) {
    String term = query == null ? "" : query.trim();
    if (term.length() < SEARCH_MIN_CHARS || term.length() > SEARCH_MAX_CHARS) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "query needs 2 to 255 characters");
    }
    limiter.consume(String.valueOf(actor.userId()), SEARCH_RULE);
    int size = Math.min(limit, SEARCH_MAX_PAGE);
    Optional<UserSearchHit> exact = exactHit(actor, term);
    if (exact.isPresent()) {
      return new CursorPage<>(List.of(exact.get()), null);
    }
    if (term.contains("@") || PHONE_LIKE.matcher(term).matches()) {
      return new CursorPage<>(List.of(), null);
    }
    List<NameRow> rows = lookup.searchNames(likePattern(term), afterId(cursor), size + 1);
    CursorPage<NameRow> page = CursorPage.of(rows, size, r -> String.valueOf(r.id()));
    return new CursorPage<>(
        page.items().stream()
            .map(r -> hit(r.id(), r.publicId(), r.displayName(), r.emailEnc(), r.phoneEnc()))
            .toList(),
        page.nextCursor());
  }

  /**
   * Masked profile plus recent orders, tickets, sanctions and consents. Audit-logged with the read.
   */
  @Transactional
  public SupportUserView supportView(Actor actor, UUID publicId) {
    UserRow user = users.findByPublicId(publicId).orElseThrow(() -> notFound());
    EncryptedContacts contacts =
        users.findEncryptedContactsById(user.id()).orElseThrow(() -> notFound());
    SupportUserView view =
        new SupportUserView(
            publicId,
            UserMasking.maskName(user.displayName()),
            UserMasking.maskPhone(decrypt(contacts.phoneEnc())),
            UserMasking.maskEmail(decrypt(contacts.emailEnc())),
            users.roles(user.id()).stream().map(Enum::name).toList(),
            user.status(),
            lookup.recentOrders(user.id()),
            lookup.recentTickets(user.id()).stream()
                .map(
                    t ->
                        new UserLookupDtos.LookupTicket(
                            t.id(),
                            truncate(UserMasking.scrubFreeText(t.subject())),
                            t.status(),
                            t.updatedAt()))
                .toList(),
            lookup.recentSanctions(user.id()).stream()
                .map(
                    x ->
                        new UserLookupDtos.LookupSanction(
                            x.id(),
                            x.type(),
                            x.status(),
                            UserMasking.scrubFreeText(x.reason()),
                            x.issuedAt(),
                            x.expiresAt()))
                .toList(),
            lookup.latestConsents(user.id()));
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            SUPPORT_VIEW_ACTION,
            TARGET_TYPE,
            publicId.toString(),
            null,
            null,
            null));
    return view;
  }

  private Optional<UserSearchHit> exactHit(Actor actor, String term) {
    Optional<UUID> id = parseUuid(term);
    if (id.isPresent()) {
      return users.findByPublicId(id.get()).flatMap(this::hitFor);
    }
    if (term.contains("@")) {
      return accounts
          .findByEmail(term)
          .flatMap(a -> users.findById(a.id()))
          .flatMap(this::hitFor)
          .map(h -> auditContactLookup(actor, h));
    }
    if (PHONE_LIKE.matcher(term).matches()) {
      return accounts
          .findByPhone(term)
          .flatMap(a -> users.findById(a.id()))
          .flatMap(this::hitFor)
          .map(h -> auditContactLookup(actor, h));
    }
    return Optional.empty();
  }

  /**
   * An exact email or phone hit confirms the account exists, so it is audited. The row names the
   * matched user only, never the term that was typed.
   */
  private UserSearchHit auditContactLookup(Actor actor, UserSearchHit hit) {
    audit.append(
        new AuditEvent(
            actor.userId(),
            actor.highestRole().orElse(null),
            CONTACT_LOOKUP_ACTION,
            TARGET_TYPE,
            hit.id().toString(),
            null,
            null,
            null));
    return hit;
  }

  private Optional<UserSearchHit> hitFor(UserRow user) {
    if ("DELETED".equals(user.status())) {
      return Optional.empty();
    }
    return users
        .findEncryptedContactsById(user.id())
        .map(c -> hit(user.id(), user.publicId(), user.displayName(), c.emailEnc(), c.phoneEnc()));
  }

  private String phoneMasked(byte[] phoneEnc) {
    return UserMasking.maskPhone(decrypt(phoneEnc));
  }

  private UserSearchHit hit(
      long userId, UUID publicId, String displayName, byte[] emailEnc, byte[] phoneEnc) {
    UserLookupRepository.MemberStats stats = lookup.memberStats(userId);
    return new UserSearchHit(
        publicId,
        UserMasking.maskName(displayName),
        UserMasking.maskPhone(decrypt(phoneEnc)),
        UserMasking.maskEmail(decrypt(emailEnc)),
        stats.joinedAt(),
        stats.orderCount(),
        stats.nationalityCode());
  }

  private String decrypt(byte[] envelope) {
    return envelope == null ? null : cipher.decrypt(envelope);
  }

  /**
   * Keyset position from a cursor; a malformed or negative cursor is a 400, never a server error.
   */
  private static long afterId(String cursor) {
    if (cursor == null || cursor.isBlank()) {
      return 0L;
    }
    try {
      long id = Long.parseLong(CursorCodec.decode(cursor));
      if (id < 0) {
        throw new NumberFormatException("negative");
      }
      return id;
    } catch (IllegalArgumentException e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, "invalid cursor");
    }
  }

  /** Escapes LIKE wildcards so the term matches literally, then wraps it for a contains match. */
  public static String likePattern(String term) {
    return "%" + term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
  }

  private static Optional<UUID> parseUuid(String term) {
    try {
      return Optional.of(UUID.fromString(term));
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  private static String truncate(String text) {
    if (text == null) {
      return null;
    }
    return text.length() <= SUBJECT_CHARS ? text : text.substring(0, SUBJECT_CHARS);
  }

  private static ApiException notFound() {
    return new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "User not found");
  }
}
