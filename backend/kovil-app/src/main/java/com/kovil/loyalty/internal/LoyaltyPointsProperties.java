package com.kovil.loyalty.internal;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Deployment switches only. The points amounts and limits live in the admin-editable points_policy
 * table. Purchase accrual stays off until the product decision (issue 290).
 */
@ConfigurationProperties("kovil.loyalty.points")
public record LoyaltyPointsProperties(boolean purchaseAccrualEnabled) {}
