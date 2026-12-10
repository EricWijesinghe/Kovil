package com.kovil.integration.solapi.api;

/**
 * Whether SOLAPI AlimTalk has credentials and a sender profile. False keeps the channel dormant.
 */
public interface SolapiAlimtalkStatus {

  boolean configured();
}
