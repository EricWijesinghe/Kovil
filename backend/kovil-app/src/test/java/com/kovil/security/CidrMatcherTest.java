package com.kovil.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class CidrMatcherTest {

  @Test
  void matchesInsidePrefixOnly() {
    assertThat(CidrMatcher.anyContains(List.of("10.1.0.0/16"), "10.1.200.7")).isTrue();
    assertThat(CidrMatcher.anyContains(List.of("10.1.0.0/16"), "10.2.0.1")).isFalse();
  }

  @Test
  void bareAddressAndZeroPrefix() {
    assertThat(CidrMatcher.anyContains(List.of("203.0.113.9"), "203.0.113.9")).isTrue();
    assertThat(CidrMatcher.anyContains(List.of("0.0.0.0/0"), "198.51.100.1")).isTrue();
  }

  @Test
  void ipv6PrefixAndFamilyMismatch() {
    assertThat(CidrMatcher.anyContains(List.of("2001:db8::/32"), "2001:db8:1::5")).isTrue();
    assertThat(CidrMatcher.anyContains(List.of("2001:db8::/32"), "10.0.0.1")).isFalse();
  }

  @Test
  void emptyOrInvalidMatchesNothing() {
    assertThat(CidrMatcher.anyContains(List.of(), "10.0.0.1")).isFalse();
    assertThat(CidrMatcher.anyContains(List.of("10.0.0.0/8"), null)).isFalse();
    assertThat(CidrMatcher.anyContains(List.of("10.0.0.0/8"), "not-an-ip")).isFalse();
  }

  @Test
  void rejectsBadCidrs() {
    assertThat(CidrMatcher.valid("10.0.0.0/33")).isFalse();
    assertThat(CidrMatcher.valid("999.1.1.1")).isFalse();
    assertThat(CidrMatcher.valid("example.com")).isFalse();
    assertThat(CidrMatcher.valid("10.0.0.0/24")).isTrue();
  }
}
