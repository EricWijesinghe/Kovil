package com.kovil.media.internal;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * kovil.media.*. Provider defaults to "none": uploads fail closed with 503 until configured, so no
 * fake storage ever reports success.
 */
@ConfigurationProperties(prefix = "kovil.media")
record MediaProperties(
    @DefaultValue("none") String provider,
    @DefaultValue("kovil-media-local") String bucket,
    @DefaultValue("ap-northeast-2") String region,
    String endpoint,
    @DefaultValue("") String publicBaseUrl,
    @DefaultValue("PT15M") Duration uploadTtl,
    @DefaultValue("PT5M") Duration downloadTtl) {}
