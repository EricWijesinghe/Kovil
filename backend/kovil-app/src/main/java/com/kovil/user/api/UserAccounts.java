package com.kovil.user.api;

import com.kovil.shared.crypto.BlindIndex;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.shared.id.Ids;
import com.kovil.shared.security.Role;
import com.kovil.shared.web.ApiException;
import com.kovil.shared.web.ErrorCode;
import com.kovil.user.internal.UserRepository;
import com.kovil.user.internal.UserRow;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Facade for account data. Email and phone are encrypted at rest and looked up by blind index. */
@Service
public class UserAccounts {

  static final String DEFAULT_LOCALE = "en";
  private static final String EMAIL_DOMAIN = "email";
  private static final String PHONE_DOMAIN = "phone";

  private final UserRepository repository;
  private final FieldCipher cipher;
  private final BlindIndex blindIndex;
  private final ApplicationEventPublisher events;

  public UserAccounts(
      UserRepository repository,
      FieldCipher cipher,
      BlindIndex blindIndex,
      ApplicationEventPublisher events) {
    this.repository = repository;
    this.cipher = cipher;
    this.blindIndex = blindIndex;
    this.events = events;
  }

  public Optional<UserAccount> findByPublicId(UUID publicId) {
    return repository.findByPublicId(publicId).map(this::toAccount);
  }

  /** For internal joins where only the BIGINT key is known (refresh tokens, identities). */
  public Optional<UserAccount> findById(long id) {
    return repository.findById(id).map(this::toAccount);
  }

  public UserAccount require(UUID publicId) {
    return findByPublicId(publicId)
        .orElseThrow(
            () -> new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "User not found"));
  }

  public Optional<UserAccount> findByEmail(String email) {
    return repository.findByEmailBidx(emailIndex(email)).map(this::toAccount);
  }

  public Optional<UserAccount> findByPhone(String phone) {
    return repository.findByPhoneBidx(phoneIndex(phone)).map(this::toAccount);
  }

  /** Creates a CUSTOMER account. Either contact may be null, but not both. */
  @Transactional
  public UserAccount createCustomer(String email, String phone, String displayName, String locale) {
    UUID publicId = Ids.newUuidV7();
    long id =
        repository.insert(
            publicId,
            email == null ? null : cipher.encrypt(normalizeEmail(email)),
            email == null ? null : emailIndex(email),
            phone == null ? null : cipher.encrypt(phone),
            phone == null ? null : phoneIndex(phone),
            displayName,
            locale);
    repository.grantRole(id, Role.CUSTOMER);
    return require(publicId);
  }

  /** Grants a role unless the account already holds it. True when a grant was written. */
  @Transactional
  public boolean grantRoleIfAbsent(long userId, Role role) {
    return repository.grantRoleIfAbsent(userId, role);
  }

  /** True when at least one account holds the role. */
  public boolean anyHolds(Role role) {
    return repository.anyHolds(role);
  }

  @Transactional
  public UserAccount updateName(UUID publicId, String displayName) {
    UserAccount current = require(publicId);
    repository.updateName(current.id(), displayName);
    return require(publicId);
  }

  /** The caller's own email on file, decrypted. Only for step-up OTP to the account's own inbox. */
  public Optional<String> ownEmail(long userId) {
    return decryptContact(userId, UserRepository.EncryptedContacts::emailEnc);
  }

  /** The caller's own phone on file, decrypted. Only for step-up OTP to the account's own phone. */
  public Optional<String> ownPhone(long userId) {
    return decryptContact(userId, UserRepository.EncryptedContacts::phoneEnc);
  }

  /** The caller's sign-up method and masked phone, for the account screen. */
  public UserDtos.AccountProfile accountProfile(UUID publicId) {
    long userId = require(publicId).id();
    UserRepository.AccountSignals signals =
        repository
            .findAccountSignals(userId)
            .orElseThrow(
                () ->
                    new ApiException(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "User not found"));
    String phone = signals.phoneEnc() == null ? null : cipher.decrypt(signals.phoneEnc());
    return new UserDtos.AccountProfile(
        UserDtos.AccountProfile.signUpMethod(signals.kakao(), signals.hasEmail()),
        UserDtos.AccountProfile.maskPhone(phone));
  }

  private Optional<String> decryptContact(
      long userId, Function<UserRepository.EncryptedContacts, byte[]> column) {
    return repository.findEncryptedContactsById(userId).map(column).map(cipher::decrypt);
  }

  /** Declared nationality, or empty when unset. Read by the owner's own profile only. */
  public Optional<String> nationalityOf(UUID publicId) {
    return repository.nationalityOf(publicId);
  }

  /** Sets or clears (null or blank) the declared nationality. Validates the ISO code. */
  @Transactional
  public void updateNationality(UUID publicId, String rawCode) {
    String code = Nationality.normalize(rawCode);
    repository.updateNationality(require(publicId).id(), code);
  }

  @Transactional
  public UserAccount updateLocale(UUID publicId, String locale) {
    UserAccount current = require(publicId);
    repository.updateLocale(current.id(), locale);
    return require(publicId);
  }

  /**
   * Lock, unlock or delete an account. Admins may not act on themselves, and only a DEVELOPER may
   * act on ADMIN or DEVELOPER accounts.
   */
  @Transactional
  public void changeStatus(
      UUID actorId, boolean actorIsDeveloper, UUID targetId, UserStatus status) {
    if (actorId.equals(targetId)) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "Cannot change own status");
    }
    UserAccount target = require(targetId);
    boolean protectedTarget =
        target.roles().contains(Role.ADMIN) || target.roles().contains(Role.DEVELOPER);
    if (protectedTarget && !actorIsDeveloper) {
      throw new ApiException(HttpStatus.FORBIDDEN, ErrorCode.AUTH_FORBIDDEN, "Forbidden target");
    }
    repository.updateStatus(target.id(), status.name());
    events.publishEvent(new UserStatusChanged(target.id(), targetId, status));
  }

  /** BCP 47 subset the contract accepts ("en", "ko-KR"). Falls back to English. */
  public static String localeFrom(String acceptLanguage) {
    if (acceptLanguage == null || acceptLanguage.isBlank()) {
      return DEFAULT_LOCALE;
    }
    String first = acceptLanguage.split("[,;]", 2)[0].trim();
    String[] parts = first.split("-", 2);
    String language = parts[0].toLowerCase(Locale.ROOT);
    if (!language.matches("[a-z]{2}")) {
      return DEFAULT_LOCALE;
    }
    if (parts.length == 1) {
      return language;
    }
    String region = parts[1].toUpperCase(Locale.ROOT);
    return region.matches("[A-Z]{2}") ? language + "-" + region : language;
  }

  public static String normalizeEmail(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }

  private String emailIndex(String email) {
    return blindIndex.of(EMAIL_DOMAIN, normalizeEmail(email));
  }

  private String phoneIndex(String phone) {
    return blindIndex.of(PHONE_DOMAIN, phone);
  }

  private UserAccount toAccount(UserRow row) {
    Set<Role> roles = EnumSet.noneOf(Role.class);
    roles.addAll(repository.roles(row.id()));
    return new UserAccount(
        row.id(),
        row.publicId(),
        row.displayName() == null ? "" : row.displayName(),
        row.locale(),
        UserStatus.valueOf(row.status()),
        roles);
  }
}
