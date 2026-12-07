package com.kovil.fit.internal;

/** A LIVE product's internal id and category, resolved from its public id. */
record ProductRef(long id, long categoryId) {}
