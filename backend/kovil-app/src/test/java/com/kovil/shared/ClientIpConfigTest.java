package com.kovil.shared;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.PropertySourcesPlaceholdersResolver;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

/**
 * M2: rate limits key on the client IP. The ALB only admits Cloudflare edge ranges and Cloudflare
 * overwrites CF-Connecting-IP, so the container must read that header from the internal ALB peer.
 * Without this, every client shares the ALB's IP bucket.
 */
class ClientIpConfigTest {

  @Test
  void containerTakesClientIpFromCloudflareHeaderBehindAlb() throws Exception {
    List<PropertySource<?>> sources =
        new YamlPropertySourceLoader()
            .load("application", new ClassPathResource("application.yml"));
    Binder binder =
        new Binder(
            ConfigurationPropertySources.from(sources),
            new PropertySourcesPlaceholdersResolver(sources));

    assertThat(binder.bind("server.forward-headers-strategy", String.class).orElse(null))
        .isEqualTo("native");
    assertThat(binder.bind("server.tomcat.remoteip.remote-ip-header", String.class).orElse(null))
        .isEqualTo("CF-Connecting-IP");
  }
}
