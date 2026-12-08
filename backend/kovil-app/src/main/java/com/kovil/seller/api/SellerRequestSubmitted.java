package com.kovil.seller.api;

import java.util.UUID;

/** Published in the applying transaction; the seller consumer group fans it out via the outbox. */
public record SellerRequestSubmitted(UUID applicationId, long userId) {}
