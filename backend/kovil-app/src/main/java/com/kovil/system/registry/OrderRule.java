package com.kovil.system.registry;

import java.math.BigDecimal;

/** Cross-field rule: {@code this <relation> other}, checked on the post-save effective state. */
public record OrderRule(String other, Relation relation) {

  public enum Relation {
    LT,
    LTE,
    GT,
    GTE;

    boolean holds(BigDecimal lhs, BigDecimal rhs) {
      int cmp = lhs.compareTo(rhs);
      return switch (this) {
        case LT -> cmp < 0;
        case LTE -> cmp <= 0;
        case GT -> cmp > 0;
        case GTE -> cmp >= 0;
      };
    }
  }

  public OrderRule {
    if (other == null || other.isBlank() || relation == null) {
      throw new IllegalArgumentException("order rule needs other key and relation");
    }
  }

  public boolean holds(BigDecimal self, BigDecimal otherValue) {
    return relation.holds(self, otherValue);
  }
}
