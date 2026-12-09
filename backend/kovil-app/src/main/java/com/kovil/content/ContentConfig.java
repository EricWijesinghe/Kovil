package com.kovil.content;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ContentConfig {

  @Bean
  ContentValidator contentValidator(@Value("${kovil.assets.allowed-hosts:}") List<String> hosts) {
    return new ContentValidator(assetHosts(hosts));
  }

  /** KOVIL-controlled asset hosts. Empty by default, which denies every off-site asset. */
  static Set<String> assetHosts(List<String> raw) {
    return raw.stream()
        .map(String::strip)
        .filter(h -> !h.isEmpty())
        .collect(Collectors.toUnmodifiableSet());
  }
}
