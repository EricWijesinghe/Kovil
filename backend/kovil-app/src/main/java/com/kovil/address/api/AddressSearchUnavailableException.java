package com.kovil.address.api;

/**
 * Provider could not answer. Message is fixed on purpose: transport exceptions carry the request
 * URL (which holds the juso confmKey), so adapters must not chain them.
 */
public class AddressSearchUnavailableException extends RuntimeException {

  public AddressSearchUnavailableException() {
    super("address search service unavailable");
  }
}
