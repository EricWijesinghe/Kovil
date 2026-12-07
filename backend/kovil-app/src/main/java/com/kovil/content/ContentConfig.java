package com.kovil.content;

import com.kovil.ads.AdsConfig;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ContentConfig {

  @Bean
  ContentValidator contentValidator(@Value("${kovil.assets.allowed-hosts:}") List<String> hosts) {
    return new ContentValidator(AdsConfig.assetHosts(hosts));
  }
}
