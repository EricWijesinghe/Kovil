package com.kovil.notify.api;

/**
 * A rendered message for one channel. {@code to} is a phone number, email address or push token.
 */
public record Outbound(NotifyChannel channel, String to, String title, String body) {}
