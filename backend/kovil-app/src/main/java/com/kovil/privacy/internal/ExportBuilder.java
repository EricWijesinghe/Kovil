package com.kovil.privacy.internal;

import com.kovil.privacy.internal.AcceptanceRepository.AcceptanceEntry;
import com.kovil.privacy.internal.SubjectRepository.Subject;
import com.kovil.shared.crypto.FieldCipher;
import com.kovil.user.api.UserAccount;
import com.kovil.user.api.UserAccounts;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Builds the subject's own data as JSON. Only the caller's rows are read. */
@Component
class ExportBuilder {

  private final SubjectRepository subjects;
  private final AcceptanceRepository acceptances;
  private final UserAccounts accounts;
  private final FieldCipher cipher;

  ExportBuilder(
      SubjectRepository subjects,
      AcceptanceRepository acceptances,
      UserAccounts accounts,
      FieldCipher cipher) {
    this.subjects = subjects;
    this.acceptances = acceptances;
    this.accounts = accounts;
    this.cipher = cipher;
  }

  byte[] build(long userId, Instant generatedAt) {
    UserAccount account =
        accounts.findById(userId).orElseThrow(() -> new IllegalStateException("user missing"));
    Subject subject =
        subjects.find(userId).orElseThrow(() -> new IllegalStateException("subject missing"));
    return ExportJson.encode(payload(generatedAt, account, subject, acceptances.entries(userId)));
  }

  private Map<String, Object> payload(
      Instant generatedAt, UserAccount account, Subject subject, List<AcceptanceEntry> entries) {
    Map<String, Object> profile = new LinkedHashMap<>();
    profile.put("publicId", account.publicId().toString());
    profile.put("displayName", account.displayName());
    profile.put("locale", account.locale());
    profile.put("countryCode", subject.countryCode());
    profile.put("email", decrypt(subject.emailEnc()));
    profile.put("phone", decrypt(subject.phoneEnc()));
    profile.put("createdAt", subject.createdAt().toString());
    profile.put("roles", account.roles().stream().map(Enum::name).sorted().toList());

    Map<String, Object> out = new LinkedHashMap<>();
    out.put("generatedAt", generatedAt.toString());
    out.put("profile", profile);
    out.put(
        "legalAcceptances",
        entries.stream()
            .map(
                e ->
                    Map.of(
                        "kind", e.kind(),
                        "version", e.version(),
                        "source", e.source(),
                        "acceptedAt", e.acceptedAt().toString()))
            .toList());
    return out;
  }

  private String decrypt(byte[] envelope) {
    return envelope == null ? null : cipher.decrypt(envelope);
  }
}
