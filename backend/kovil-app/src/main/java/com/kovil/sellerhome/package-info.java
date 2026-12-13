/**
 * Seller center home: aggregates to-do counts from order, seller and chat. Nothing depends on this
 * module, so it can read all three without creating a module cycle.
 */
@ApplicationModule
package com.kovil.sellerhome;

import org.springframework.modulith.ApplicationModule;
