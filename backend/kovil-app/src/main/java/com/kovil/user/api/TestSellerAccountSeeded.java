package com.kovil.user.api;

/**
 * Published by the stg-only test-account seeder after the test seller's login exists. The seller
 * module turns it into an approved seller profile through the normal apply/approve path, with
 * {@code reviewerUserId} (the first test admin) as the approver.
 */
public record TestSellerAccountSeeded(long sellerUserId, long reviewerUserId) {}
