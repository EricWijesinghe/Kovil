package com.kovil.shared.money;

/** Korean won as a whole-number amount. No floating point; overflow throws instead of wrapping. */
public record Krw(long won) {

  public static final Krw ZERO = new Krw(0L);

  public Krw plus(Krw other) {
    return new Krw(Math.addExact(won, other.won));
  }

  public Krw minus(Krw other) {
    return new Krw(Math.subtractExact(won, other.won));
  }

  public Krw times(long quantity) {
    return new Krw(Math.multiplyExact(won, quantity));
  }
}
