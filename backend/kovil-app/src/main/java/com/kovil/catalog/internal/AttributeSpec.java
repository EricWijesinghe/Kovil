package com.kovil.catalog.internal;

import java.util.List;

/** One row of a category attribute schema, resolved through the category's ancestors. */
record AttributeSpec(
    String key,
    String valueType,
    List<String> enumValues,
    boolean required,
    String legalBasis,
    String labelEn,
    String labelKo) {}
