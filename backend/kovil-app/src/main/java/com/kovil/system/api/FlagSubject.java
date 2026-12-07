package com.kovil.system.api;

import dev.openfeature.sdk.EvaluationContext;
import dev.openfeature.sdk.ImmutableContext;
import dev.openfeature.sdk.Value;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Who a flag is evaluated for. targetingKey is the user id (null for anonymous, which is always
 * bucketed the same way); roles are role names; locale is the BCP-47 tag.
 */
public record FlagSubject(String targetingKey, Set<String> roles, String locale) {

  static final String ROLES = "roles";
  static final String LOCALE = "locale";

  public static FlagSubject anonymous(String locale) {
    return new FlagSubject(null, Set.of(), locale);
  }

  public EvaluationContext toContext() {
    List<Value> roleValues = roles.stream().sorted().map(Value::new).toList();
    return new ImmutableContext(
        targetingKey,
        Map.of(ROLES, new Value(roleValues), LOCALE, new Value(locale == null ? "" : locale)));
  }

  public static FlagSubject from(EvaluationContext ctx) {
    Value roles = ctx.getValue(ROLES);
    Set<String> names =
        roles == null || !roles.isList()
            ? Set.of()
            : roles.asList().stream().map(Value::asString).collect(Collectors.toUnmodifiableSet());
    Value locale = ctx.getValue(LOCALE);
    String tag = locale == null || !locale.isString() ? null : locale.asString();
    return new FlagSubject(ctx.getTargetingKey(), names, tag);
  }
}
