package com.kovil.translation.internal;

import com.kovil.system.api.IntegrationCredentials;
import com.kovil.system.api.IntegrationProbe;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** Test connection for the console translation vendor (DeepL usage or Google languages call). */
@Component
class TranslationProbe implements IntegrationProbe {

  private final ConsoleTranslationProvider provider;

  TranslationProbe(
      IntegrationCredentials credentials,
      ObjectMapper json,
      @Value("${kovil.translation.deepl-base-url:}") String deeplBase,
      @Value("${kovil.translation.google-base-url:}") String googleBase) {
    this.provider = new ConsoleTranslationProvider(credentials, json, deeplBase, googleBase);
  }

  @Override
  public String vendor() {
    return ConsoleTranslationProvider.VENDOR;
  }

  @Override
  public boolean configured() {
    return provider.configured();
  }

  @Override
  public ProbeResult probe() {
    return provider.probe();
  }
}
