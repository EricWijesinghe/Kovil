/**
 * Seller center home: aggregates to-do counts from order, seller, chat and catalog. Nothing depends
 * on this module, so it can read them all without creating a module cycle.
 */
@ApplicationModule
package com.kovil.sellerhome;

import org.springframework.modulith.ApplicationModule;
