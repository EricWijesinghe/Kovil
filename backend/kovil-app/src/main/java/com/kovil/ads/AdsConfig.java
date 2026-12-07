package com.kovil.ads;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the creative validators. Asset hosts are KOVIL-controlled and empty by default (deny all).
 */
@Configuration
public class AdsConfig {

  @Bean
  HtmlCreativeValidator htmlCreativeValidator(
      @Value("${kovil.assets.allowed-hosts:}") List<String> hosts) {
    return new HtmlCreativeValidator(assetHosts(hosts));
  }

  @Bean
  BlockCreativeValidator blockCreativeValidator(
      @Value("${kovil.assets.allowed-hosts:}") List<String> hosts) {
    return new BlockCreativeValidator(assetHosts(hosts));
  }

  public static Set<String> assetHosts(List<String> raw) {
    return raw.stream()
        .map(String::strip)
        .filter(h -> !h.isEmpty())
        .collect(Collectors.toUnmodifiableSet());
  }
}
