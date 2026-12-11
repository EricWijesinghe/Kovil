package com.kovil.translation.api;

import java.time.YearMonth;

/** Characters sent to the translation provider in a Seoul calendar month, for cost reporting. */
public interface TranslationUsageApi {

  long charsSent(YearMonth month);
}
