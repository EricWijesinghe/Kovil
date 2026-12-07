package com.kovil.security;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Collection;
import java.util.regex.Pattern;

/** IPv4 and IPv6 CIDR matching for the console IP allowlist. Literals only, never DNS. */
public final class CidrMatcher {

  private static final String OCTET = "(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)";
  // Strict dotted quad so getByName never falls through to a DNS lookup.
  private static final Pattern IPV4 = Pattern.compile(OCTET + "(\\." + OCTET + "){3}");
  private static final Pattern IPV6 = Pattern.compile("[0-9a-fA-F:.]+");
  private static final int BYTE_BITS = 8;
  private static final int BYTE_MASK = 0xFF;

  private CidrMatcher() {}

  /** True when {@code cidr} is an IP literal with an optional prefix that fits the family. */
  public static boolean valid(String cidr) {
    return parse(cidr) != null;
  }

  /** True when {@code ip} falls inside any of the CIDRs. Empty or invalid input matches nothing. */
  public static boolean anyContains(Collection<String> cidrs, String ip) {
    return cidrs.stream().anyMatch(c -> contains(c, ip));
  }

  static boolean contains(String cidr, String ip) {
    byte[] network = parse(cidr);
    byte[] address = literal(ip);
    if (network == null || address == null || network.length != address.length) {
      return false;
    }
    int bits = prefixOf(cidr, network.length);
    for (int i = 0; bits > 0; i++, bits -= BYTE_BITS) {
      int mask = bits >= BYTE_BITS ? BYTE_MASK : (BYTE_MASK << (BYTE_BITS - bits)) & BYTE_MASK;
      if (((network[i] ^ address[i]) & mask) != 0) {
        return false;
      }
    }
    return true;
  }

  /** Network bytes of a valid CIDR, or null. The prefix is checked by {@link #prefixOf}. */
  private static byte[] parse(String cidr) {
    if (cidr == null) {
      return null;
    }
    String[] parts = cidr.split("/", -1);
    if (parts.length > 2) {
      return null;
    }
    byte[] bytes = literal(parts[0]);
    if (bytes == null) {
      return null;
    }
    if (parts.length == 2 && !prefixValid(parts[1], bytes.length)) {
      return null;
    }
    return bytes;
  }

  private static int prefixOf(String cidr, int length) {
    int slash = cidr.indexOf('/');
    return slash < 0 ? length * BYTE_BITS : Integer.parseInt(cidr.substring(slash + 1));
  }

  private static boolean prefixValid(String text, int length) {
    if (!text.matches("\\d{1,3}")) {
      return false;
    }
    return Integer.parseInt(text) <= length * BYTE_BITS;
  }

  private static byte[] literal(String ip) {
    if (ip == null || ip.isBlank()) {
      return null;
    }
    boolean v4 = IPV4.matcher(ip).matches();
    if (!v4 && !(ip.indexOf(':') >= 0 && IPV6.matcher(ip).matches())) {
      return null;
    }
    try {
      return InetAddress.getByName(ip).getAddress();
    } catch (UnknownHostException e) {
      return null;
    }
  }
}
