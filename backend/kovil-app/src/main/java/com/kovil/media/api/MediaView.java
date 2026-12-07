package com.kovil.media.api;

import java.util.UUID;

/** Public CDN URLs of one approved public-purpose asset. Private purposes never appear here. */
public record MediaView(
    UUID id, MediaPurpose purpose, String thumbnailUrl, String mediumUrl, String largeUrl) {}
