package com.kovil.loyalty.internal;

/** Admin-editable earn amounts, daily comment cap and validity (points_policy row 1). */
record PointPolicy(
    long reviewTextPoints,
    long reviewPhotoPoints,
    long ootdPoints,
    long commentPoints,
    int commentDailyMax,
    int validityMonths) {}
